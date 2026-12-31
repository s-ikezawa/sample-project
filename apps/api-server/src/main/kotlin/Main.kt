import adapter.http.orderRoutes
import adapter.persistence.PostgresOrderRepository
import adapter.persistence.openDatabase
import io.ktor.server.application.Application
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import org.jdbi.v3.core.Jdbi
import usecase.OrderRepository
import usecase.PlaceOrder

/** サーバーを `127.0.0.1:8080` で起動し、止められるまで待つ。 */
fun main() {
  withServer(environment = System.getenv(), port = 8080) { server -> val _ = server.start(wait = true) }
}

/**
 * PostgreSQL につなぎ、サーバーを組み立てる。
 *
 * 環境変数が足りないときと、PostgreSQL につながらないときは、[run] を呼ばずに失敗する。
 *
 * @param environment 環境変数。`DATABASE_URL`、`DATABASE_USER`、`DATABASE_PASSWORD` を接続先にする
 * @param port 0 なら、空いている番号を使う
 * @param run まだ起動していないサーバーを受け取る。終わったら、PostgreSQL との接続を閉じる
 */
fun withServer(
  environment: Map<String, String>,
  port: Int,
  run: (EmbeddedServer<*, *>) -> Unit,
) {
  fun value(
    name: String,
  ) = checkNotNull(value = environment[name]) { "環境変数 $name がありません" }

  openDatabase(
    url = value(name = "DATABASE_URL"),
    user = value(name = "DATABASE_USER"),
    password = value(name = "DATABASE_PASSWORD"),
  ).use { database ->
    val orders = PostgresOrderRepository(jdbi = Jdbi.create(database))
    run(embeddedServer(factory = CIO, port = port, host = "127.0.0.1") { module(orders = orders) })
  }
}

/**
 * 各層の部品をつなぎ、サーバーのルーティングを組み立てる。
 *
 * `GET /health` は、サーバーが起動していれば 200 と `OK` を返す。
 *
 * @param orders 注文の保存先
 */
private fun Application.module(
  orders: OrderRepository,
) {
  val placeOrder = PlaceOrder(orders = orders)
  routing {
    get(path = "/health") {
      call.respondText(text = "OK")
    }
    orderRoutes(placeOrder = placeOrder)
  }
}
