import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals

class MainTest {
  @Test
  fun `health は 200 と OK を返す`() = testApplication {
    application { module() }

    val response = client.get(urlString = "/health")

    assertEquals(expected = HttpStatusCode.OK, actual = response.status)
    assertEquals(expected = "OK", actual = response.bodyAsText())
  }
}
