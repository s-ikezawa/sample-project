package domain

/**
 * 【サンプル実装】注文番号。`A-0001` のように、英大文字1つ、ハイフン、数字4桁で表す。
 *
 * @property value 書式を満たした文字列
 */
@JvmInline
value class OrderNumber private constructor(
  val value: String,
) {
  /** 注文番号を作る入り口。 */
  companion object {
    private val FORMAT = Regex(pattern = "[A-Z]-[0-9]{4}")

    /** [value] が書式に合わなければ null を返す。 */
    fun of(
      value: String,
    ): OrderNumber? = if (FORMAT.matches(input = value)) OrderNumber(value = value) else null
  }
}
