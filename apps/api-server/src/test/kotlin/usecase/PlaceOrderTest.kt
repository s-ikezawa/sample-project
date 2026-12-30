package usecase

import domain.Order
import domain.OrderNumber
import domain.Quantity
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

class PlaceOrderTest :
  FunSpec({
    val order = Order(
      number = OrderNumber.of(value = "A-0001").shouldNotBeNull(),
      quantity = Quantity.of(value = 1).shouldNotBeNull(),
    )

    context("【サンプル】注文を受け付ける") {
      test("初めての番号なら、受け付けて保存する") {
        val saved = mutableListOf<Order>()
        val placeOrder = PlaceOrder(orders = repositoryOf { saved.add(element = it) })

        placeOrder(order = order) shouldBe PlaceOrderResult.Placed
        saved shouldBe listOf(element = order)
      }

      test("同じ番号の注文がすでにあれば、受け付けない") {
        val placeOrder = PlaceOrder(orders = repositoryOf { false })

        placeOrder(order = order) shouldBe PlaceOrderResult.AlreadyPlaced
      }
    }
  })

private fun repositoryOf(
  addIfAbsent: (Order) -> Boolean,
) = object : OrderRepository {
  override fun addIfAbsent(
    order: Order,
  ): Boolean = addIfAbsent(order)
}
