package usecase

/** 【サンプル実装】注文を受け付けた結果。 */
sealed interface PlaceOrderResult {
  /** 受け付けた。 */
  data object Placed : PlaceOrderResult

  /** 同じ番号の注文がすでにあり、受け付けなかった。 */
  data object AlreadyPlaced : PlaceOrderResult
}
