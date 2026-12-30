package usecase

import domain.Order

/**
 * 【サンプル実装】注文の保存先。
 *
 * ユースケースが必要とする操作だけをここで決め、実装は外側の `adapter.persistence` に置く。
 */
interface OrderRepository {
  /**
   * 同じ番号の注文がなければ保存して null、すでにあれば何も変えずに保存済みの注文を返す。
   *
   * 同じ番号で同時に呼ばれても、null を返すのは1回だけ。確認と保存を分けずに、1つの操作で行う。
   */
  fun addIfAbsent(
    order: Order,
  ): Order?
}
