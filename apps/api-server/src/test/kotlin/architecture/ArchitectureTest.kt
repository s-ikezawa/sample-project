package architecture

import com.tngtech.archunit.base.DescribedPredicate.not
import com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.lang.ArchRule
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import java.io.File

class ArchitectureTest :
  FunSpec({
    context("クリーンアーキテクチャ: 依存は、外側から内側への一方向だけにする") {
      test("domain は、ほかの層にもフレームワークにも依存しない") {
        verifyDependencies(layer = "domain", allowed = LANGUAGE + "domain")
      }

      test("usecase が依存してよいのは、domain だけ") {
        verifyDependencies(layer = "usecase", allowed = LANGUAGE + "domain" + "usecase")
      }

      test("adapter の中の http や persistence は、互いに依存しない") {
        slices()
          .matching("adapter.(*)..")
          .should()
          .notDependOnEachOther()
          .verify()

        referencesIn(folder = "adapter")
          .filter { it.target.startsWith(prefix = "adapter.") }
          .filterNot { it.target.startsWith(prefix = "${it.adapterKind}.") }
          .shouldBeEmpty()
      }

      test("どの層にも属さないのは、部品をつなぐ Main だけ") {
        classes()
          .that(not(resideInAPackage("domain..")))
          .and(not(resideInAPackage("usecase..")))
          .and(not(resideInAPackage("adapter..")))
          .should()
          .haveNameMatching("MainKt(\\$.*)?")
          .verify()
      }

      test("Main には、どの層も依存しない") {
        classes()
          .that()
          .haveNameMatching("MainKt(\\$.*)?")
          .should()
          .onlyHaveDependentClassesThat()
          .haveNameMatching("MainKt(\\$.*)?")
          .verify()

        listOf("domain", "usecase", "adapter")
          .flatMap { referencesIn(folder = it) }
          .filterNot { "." in it.target }
          .shouldBeEmpty()
      }
    }
  })

private val LANGUAGE = listOf("java.lang", "java.math", "java.time", "java.util", "kotlin", "org.jetbrains.annotations")

private val PRODUCTION = ClassFileImporter().importPaths("build/classes/kotlin/main")

private fun ArchRule.verify() = shouldNotThrowAny { check(PRODUCTION) }

private fun verifyDependencies(
  layer: String,
  allowed: List<String>,
) {
  classes()
    .that()
    .resideInAPackage("$layer..")
    .should()
    .onlyDependOnClassesThat()
    .resideInAnyPackage(*allowed.map { "$it.." }.toTypedArray())
    .verify()

  referencesIn(folder = layer)
    .filterNot { reference -> allowed.any { reference.target.startsWith(prefix = "$it.") } }
    .shouldBeEmpty()
}

private data class Reference(
  val file: String,
  val target: String,
) {
  val adapterKind = file.split("/").take(n = 2).joinToString(separator = ".")
}

private val COMMENT = Regex(pattern = """(?ms)^\s*/\*.*?\*/""")
private val DOT = Regex(pattern = """\s*\.\s*""")
private val PACKAGE = Regex(pattern = """^package .*""", option = RegexOption.MULTILINE)
private val IMPORT = Regex(pattern = """^import (\S+)""", option = RegexOption.MULTILINE)
private val LAYER_NAME = Regex(pattern = """(?<![\w.])((?:domain|usecase|adapter)(?:\.\w+)+)""")

/**
 * ソースから、import と、層のものを完全な名前で直接書いた箇所を集める。
 *
 * `value class` と `const val` はコンパイルすると中の値に置き換わり、ArchUnit からは依存が見えないので、ソースでも確かめる。
 * 文字だけを見るので、変数の名前や文字列が `domain.` のように層の名前で始まると、誤って止まる。
 */
private fun referencesIn(
  folder: String,
): List<Reference> {
  val root = File("src/main/kotlin")
  return root
    .resolve(relative = folder)
    .walk()
    .filter { it.extension == "kt" }
    .flatMap { file ->
      val code = file
        .readText()
        .replace(regex = COMMENT, replacement = "")
        .replace(regex = PACKAGE, replacement = "")
        .replace(oldValue = "`", newValue = "")
        .replace(regex = DOT, replacement = ".")
      (IMPORT.findAll(input = code) + LAYER_NAME.findAll(input = code))
        .map { Reference(file = file.relativeTo(base = root).path, target = it.groupValues[1]) }
    }.distinct()
    .toList()
}
