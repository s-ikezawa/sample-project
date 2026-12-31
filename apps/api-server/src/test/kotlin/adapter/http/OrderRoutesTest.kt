package adapter.http

import domain.Order
import domain.OrderNumber
import domain.Quantity
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.ktor.client.request.put
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.runTestApplication
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import usecase.OrderRepository
import usecase.PlaceOrder
import java.util.concurrent.Executors

class OrderRoutesTest :
  FunSpec({
    fun order(
      number: String,
      quantity: Int,
    ) = Order(
      number = OrderNumber.of(value = number).shouldNotBeNull(),
      quantity = Quantity.of(value = quantity).shouldNotBeNull(),
    )

    context("【サンプル】PUT /orders/{注文番号}?quantity={数量}") {
      test("URL の番号と数量で注文を受け付け、201 を返す") {
        val received = mutableListOf<Order>()
        runTestApplication {
          orderApplication {
            received += it
            null
          }

          client.put(urlString = "/orders/B-0023?quantity=45").status shouldBe HttpStatusCode.Created
        }
        received shouldBe listOf(element = order(number = "B-0023", quantity = 45))
      }

      test("同じ番号で内容の違う注文がすでにあれば、409 を返す") {
        runTestApplication {
          orderApplication { order(number = "A-0001", quantity = 1) }

          client.put(urlString = "/orders/A-0001?quantity=2").status shouldBe HttpStatusCode.Conflict
        }
      }

      test("同じ内容の再送には、201 を返す") {
        runTestApplication {
          orderApplication { order(number = "A-0001", quantity = 1) }

          client.put(urlString = "/orders/A-0001?quantity=1").status shouldBe HttpStatusCode.Created
        }
      }

      test("保存の間、ほかのリクエストを止めないように、保存は渡された dispatcher で行う") {
        val threads = mutableListOf<Thread>()
        val savedOn = mutableListOf<Thread>()
        val executor = Executors.newSingleThreadExecutor { task -> Thread(task).also { threads += it } }
        executor.asCoroutineDispatcher().use { dispatcher ->
          runTestApplication {
            orderApplication(dispatcher = dispatcher) {
              savedOn += Thread.currentThread()
              null
            }

            client.put(urlString = "/orders/A-0001?quantity=1").status shouldBe HttpStatusCode.Created
          }
        }
        savedOn shouldBe threads
      }

      val badRequests = mapOf(
        "番号の書式が違う" to "a-1?quantity=1",
        "数量がない" to "A-0001",
        "数量が範囲の外にある" to "A-0001?quantity=0",
        "数量が数字でない" to "A-0001?quantity=x",
        "数量が全角で書かれている" to "A-0001?quantity=１",
        "数量に符号がある" to "A-0001?quantity=%2B1",
        "数量が 0 で始まる" to "A-0001?quantity=01",
      )
      for ((reason, path) in badRequests) {
        test("${reason}ときは、注文を受け付けずに 400 を返す") {
          val received = mutableListOf<Order>()
          runTestApplication {
            orderApplication {
              received += it
              null
            }

            client.put(urlString = "/orders/$path").status shouldBe HttpStatusCode.BadRequest
          }
          received shouldBe emptyList()
        }
      }
    }
  })

private fun ApplicationTestBuilder.orderApplication(
  dispatcher: CoroutineDispatcher = Dispatchers.IO,
  addIfAbsent: (Order) -> Order?,
) {
  val orders = object : OrderRepository {
    override fun addIfAbsent(
      order: Order,
    ): Order? = addIfAbsent(order)
  }
  routing { orderRoutes(placeOrder = PlaceOrder(orders = orders), dispatcher = dispatcher) }
}
