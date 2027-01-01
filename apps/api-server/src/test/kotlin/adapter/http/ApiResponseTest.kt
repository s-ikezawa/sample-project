package adapter.http

import adapter.http.api.SignupResponse
import adapter.http.api.models.InvalidValue
import adapter.http.api.models.NotFound
import adapter.http.api.models.TooManyRequests
import adapter.http.api.models.UnsupportedMediaType
import adapter.http.api.models.ValidationError
import adapter.http.api.models.respondWith
import adapter.http.api.respondWith
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.server.application.ApplicationCall
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.testing.runTestApplication
import kotlinx.serialization.json.Json

/** `specs/api/templates` から作った応答の型が、どれも仕様どおりに返すことを、形の違うものを1つずつ選んで確かめる。 */
class ApiResponseTest :
  FunSpec({
    test("本文のない応答は、ステータスだけを返す") {
      val response = responseOf { respondWith(result = SignupResponse.Status202()) }

      response.status.value shouldBe 202
      response.contentType() shouldBe null
      response.bodyAsText() shouldBe ""
    }

    test("エラーは、RFC 9457 の Problem Details で返し、毎回変わる値だけを渡せばよい") {
      val response = responseOf {
        respondWith(result = SignupResponse.Status429(body = TooManyRequests(), retryAfter = 30))
      }

      response.status.value shouldBe 429
      response.headers[HttpHeaders.ContentType] shouldBe "application/problem+json"
      response.headers[HttpHeaders.RetryAfter] shouldBe "30"
      response.json() shouldBe json(
        text =
          """
          {
            "type": "about:blank",
            "title": "Too Many Requests",
            "status": 429,
            "detail": "短い時間に何度も送られたので、受け付けられません。時間をおいて送り直してください"
          }
          """,
      )
    }

    test("値が正しくないエラーには、正しくない値の一覧を入れる") {
      val errors = listOf(element = InvalidValue(detail = "形が正しくありません", pointer = "#/email"))

      val response = responseOf {
        respondWith(result = SignupResponse.Status422(body = ValidationError(errors = errors)))
      }

      response.status.value shouldBe 422
      response.headers[HttpHeaders.ContentType] shouldBe "application/problem+json"
      response.json() shouldBe json(
        text =
          """
          {
            "type": "https://example.com/problems/validation-error",
            "title": "入力した内容が正しくありません",
            "status": 422,
            "errors": [{ "detail": "形が正しくありません", "pointer": "#/email" }]
          }
          """,
      )
    }

    context("省略できるヘッダー") {
      test("渡すと、付ける") {
        val response = responseOf {
          respondWith(result = SignupResponse.Status415(body = UnsupportedMediaType(), acceptEncoding = "identity"))
        }

        response.headers[HttpHeaders.AcceptEncoding] shouldBe "identity"
      }

      test("渡さなければ、付けない") {
        val response = responseOf { respondWith(result = SignupResponse.Status415(body = UnsupportedMediaType())) }

        response.status.value shouldBe 415
        response.headers[HttpHeaders.AcceptEncoding] shouldBe null
      }
    }

    context("仕様の下限より小さい値は、応答を作れない") {
      test("正しくない値の一覧が空") {
        shouldThrow<IllegalArgumentException> { ValidationError(errors = emptyList()) }
          .message shouldBe "errors は 1 件以上にする"
      }

      test("Retry-After が0秒") {
        shouldThrow<IllegalArgumentException> { SignupResponse.Status429(body = TooManyRequests(), retryAfter = 0) }
          .message shouldBe "retry-after は 1 以上にする"
      }
    }

    test("どの API のものでもないエラーは、そのまま返せる") {
      val response = responseOf { respondWith(problem = NotFound()) }

      response.status.value shouldBe 404
      response.headers[HttpHeaders.ContentType] shouldBe "application/problem+json"
      response.json() shouldBe json(text = """{ "type": "about:blank", "title": "Not Found", "status": 404 }""")
    }
  })

private fun json(
  text: String,
) = Json.parseToJsonElement(string = text)

private suspend fun HttpResponse.json() = json(text = bodyAsText())

private suspend fun responseOf(
  answer: suspend ApplicationCall.() -> Unit,
): HttpResponse {
  lateinit var response: HttpResponse
  runTestApplication {
    routing { get(path = "/") { call.answer() } }
    response = client.get(urlString = "/")
  }
  return response
}
