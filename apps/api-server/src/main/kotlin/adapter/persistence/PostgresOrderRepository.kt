package adapter.persistence

import domain.Order
import domain.OrderNumber
import domain.Quantity
import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.Jdbi
import usecase.OrderRepository

/**
 * 【サンプル実装】注文を PostgreSQL の `orders` に保存する。
 *
 * @param jdbi 接続先
 */
class PostgresOrderRepository(
  private val jdbi: Jdbi,
) : OrderRepository {
  override fun addIfAbsent(
    order: Order,
  ): Order? = jdbi.withHandle<Order?, RuntimeException> { handle ->
    if (insert(handle = handle, order = order)) null else find(handle = handle, number = order.number)
  }

  /** 保存できたら true。同じ番号の注文が同時に来ても、true になるのは1つだけ。 */
  private fun insert(
    handle: Handle,
    order: Order,
  ): Boolean {
    val sql = """
      insert into orders (number, quantity)
      values (:number, :quantity)
      on conflict (number) do nothing
    """
    val inserted = handle
      .createUpdate(sql)
      .bind("number", order.number.value)
      .bind("quantity", order.quantity.value)
      .execute()
    return inserted == 1
  }

  private fun find(
    handle: Handle,
    number: OrderNumber,
  ): Order {
    val quantity: Int? = handle
      .createQuery("select quantity from orders where number = :number")
      .bind("number", number.value)
      .mapTo(Int::class.java)
      .one()
    return Order(
      number = number,
      quantity = checkNotNull(value = quantity?.let { Quantity.of(value = it) }) { "保存されている数量が正しくない: $quantity" },
    )
  }
}
