package adapter.persistence

import domain.Order
import domain.OrderNumber
import domain.Quantity
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

class InMemoryOrderRepositoryTest :
  FunSpec({
    fun order(
      number: String,
      quantity: Int,
    ) = Order(
      number = OrderNumber.of(value = number).shouldNotBeNull(),
      quantity = Quantity.of(value = quantity).shouldNotBeNull(),
    )

    context("【サンプル】注文をメモリーに保存する") {
      test("同じ番号の注文は、数量が違っても最初の1つだけを保存する") {
        val orders = InMemoryOrderRepository()

        orders.addIfAbsent(order = order(number = "A-0001", quantity = 1)) shouldBe true
        orders.addIfAbsent(order = order(number = "A-0001", quantity = 2)) shouldBe false
      }

      test("番号が違えば、どちらも保存する") {
        val orders = InMemoryOrderRepository()

        orders.addIfAbsent(order = order(number = "A-0001", quantity = 1)) shouldBe true
        orders.addIfAbsent(order = order(number = "A-0002", quantity = 1)) shouldBe true
      }
    }
  })
