package usecase

import domain.Order
import domain.OrderNumber
import domain.Quantity
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

class PlaceOrderTest :
  FunSpec({
    fun order(
      quantity: Int,
    ) = Order(
      number = OrderNumber.of(value = "A-0001").shouldNotBeNull(),
      quantity = Quantity.of(value = quantity).shouldNotBeNull(),
    )

    context("【サンプル】注文を受け付ける") {
      test("初めての番号なら、受け付けて保存する") {
        val received = mutableListOf<Order>()
        val placeOrder = PlaceOrder(
          orders = repositoryOf {
            received += it
            null
          },
        )

        placeOrder(order = order(quantity = 1)) shouldBe PlaceOrderResult.Placed
        received shouldBe listOf(element = order(quantity = 1))
      }

      test("同じ番号で内容の違う注文がすでにあれば、受け付けない") {
        val placeOrder = PlaceOrder(orders = repositoryOf { order(quantity = 1) })

        placeOrder(order = order(quantity = 2)) shouldBe PlaceOrderResult.AlreadyPlaced
      }

      test("同じ内容の再送は、受け付け済みとして成功にする") {
        val placeOrder = PlaceOrder(orders = repositoryOf { order(quantity = 1) })

        placeOrder(order = order(quantity = 1)) shouldBe PlaceOrderResult.Placed
      }
    }
  })

private fun repositoryOf(
  addIfAbsent: (Order) -> Order?,
) = object : OrderRepository {
  override fun addIfAbsent(
    order: Order,
  ): Order? = addIfAbsent(order)
}
