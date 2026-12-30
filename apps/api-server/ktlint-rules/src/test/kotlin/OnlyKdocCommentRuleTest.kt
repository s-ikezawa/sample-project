import io.github.ktlint.core.test.KtLintAssertThat.Companion.assertThatRule
import kotlin.test.Test

class OnlyKdocCommentRuleTest {
  private val assertThatCode = assertThatRule { OnlyKdocCommentRule() }

  @Test
  fun `行コメントを禁止する`() {
    assertThatCode("val a = 1 // 理由")
      .hasLintViolationWithoutAutoCorrect(1, 11, OnlyKdocCommentRule.COMMENT_MESSAGE)
  }

  @Test
  fun `ブロックコメントを禁止する`() {
    assertThatCode("/* 理由 */\nval a = 1")
      .hasLintViolationWithoutAutoCorrect(1, 1, OnlyKdocCommentRule.COMMENT_MESSAGE)
  }

  @Test
  fun `関数の中の KDoc を禁止する`() {
    assertThatCode("fun a() {\n    /** 理由 */\n    val b = 1\n}")
      .hasLintViolationWithoutAutoCorrect(2, 5, OnlyKdocCommentRule.KDOC_MESSAGE)
  }

  @Test
  fun `式の途中の KDoc を禁止する`() {
    assertThatCode("fun a() = /** 理由 */ 1")
      .hasLintViolationWithoutAutoCorrect(1, 11, OnlyKdocCommentRule.KDOC_MESSAGE)
  }

  @Test
  fun `匿名 object の中の KDoc を禁止する`() {
    assertThatCode("val a = object : Runnable {\n    /** 理由 */\n    override fun run() = Unit\n}")
      .hasLintViolationWithoutAutoCorrect(2, 5, OnlyKdocCommentRule.KDOC_MESSAGE)
  }

  @Test
  fun `コンストラクターのプロパティに付けた KDoc を禁止する`() {
    assertThatCode("/** 条件 */\nclass A(\n    /** 1 以上 */\n    val limit: Int,\n)")
      .hasLintViolationWithoutAutoCorrect(3, 5, OnlyKdocCommentRule.PARAMETER_MESSAGE)
  }

  @Test
  fun `空の KDoc を禁止する`() {
    assertThatCode("/** */\nclass A")
      .hasLintViolationWithoutAutoCorrect(1, 1, OnlyKdocCommentRule.EMPTY_MESSAGE)
  }

  @Test
  fun `記号だけの KDoc を禁止する`() {
    assertThatCode("/**\n *\n */\nclass A")
      .hasLintViolationWithoutAutoCorrect(1, 1, OnlyKdocCommentRule.EMPTY_MESSAGE)
  }

  @Test
  fun `説明のない property を禁止する`() {
    assertThatCode(
      "/**\n * 条件\n *\n * @property limit\n * @property size 1 以上\n */\nclass A(val limit: Int, val size: Int)",
    ).hasLintViolationWithoutAutoCorrect(1, 1, OnlyKdocCommentRule.TAG_MESSAGE)
  }

  @Test
  fun `説明が次の行にある param を許す`() {
    assertThatCode("/**\n * 挨拶\n *\n * @param name\n *   空文字は不可\n */\nfun a(name: String) = name")
      .hasNoLintViolations()
  }

  @Test
  fun `コードブロックの中の param は説明がなくても許す`() {
    assertThatCode("/**\n * 例\n *\n * ```\n * @param x\n * @Foo\n * ```\n */\nclass A")
      .hasNoLintViolations()
  }

  @Test
  fun `行の途中の記号はコードブロックとして扱わない`() {
    assertThatCode("/**\n * 記号 ``` を書く。\n *\n * @param x\n * @param y 記号 ``` の数\n */\nfun a(x: Int, y: Int) = x + y")
      .hasLintViolationWithoutAutoCorrect(1, 1, OnlyKdocCommentRule.TAG_MESSAGE)
  }

  @Test
  fun `行頭にある1行のコードはコードブロックとして扱わない`() {
    assertThatCode("/**\n * ```x``` を書く\n *\n * @param x\n */\nfun a(x: Int) = x")
      .hasLintViolationWithoutAutoCorrect(1, 1, OnlyKdocCommentRule.TAG_MESSAGE)
  }

  @Test
  fun `宣言の KDoc と文字列の中の記号は許す`() {
    val code =
      """
      /** クラス */
      class Foo {
          /** プロパティ */
          val url = "http://example.com /* x */"

          /** 関数 */
          fun bar() {}

          /** 名前のない companion object */
          companion object
      }

      /** enum */
      enum class Baz {
          /** 要素 */
          A,
      }
      """.trimIndent()
    assertThatCode(code).hasNoLintViolations()
  }
}
