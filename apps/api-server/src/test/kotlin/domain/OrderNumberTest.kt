package domain

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

class OrderNumberTest :
  FunSpec({
    context("【サンプル】注文番号は、英大文字1つ、ハイフン、数字4桁で表す") {
      for (value in listOf("A-0001", "Z-9999")) {
        test("$value は作れる") {
          OrderNumber.of(value = value)?.value shouldBe value
        }
      }

      for (value in listOf("", "a-0001", "AB-0001", "A0001", "A-001", "A-00001", " A-0001", "A-０００１")) {
        test("「$value」は作れない") {
          OrderNumber.of(value = value).shouldBeNull()
        }
      }
    }
  })
