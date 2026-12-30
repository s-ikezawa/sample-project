package adapter.http

import adapter.persistence.InMemoryOrderRepository
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.ktor.client.request.put
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.runTestApplication
import usecase.PlaceOrder

class OrderRoutesTest :
  FunSpec({
    context("【サンプル】PUT /orders/{注文番号}?quantity={数量}") {
      test("番号と数量が正しければ、201 を返す") {
        runTestApplication {
          orderApplication()

          client.put(urlString = "/orders/A-0001?quantity=1").status shouldBe HttpStatusCode.Created
        }
      }

      test("同じ番号の注文がすでにあれば、409 を返す") {
        runTestApplication {
          orderApplication()

          client.put(urlString = "/orders/A-0001?quantity=1").status shouldBe HttpStatusCode.Created
          client.put(urlString = "/orders/A-0001?quantity=2").status shouldBe HttpStatusCode.Conflict
        }
      }

      for (path in listOf("a-1?quantity=1", "A-0001?quantity=0", "A-0001?quantity=x", "A-0001")) {
        test("番号か数量が正しくなければ、400 を返す: $path") {
          runTestApplication {
            orderApplication()

            client.put(urlString = "/orders/$path").status shouldBe HttpStatusCode.BadRequest
          }
        }
      }
    }
  })

private fun ApplicationTestBuilder.orderApplication() {
  routing { orderRoutes(placeOrder = PlaceOrder(orders = InMemoryOrderRepository())) }
}
