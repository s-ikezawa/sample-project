package adapter.http

import domain.Order
import domain.OrderNumber
import domain.Quantity
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.put
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import usecase.PlaceOrder
import usecase.PlaceOrderResult

/**
 * 【サンプル実装】注文の HTTP の入り口。
 *
 * `PUT /orders/{number}?quantity={quantity}` は、注文を受け付けると 201、
 * 番号か数量が正しくなければ 400、同じ番号で内容の違う注文がすでにあれば 409 を返す。
 * 同じ内容の再送には 201 を返す。本文は空で、400 の理由は返さない。
 *
 * 数量は `1` のような半角の10進数だけを受け取り、`+1` や `01` は 400 にする。
 *
 * @param placeOrder 注文を受け付けるユースケース
 * @param dispatcher [placeOrder] を動かす場所。DB の応答を待つ間、ほかのリクエストを止めないように分ける
 */
fun Route.orderRoutes(
  placeOrder: PlaceOrder,
  dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
  put(path = "/orders/{number}") {
    val status = withContext(context = dispatcher) { place(placeOrder = placeOrder, parameters = call.parameters) }
    call.respond(status = status, message = "")
  }
}

private fun place(
  placeOrder: PlaceOrder,
  parameters: Parameters,
): HttpStatusCode {
  val order = parameters.toOrder() ?: return HttpStatusCode.BadRequest
  return when (placeOrder(order = order)) {
    PlaceOrderResult.Placed -> HttpStatusCode.Created
    PlaceOrderResult.Conflicting -> HttpStatusCode.Conflict
  }
}

private fun Parameters.toOrder(): Order? {
  val number = get(name = "number")?.let { OrderNumber.of(value = it) } ?: return null
  val quantity = get(name = "quantity")?.toDecimalOrNull()?.let { Quantity.of(value = it) } ?: return null
  return Order(number = number, quantity = quantity)
}

private fun String.toDecimalOrNull(): Int? = toIntOrNull()?.takeIf { it.toString() == this }
