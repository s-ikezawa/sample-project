import io.github.ktlint.core.test.KtLintAssertThat.Companion.assertThatRule
import kotlin.test.Test

class AnnotationOnSeparateLineRuleTest {
  private val assertThatCode = assertThatRule { AnnotationOnSeparateLineRule() }

  @Test
  fun `引数なしのアノテーション1つでも上の行に移す`() {
    assertThatCode("@JvmInline value class UserId(val value: Long)")
      .hasLintViolation(1, 12, AnnotationOnSeparateLineRule.MESSAGE)
      .isFormattedAs("@JvmInline\nvalue class UserId(val value: Long)")
  }

  @Test
  fun `複数のアノテーションは1つずつ別の行にする`() {
    assertThatCode("@Service @Primary class Foo").isFormattedAs("@Service\n@Primary\nclass Foo")
  }

  @Test
  fun `クラスの中の宣言は字下げを保つ`() {
    assertThatCode("class Foo {\n    @Transactional fun save() {}\n\n    @Autowired lateinit var repo: Repo\n}")
      .isFormattedAs(
        "class Foo {\n    @Transactional\n    fun save() {}\n\n    @Autowired\n    lateinit var repo: Repo\n}",
      )
  }

  @Test
  fun `object と typealias も対象にする`() {
    assertThatCode("@Foo object Bar").isFormattedAs("@Foo\nobject Bar")
    assertThatCode("@Foo typealias Bar = String").isFormattedAs("@Foo\ntypealias Bar = String")
  }

  @Test
  fun `名前のない companion object も対象にする`() {
    assertThatCode("class Foo {\n    @Bar companion object\n}")
      .isFormattedAs("class Foo {\n    @Bar\n    companion object\n}")
  }

  @Test
  fun `すでに上の行にあれば何もしない`() {
    assertThatCode("@Service // 理由\n@Primary\nclass Foo").hasNoLintViolations()
  }

  @Test
  fun `宣言以外に付けたものは対象にしない`() {
    val code =
      """
      class Foo @Inject constructor(@Named private val bar: Bar) {
          val name: String
              @Synchronized get() = "x"

          val lambda = @Composable { 1 }

          val anonymous = @Foo fun(x: Int): Int = x

          val expression = @Foo object : Any() {}

          fun find(@PathVariable id: Long) {}
      }
      """.trimIndent()
    assertThatCode(code).hasNoLintViolations()
  }
}
