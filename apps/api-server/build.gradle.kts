plugins {
  kotlin("jvm") version "2.5.0"
  application
}

repositories {
  mavenCentral()
}

dependencies {
  implementation(platform("io.ktor:ktor-bom:3.6.3"))
  implementation("io.ktor:ktor-server-cio")
  runtimeOnly("ch.qos.logback:logback-classic:1.6.10")

  testImplementation(kotlin("test"))
  testImplementation("io.ktor:ktor-server-test-host")
}

kotlin {
  jvmToolchain(27)
}

application {
  mainClass = "MainKt"
}

tasks.test {
  useJUnitPlatform()
}

tasks.check {
  dependsOn(gradle.includedBuild("ktlint-rules").task(":check"))
}
