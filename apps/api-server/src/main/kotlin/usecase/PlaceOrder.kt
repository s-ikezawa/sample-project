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
  /**
   * 同じ番号の注文は、最初の1つだけを受け付ける。同じ内容の再送は、受け付け済みとして成功にする。
   *
   * 再送かどうかは [Order] 全体を比べて決める。受付日時など、利用者が送らない値を [Order] に足すなら、比べる対象から外す。
   */
  operator fun invoke(
    order: Order,
  ): PlaceOrderResult {
    val saved = orders.addIfAbsent(order = order) ?: order
    return if (saved == order) PlaceOrderResult.Placed else PlaceOrderResult.Conflicting
  }
}
