import adapter.persistence.TestConnection
import adapter.persistence.TestDatabase
import com.zaxxer.hikari.pool.HikariPool.PoolInitializationException
import io.kotest.assertions.nondeterministic.eventually
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking
import org.jdbi.v3.core.Jdbi
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.concurrent.CompletableFuture
import kotlin.time.Duration.Companion.seconds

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
        val database = TestDatabase.create()
        val environment = database.environment()

        whileRunning(environment = environment) { url ->
          send(method = "PUT", url = "$url/orders/A-0001?quantity=1").statusCode() shouldBe 201
        }
        database.numbers(sql = "select quantity from orders where number = 'A-0001'") shouldBe listOf(element = 1)
        whileRunning(environment = environment) { url ->
          send(method = "PUT", url = "$url/orders/A-0001?quantity=2").statusCode() shouldBe 409
        }
      }
    }

    context("PostgreSQL への接続") {
      test("保存を待つリクエストがたまっていても、ほかのリクエストにはすぐに答える") {
        val database = TestDatabase.create()
        whileRunning(environment = database.environment()) { url ->
          HttpClient.newHttpClient().use { client ->
            val waiting = database.jdbi().inTransaction<List<CompletableFuture<HttpResponse<String>>>, Exception> {
              val _ = it.execute("set local idle_in_transaction_session_timeout = '20s'")
              val _ = it.execute("lock table orders")
              val requests = List(size = WAITING_REQUESTS) { index ->
                val order = "A-" + "$index".padStart(length = 4, padChar = '0')
                client.sendAsync(
                  request(method = "PUT", url = "$url/orders/$order?quantity=1"),
                  HttpResponse.BodyHandlers.ofString(),
                )
              }
              runBlocking {
                eventually(duration = 10.seconds) {
                  database.numbers(sql = LOCK_WAITERS) shouldBe listOf(element = CONNECTIONS)
                }
              }

              send(method = "GET", url = "$url/health").statusCode() shouldBe 200
              requests
            }

            waiting.map { response -> response.get().statusCode() }.toSet() shouldBe setOf(element = 201)
          }
        }
      }

      test("サーバーを止めたら、接続を残さない") {
        val database = TestDatabase.create()

        whileRunning(environment = database.environment()) {
          database.numbers(sql = OTHER_CONNECTIONS).single() shouldBeGreaterThan 0
        }

        eventually(duration = 10.seconds) { database.numbers(sql = OTHER_CONNECTIONS) shouldBe listOf(element = 0) }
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

/** CPU の数より多く、待つリクエストだけでサーバーのスレッドがふさがる数。 */
private const val WAITING_REQUESTS = 100

/** サーバーが PostgreSQL につなぐ接続の数。 */
private const val CONNECTIONS = 10

/** 同じ DB で、ロックを待っている接続の数。 */
private const val LOCK_WAITERS =
  "select count(*) from pg_stat_activity where datname = current_database() and wait_event_type = 'Lock'"

/** 同じ DB につないでいる、自分のほかの接続の数。 */
private const val OTHER_CONNECTIONS =
  "select count(*) from pg_stat_activity where datname = current_database() and pid <> pg_backend_pid()"

/** サーバーの接続プールとは別に、呼ぶたびに1本だけつなぐ。 */
private fun TestConnection.jdbi() = Jdbi.create(url, user, password)

private fun TestConnection.numbers(
  sql: String,
): List<Int> = jdbi().withHandle<List<Int>, RuntimeException> { it.createQuery(sql).mapTo(Int::class.java).list() }

private fun request(
  method: String,
  url: String,
) = HttpRequest
  .newBuilder(URI.create(url))
  .method(method, HttpRequest.BodyPublishers.noBody())
  .timeout(Duration.ofSeconds(10))
  .build()

private fun send(
  method: String,
  url: String,
): HttpResponse<String> = HttpClient.newHttpClient().use { client ->
  client.send(request(method = method, url = url), HttpResponse.BodyHandlers.ofString())
}
