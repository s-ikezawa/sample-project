package architecture

import com.tngtech.archunit.base.DescribedPredicate.not
import com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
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

        importsIn(folder = "adapter")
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
      }
    }
  })

private val LANGUAGE = listOf("java.lang", "java.math", "java.time", "java.util", "kotlin", "org.jetbrains.annotations")

private val PRODUCTION = ClassFileImporter()
  .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
  .importPaths("build/classes/kotlin/main")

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

  importsIn(folder = layer)
    .filterNot { line -> allowed.any { line.target.startsWith(prefix = "$it.") } }
    .shouldBeEmpty()
}

private data class Import(
  val file: String,
  val target: String,
) {
  val adapterKind = file.split("/").take(n = 2).joinToString(separator = ".")
}

/**
 * ソースの import を集める。
 *
 * `value class` と `const val` はコンパイルすると中の値に置き換わり、ArchUnit からは依存が見えないので、import でも確かめる。
 * import せずに完全な名前で書くことは、detekt の UnnecessaryFullyQualifiedName が禁じる。
 */
private fun importsIn(
  folder: String,
): List<Import> {
  val root = File("src/main/kotlin")
  return root
    .resolve(relative = folder)
    .walk()
    .filter { it.extension == "kt" }
    .flatMap { file ->
      file
        .readLines()
        .filter { it.startsWith(prefix = "import ") }
        .map { Import(file = file.relativeTo(base = root).path, target = it.removePrefix(prefix = "import ")) }
    }.toList()
}
