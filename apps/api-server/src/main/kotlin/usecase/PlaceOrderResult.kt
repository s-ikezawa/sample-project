package usecase

/** 【サンプル実装】注文を受け付けた結果。 */
sealed interface PlaceOrderResult {
  /** 受け付けた。同じ内容の再送も含む。 */
  data object Placed : PlaceOrderResult

  /** 同じ番号で内容の違う注文がすでにあり、受け付けなかった。 */
  data object AlreadyPlaced : PlaceOrderResult
}
