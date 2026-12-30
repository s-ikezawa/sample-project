package io.kotest.provided

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class ProjectConfigTest :
  FunSpec({
    context("テストの厳しさの設定") {
      test("Kotest に読まれている") {
        ProjectConfig.loaded shouldBe true
      }
    }
  })
