plugins {
  kotlin("jvm") version "2.5.0"
}

repositories {
  mavenCentral()
}

// apps/api-server/mise.toml の ktlint と同じバージョンにする
val ktlintVersion = "2.0.0"

dependencies {
  compileOnly("io.github.ktlint.core:ktlint-cli-ruleset-core:$ktlintVersion")
  compileOnly("io.github.ktlint.core:ktlint-rule-engine-core:$ktlintVersion")

  testImplementation(kotlin("test"))
  testImplementation("io.github.ktlint.core:ktlint-cli-ruleset-core:$ktlintVersion")
  testImplementation("io.github.ktlint.core:ktlint-test:$ktlintVersion")
  testRuntimeOnly("org.slf4j:slf4j-simple:2.0.20")
}

kotlin {
  jvmToolchain(27)
}

tasks.test {
  useJUnitPlatform()

  // @Ignore や assumeTrue で飛ばしたテストを、成功として扱わない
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
