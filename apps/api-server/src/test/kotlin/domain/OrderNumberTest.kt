package domain

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.Exhaustive
import io.kotest.property.arbitrary.pattern
import io.kotest.property.checkAll
import io.kotest.property.exhaustive.collection
import io.kotest.property.exhaustive.ints

class OrderNumberTest :
  FunSpec({
    context("【サンプル】注文番号は、英大文字1つ、ハイフン、数字4桁で表す") {
      for (value in listOf("A-0001", "Z-9999")) {
        test("$value は作れる") {
          OrderNumber.of(value = value)?.value shouldBe value
        }
      }

      for (value in listOf("", "-0001", "a-0001", "AB-0001", "A0001", "A-001", "A-00001", " A-0001", "A-０００１")) {
        test("「$value」は作れない") {
          OrderNumber.of(value = value).shouldBeNull()
        }
      }

      test("書式に合う番号は、どれも作れる") {
        checkAll(genA = Arb.pattern(pattern = "[A-Z]-[0-9]{4}")) { value ->
          OrderNumber.of(value = value)?.value shouldBe value
        }
      }

      test("どの位置の文字も、書式にある文字に変えたときだけ作れる") {
        val allowed = listOf('A'..'Z', '-'..'-') + List(size = 4) { '0'..'9' }
        val halfWidth = ' '..'~'
        val fullWidth = '！'..'～'

        checkAll(
          genA = Exhaustive.ints(range = allowed.indices),
          genB = Exhaustive.collection(collection = halfWidth + fullWidth),
        ) { position, char ->
          val changed = "A-0001".replaceRange(range = position..position, replacement = "$char")
          val expected = changed.takeIf { char in allowed[position] }

          OrderNumber.of(value = changed)?.value shouldBe expected
        }
      }
    }
  })
