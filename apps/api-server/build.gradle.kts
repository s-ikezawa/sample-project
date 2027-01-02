import dev.detekt.gradle.Detekt
import dev.detekt.gradle.DetektCreateBaselineTask
import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
  kotlin("jvm") version "2.5.0"
  kotlin("plugin.serialization") version "2.5.0"
  application
  id("dev.detekt") version "2.0.0-alpha.8"
}

repositories {
  mavenCentral()
}

dependencies {
  implementation(platform("io.ktor:ktor-bom:3.6.3"))
  implementation("com.zaxxer:HikariCP:7.1.0")
  implementation("io.ktor:ktor-server-cio")
  implementation("org.jdbi:jdbi3-core:3.56.0")
  implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
  runtimeOnly("ch.qos.logback:logback-classic:1.6.10")
  runtimeOnly("org.postgresql:postgresql:42.7.15")

  testImplementation("com.tngtech.archunit:archunit:1.5.1")
  testImplementation("io.kotest:kotest-assertions-core:6.3.0")
  testImplementation("io.kotest:kotest-property:6.3.0")
  testImplementation("io.kotest:kotest-runner-junit6:6.3.0")
  testImplementation("io.ktor:ktor-server-test-host")
  testImplementation("org.testcontainers:testcontainers-postgresql:2.0.5")
}

kotlin {
  jvmToolchain(27)

  compilerOptions {
    allWarningsAsErrors = true
    freeCompilerArgs.addAll(
      // private コンストラクターの検証を copy() で回避できないようにする
      "-Xconsistent-data-class-copy-visibility",
      // 戻り値の無視を検査する。意図して捨てるときは val _ = ... と書く
      "-Xreturn-value-checker=full",
      // ライブラリーの更新で非推奨が増えても、ビルドを止めない
      "-Xwarning-level=DEPRECATION:warning",
    )
  }
}

application {
  mainClass = "MainKt"
}

val openapiGenerator = configurations.create("openapiGenerator")

dependencies {
  openapiGenerator("org.openapitools:openapi-generator-cli:7.29.0")
}

// API の仕様（specs/api）から、応答の型と、それを返す関数を作る。
// openapi.yaml は、mise のタスクが先に //specs/api:build で作る
val generateApi = tasks.register<JavaExec>("generateApi") {
  val spec = layout.projectDirectory.file("../../specs/api/dist/openapi.yaml").asFile
  val templates = layout.projectDirectory.dir("../../specs/api/templates/kotlin").asFile
  val generated = layout.buildDirectory
    .dir("generated/api")
    .get()
    .asFile
  inputs.file(spec)
  inputs.dir(templates)
  outputs.dir(generated)

  javaLauncher = javaToolchains.launcherFor(java.toolchain)
  classpath = openapiGenerator
  mainClass = "org.openapitools.codegen.OpenAPIGenerator"
  // 進み具合の長い出力を消す
  jvmArgs("-Dlog.level=error")
  args(
    "generate",
    "--generator-name=kotlin-server",
    "--library=ktor",
    "--input-spec=$spec",
    "--template-dir=$templates",
    "--output=$generated",
    "--global-property=apis,models,apiDocs=false,modelDocs=false",
    "--additional-properties=apiPackage=adapter.http.api,modelPackage=adapter.http.api.models",
  )
  // 仕様から消えた型を残さない
  doFirst { generated.deleteRecursively() }
}

kotlin.sourceSets.main {
  kotlin.srcDir(generateApi.map { layout.buildDirectory.dir("generated/api/src/main/kotlin") })
}

tasks.test {
  // Kotest を動かす土台として使う。厳しさの設定は src/test/kotlin/io/kotest/provided/ProjectConfig.kt にある
  useJUnitPlatform()
  // ArchitectureTest がソースの import も読むので、変わったら動かし直す
  inputs.dir("src/main/kotlin")
  // TestDatabase が適用する。適用のコマンドは mise.toml にある
  inputs.dir("../../specs/database/migrations")
  inputs.file("../../specs/database/mise.toml")
  // 既定では例外の名前しか出ず、失敗の理由が分からない
  testLogging.exceptionFormat = TestExceptionFormat.FULL
  // 飛ばしたテストの名前も出す
  testLogging.events("failed", "skipped")
}

detekt {
  buildUponDefaultConfig = true
  parallel = true
  config.setFrom("config/detekt/detekt.yml")
}

// 既存の違反をまとめて見逃すファイルを作らせない
tasks.withType<DetektCreateBaselineTask>().configureEach {
  enabled = false
}

// 型の情報を使わない検査。同じ規則を detektMain と detektTest で検査するので動かさない
tasks.detekt {
  enabled = false
}

