import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.ktor.client.request.get
import io.ktor.client.request.put
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.runTestApplication

class MainTest :
  FunSpec({
    context("GET /health") {
      test("サーバーが起動していれば、200 と OK を返す") {
        runTestApplication {
          application { module() }

          val response = client.get(urlString = "/health")

          response.status shouldBe HttpStatusCode.OK
          response.bodyAsText() shouldBe "OK"
        }
      }
    }

    context("【サンプル】PUT /orders/{注文番号}?quantity={数量}") {
      test("起動したサーバーで注文を受け付ける") {
        runTestApplication {
          application { module() }

          client.put(urlString = "/orders/A-0001?quantity=1").status shouldBe HttpStatusCode.Created
        }
      }
    }
  })
