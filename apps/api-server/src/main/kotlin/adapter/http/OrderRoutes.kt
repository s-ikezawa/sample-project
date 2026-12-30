package adapter.http

import domain.Order
import domain.OrderNumber
import domain.Quantity
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.put
import usecase.PlaceOrder
import usecase.PlaceOrderResult

/**
 * 【サンプル実装】注文の HTTP の入り口。
 *
 * `PUT /orders/{number}?quantity={quantity}` は、注文を受け付けると 201、
 * 番号か数量が正しくなければ 400、同じ番号の注文がすでにあれば 409 を返す。
 */
fun Route.orderRoutes(
  placeOrder: PlaceOrder,
) {
  put(path = "/orders/{number}") {
    call.respond(status = place(placeOrder = placeOrder, parameters = call.parameters), message = "")
  }
}

private fun place(
  placeOrder: PlaceOrder,
  parameters: Parameters,
): HttpStatusCode {
  val order = parameters.toOrder() ?: return HttpStatusCode.BadRequest
  return when (placeOrder(order = order)) {
    PlaceOrderResult.Placed -> HttpStatusCode.Created
    PlaceOrderResult.AlreadyPlaced -> HttpStatusCode.Conflict
  }
}

private fun Parameters.toOrder(): Order? {
  val number = get(name = "number")?.let { OrderNumber.of(value = it) } ?: return null
  val quantity = get(name = "quantity")?.toIntOrNull()?.let { Quantity.of(value = it) } ?: return null
  return Order(number = number, quantity = quantity)
}
