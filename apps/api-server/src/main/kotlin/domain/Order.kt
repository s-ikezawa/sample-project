package domain

/**
 * 【サンプル実装】注文。
 *
 * @property number 注文を1つに決める番号
 * @property quantity 注文した数量
 */
data class Order(
  val number: OrderNumber,
  val quantity: Quantity,
)
