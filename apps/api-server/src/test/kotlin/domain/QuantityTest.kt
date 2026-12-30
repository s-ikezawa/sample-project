package domain

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.Exhaustive
import io.kotest.property.arbitrary.filter
import io.kotest.property.arbitrary.int
import io.kotest.property.checkAll
import io.kotest.property.exhaustive.ints

class QuantityTest :
  FunSpec({
    context("【サンプル】注文の数量は、1 から 100 までの整数だけを表す") {
      test("1 から 100 までは、どの整数でも作れる") {
        checkAll(genA = Exhaustive.ints(range = 1..100)) { value ->
          Quantity.of(value = value)?.value shouldBe value
        }
      }

      for (value in listOf(0, 101)) {
        test("$value は作れない") {
          Quantity.of(value = value).shouldBeNull()
        }
      }

      test("範囲の外の整数は、どれも作れない") {
        checkAll(genA = Arb.int().filter { it !in 1..100 }) { value ->
          Quantity.of(value = value).shouldBeNull()
        }
      }
    }
  })
