package usecase

import domain.Order

/**
 * 【サンプル実装】注文を受け付けるユースケース。
 *
 * @param orders 受け付けた注文の保存先
 */
class PlaceOrder(
  private val orders: OrderRepository,
) {
  /** 同じ番号の注文は、最初の1つだけを受け付ける。 */
  operator fun invoke(
    order: Order,
  ): PlaceOrderResult =
    if (orders.addIfAbsent(order = order)) PlaceOrderResult.Placed else PlaceOrderResult.AlreadyPlaced
}
