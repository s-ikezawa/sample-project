package usecase

import domain.Order

/**
 * 【サンプル実装】注文の保存先。
 *
 * ユースケースが必要とする操作だけをここで決め、実装は外側の `adapter.persistence` に置く。
 */
interface OrderRepository {
  /** 同じ番号の注文がなければ保存して true、すでにあれば何も変えずに false を返す。 */
  fun addIfAbsent(
    order: Order,
  ): Boolean
}
