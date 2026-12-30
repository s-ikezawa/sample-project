package domain

/**
 * 【サンプル実装】注文の数量。1 から 100 までの整数だけを表す。
 *
 * 範囲の外の数量は作れないので、受け取った側で範囲を確かめ直さなくてよい。
 *
 * @property value 1 以上 100 以下
 */
@JvmInline
value class Quantity private constructor(
  val value: Int,
) {
  /** 数量を作る入り口。 */
  companion object {
    private val RANGE = 1..100

    /** [value] が範囲の外なら null を返す。 */
    fun of(
      value: Int,
    ): Quantity? = if (value in RANGE) Quantity(value = value) else null
  }
}