// コンパイルの結果はキャッシュから使い回すが、サーバー本体のテストと detekt は CI で必ず動かす
tasks.withType<Test>().configureEach {
  outputs.cacheIf { false }

  // xtest などで飛ばしたテストを、成功として扱わない
  val results = reports.junitXml.outputLocation
  doLast {
    val skipped = results
      .get()
      .asFile
      .walk()
      .filter { it.extension == "xml" && "<skipped" in it.readText() }
      .toList()
    if (skipped.isNotEmpty()) {
      throw GradleException("飛ばしたテストがあります。動かして通るように直してください: ${skipped.map { it.name }}")
    }
  }
}
tasks.withType<Detekt>().configureEach {
  // 仕様から作ったコードは検査しない
  val generated = layout.buildDirectory
    .dir("generated")
    .get()
    .asFile
  exclude { it.file.startsWith(generated) }
  outputs.cacheIf { false }
}

// 整形の検査をほかの検査と並行して動かす。ktlint は mise が入れるので、mise の check タスクから使う
val ktlintCheck by tasks.registering(Exec::class) {
  dependsOn(gradle.includedBuild("ktlint-rules").task(":jar"))
  commandLine("ktlint", "-R", "ktlint-rules/build/libs/ktlint-rules.jar")
  // src/**/*.kt のように渡すと、ktlint は build の中まで探し、並行するテストがファイルを消したときに落ちる
  val sources = files("src", "ktlint-rules/src").asFileTree.matching { include("**/*.kt") }
  val scripts = files(
    "build.gradle.kts",
    "settings.gradle.kts",
    "ktlint-rules/build.gradle.kts",
    "ktlint-rules/settings.gradle.kts",
  )
  argumentProviders.add { (sources + scripts).map { it.path } }
}

// テストと同じ依存としてまとめて解決する。別々に解決すると、ライブラリーの版が食い違ってテストが落ちる
val pitest = configurations.create("pitest") {
  extendsFrom(configurations.testRuntimeClasspath.get())
  attributes { attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME)) }
}

dependencies {
  pitest("org.pitest:pitest-command-line:1.31.1")
  pitest("io.kotest:kotest-extensions-pitest:6.3.0")
}

