import adapter.persistence.TestConnection
import adapter.persistence.TestDatabase
import com.zaxxer.hikari.pool.HikariPool.PoolInitializationException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

class MainTest :
  FunSpec({
    context("GET /health") {
      test("サーバーが起動していれば、200 と OK を返す") {
        whileRunning(environment = TestDatabase.create().environment()) { url ->
          val response = send(method = "GET", url = "$url/health")

          response.statusCode() shouldBe 200
          response.body() shouldBe "OK"
        }
      }
    }

    context("【サンプル】PUT /orders/{注文番号}?quantity={数量}") {
      test("受け付けた注文は、サーバーを起動し直しても残っている") {
        val environment = TestDatabase.create().environment()

        whileRunning(environment = environment) { url ->
          send(method = "PUT", url = "$url/orders/A-0001?quantity=1").statusCode() shouldBe 201
        }
        whileRunning(environment = environment) { url ->
          send(method = "PUT", url = "$url/orders/A-0001?quantity=2").statusCode() shouldBe 409
        }
      }
    }

    context("起動の失敗") {
      for (name in listOf("DATABASE_URL", "DATABASE_USER", "DATABASE_PASSWORD")) {
        test("環境変数 $name がなければ、起動せずに失敗する") {
          val environment = TestDatabase.create().environment() - name

          shouldThrow<IllegalStateException> {
            withServer(environment = environment, port = 0) { error(message = "起動してしまった") }
          }.message shouldBe "環境変数 $name がありません"
        }
      }

      test("PostgreSQL につながらなければ、起動せずに失敗する") {
        val environment = TestDatabase.missing().environment()

        val _ = shouldThrow<PoolInitializationException> {
          withServer(environment = environment, port = 0) { error(message = "起動してしまった") }
        }
      }
    }
  })

private fun TestConnection.environment() =
  mapOf("DATABASE_URL" to url, "DATABASE_USER" to user, "DATABASE_PASSWORD" to password)

/** 本番と同じ組み立てのサーバーを、空いている番号で動かし、その URL を [run] に渡す。 */
private fun whileRunning(
  environment: Map<String, String>,
  run: (String) -> Unit,
) = withServer(environment = environment, port = 0) { server ->
  val _ = server.start(wait = false)
  try {
    val port = runBlocking { server.engine.resolvedConnectors() }.single().port
    run("http://127.0.0.1:$port")
  } finally {
    server.stop(gracePeriodMillis = 0, timeoutMillis = 1000)
  }
}

private fun send(
  method: String,
  url: String,
): HttpResponse<String> {
  val request = HttpRequest.newBuilder(URI.create(url)).method(method, HttpRequest.BodyPublishers.noBody()).build()
  return HttpClient.newHttpClient().use { client -> client.send(request, HttpResponse.BodyHandlers.ofString()) }
}
