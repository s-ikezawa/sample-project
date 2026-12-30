import io.ktor.server.application.Application
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing

/** サーバーを `127.0.0.1:8080` で起動し、止められるまで待つ。 */
fun main() {
  embeddedServer(factory = CIO, port = 8080, host = "127.0.0.1", module = Application::module).start(wait = true)
}

/**
 * サーバーのルーティングを組み立てる。
 *
 * `GET /health` は、サーバーが起動していれば 200 と `OK` を返す。
 */
fun Application.module() {
  routing {
    get(path = "/health") {
      call.respondText(text = "OK")
    }
  }
}