// ミューテーションテスト。製品コードをわざと壊し、tests のテストが気づかなければ失敗にする
fun registerMutationTest(
  name: String,
  layers: List<String>,
  tests: String,
) = tasks.register<JavaExec>(name) {
  val sources = layout.projectDirectory.dir("src/main/kotlin").asFile
  val compiled = layout.buildDirectory
    .dir("classes/kotlin/main")
    .get()
    .asFile
  val report = layout.buildDirectory.dir("reports/$name")
  // 「3/10」なら、10個に分けた3つ目だけを壊す。CI が分けて同時に動かすときに渡す
  val part = providers.gradleProperty("mutationPart").orNull
  inputs.property("part", part).optional(true)
  inputs.dir(sources)
  inputs.dir("../../specs/database/migrations")
  inputs.file("../../specs/database/mise.toml")
  outputs.dir(report)

  javaLauncher = javaToolchains.launcherFor(java.toolchain)
  classpath = sourceSets.test.get().output + sourceSets.main.get().output + pitest
  mainClass = "org.pitest.mutationtest.commandline.MutationCoverageReport"
  args(
    "--reportDir=${report.get().asFile}",
    "--sourceDirs=$sources",
    "--mutableCodePaths=$compiled",
    // 仕様から作ったコード。応答は ApiResponseTest で確かめる
    "--excludedClasses=adapter.http.api.*",
    // suspend のラムダは、コンパイラーが作る処理まで壊されて、テストでは気づけない。
    // このため、ラムダの中に直接書いた処理は検査されない（CLAUDE.md の書き方で防ぐ）
    "--excludedMethods=invokeSuspend",
    // 呼び出しを消す対象から外すもの。suspend 関数に埋め込まれる処理と、PIT が既定で外すログ
    "--avoidCallsTo=kotlin.ResultKt,java.util.logging,org.apache.log4j,org.slf4j,org.apache.commons.logging",
    "--targetTests=$tests",
    "--excludedTestClasses=architecture.*,io.kotest.*",
    "--threads=4",
    // 時間切れは「テストが気づいた」と数える。壊すたびに PostgreSQL の起動から
    // やり直すことがあるので、起動を待つだけで時間切れにならないように、長めに待つ（ミリ秒）
    "--timeoutConst=60000",
    "--outputFormats=XML,HTML",
    "--timestampedReports=false",
  )
  val targets = {
    if (part == null) {
      layers.map { "$it.*" }
    } else {
      val (number, count) = part.split("/").map { it.toInt() }
      require(number in 1..count) { "mutationPart は「1/10」から「10/10」のように指定してください: $part" }
      // 分け方の一覧を人が持つと、足したクラスを入れ忘れる。コンパイルの結果から毎回分ける。
      // かかる時間がそろうように、大きいものから順に、いちばん小さい組へ入れる
      val sizes = compiled
        .walk()
        .filter { it.extension == "class" && it.relativeTo(compiled).path.substringBefore("/") in layers }
        .groupBy {
          it
            .relativeTo(compiled)
            .path
            .removeSuffix(".class")
            .substringBefore("$")
            .replace("/", ".")
        }.filterKeys { !it.startsWith("adapter.http.api.") }
        .mapValues { (_, files) -> files.sumOf { it.length() } }
      check(sizes.isNotEmpty()) { "壊すクラスが1つも見つかりません。layers の指定を確かめてください" }
      val parts = List(count) { mutableListOf<String>() }
      sizes.entries.sortedWith(compareBy({ -it.value }, { it.key })).forEach { (name, _) ->
        parts.minBy { names -> names.sumOf { sizes.getValue(it) } }.add(name)
      }
      parts[number - 1].flatMap { listOf(it, "$it$*") }
    }
  }
  // 分けた組には、壊す所が1つもないことがある。分けないときは、対象の指定の間違いなので失敗にする
  argumentProviders.add {
    listOf("--targetClasses=${targets().joinToString(",")}", "--failWhenNoMutations=${part == null}")
  }

  doFirst {
    // 前に動かしたときの結果を、今回の結果と間違えないようにする
    report
      .get()
      .asFile
      .listFiles()
      .orEmpty()
      .forEach { it.deleteRecursively() }
    // 組の数よりクラスが少ないと、空の組ができる
    if (targets().isEmpty()) {
      logger.lifecycle("この組には、壊すクラスがありません")
      throw StopExecutionException()
    }
    // 長い統計は画面に出さない。失敗の理由は標準エラーに出る
    (this as JavaExec).standardOutput = report
      .get()
      .file("pit.log")
      .asFile
      .outputStream()
  }

  doLast {
    val result = report.get().file("mutations.xml").asFile
    // 失敗したときは、ここまで来ない。インターフェースだけの組などでは、結果のファイルが作られない
    if (part != null && !result.exists()) {
      logger.lifecycle("この組には、壊す所がありません")
      return@doLast
    }
    // コンパイラーが作る読み出し口。value class の value などは、使っても呼ばれない
    val getter = Regex("(get|is)[A-Z].*")
    val plainProperty = Regex("""\bval \w+: [^=]*$""")
    // これ以外は、テストが気づかなかったか、環境の問題で試せなかったもの
    val noticed = setOf("KILLED", "TIMED_OUT", "MEMORY_ERROR")
    val mutations = javax.xml.parsers.DocumentBuilderFactory
      .newInstance()
      .newDocumentBuilder()
      .parse(result)
      .getElementsByTagName("mutation")
    val missed = (0 until mutations.length)
      .map { mutations.item(it) as org.w3c.dom.Element }
      .filterNot { it.getAttribute("status") in noticed }
      .mapNotNull { mutation ->
        fun text(
          tag: String,
        ) = mutation.getElementsByTagName(tag).item(0).textContent
        val folder = text("mutatedClass").substringBeforeLast(".").replace(".", "/")
        val file = sources.resolve("$folder/${text("sourceFile")}")
        val line = text("lineNumber").toInt()
        // any や count など、コンパイラーが埋め込んだライブラリーの処理は、ファイルにない行になる
        val source = file.readLines().getOrNull(line - 1)
        // Java のライブラリーから受け取る値には、null でないことの確認が埋め込まれる
        val nullCheck = "kotlin/jvm/internal/Intrinsics::checkNotNull" in text("description")
        val generated =
          source == null || nullCheck || (getter.matches(text("mutatedMethod")) && plainProperty in source)
        "$file:$line:1 ${text("mutatedMethod")}: ${text("description")} (${mutation.getAttribute("status")})"
          .takeUnless { generated }
      }
    if (missed.isNotEmpty()) {
      throw GradleException(
        "次のように壊しても、テストが気づきません。仕様から期待値を決めて、テストを足してください。" +
          "動きが変わらない壊し方でテストを書けないときは、設定で外さずに、理由を添えて人に相談してください\n" +
          missed.joinToString("\n"),
      )
    }
  }
}

// 全部を壊すと、push の前に待てないほど長くかかる。push の前は domain だけを、速い専用のテストで確かめ、
// 全部は、マージの前に CI（.github/workflows/check.yml）が分けて動かす
val domainMutationTest = registerMutationTest(
  name = "domainMutationTest",
  layers = listOf("domain"),
  tests = "domain.*Test",
)
registerMutationTest(
  name = "mutationTest",
  layers = listOf("domain", "usecase", "adapter"),
  tests = "*Test",
)

tasks.check {
  dependsOn(domainMutationTest)
  dependsOn(tasks.detektMain, tasks.detektTest)
  dependsOn(gradle.includedBuild("ktlint-rules").task(":check"))
}
