import dev.detekt.gradle.Detekt
import dev.detekt.gradle.DetektCreateBaselineTask
import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
  kotlin("jvm") version "2.5.0"
  application
  id("dev.detekt") version "2.0.0-alpha.8"
}

repositories {
  mavenCentral()
}

dependencies {
  implementation(platform("io.ktor:ktor-bom:3.6.3"))
  implementation("io.ktor:ktor-server-cio")
  runtimeOnly("ch.qos.logback:logback-classic:1.6.10")

  testImplementation("com.tngtech.archunit:archunit:1.5.1")
  testImplementation("io.kotest:kotest-assertions-core:6.3.0")
  testImplementation("io.kotest:kotest-property:6.3.0")
  testImplementation("io.kotest:kotest-runner-junit6:6.3.0")
  testImplementation("io.ktor:ktor-server-test-host")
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

tasks.test {
  // Kotest を動かす土台として使う。厳しさの設定は src/test/kotlin/io/kotest/provided/ProjectConfig.kt にある
  useJUnitPlatform()
  // ArchitectureTest がソースの import も読むので、変わったら動かし直す
  inputs.dir("src/main/kotlin")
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

tasks.check {
  dependsOn(tasks.detektMain, tasks.detektTest)
  dependsOn(gradle.includedBuild("ktlint-rules").task(":check"))
}
