package adapter.persistence

import domain.Order
import domain.OrderNumber
import usecase.OrderRepository
import java.util.concurrent.ConcurrentHashMap

/** 【サンプル実装】注文をメモリーに保存する。サーバーを止めると、すべて消える。 */
class InMemoryOrderRepository : OrderRepository {
  private val orders = ConcurrentHashMap<OrderNumber, Order>()

  override fun addIfAbsent(
    order: Order,
  ): Boolean = orders.putIfAbsent(order.number, order) == null
}
