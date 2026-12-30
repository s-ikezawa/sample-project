import com.intellij.lang.ASTNode
import io.github.ktlint.core.rule.engine.core.api.ElementType
import io.github.ktlint.core.rule.engine.core.api.RuleId
import io.github.ktlint.core.rule.engine.core.api.RuleV2
import io.github.ktlint.core.rule.engine.core.api.parent

/**
 * 宣言に付けた KDoc 以外のコメントを禁止する。
 *
 * コードの中のコメントは、コードが変わっても直されずに古くなりやすいので残さない。
 * 関数の中や式の途中に KDoc の形で書いたコメントも、仕様書に出ないので禁止する。
 * KDoc を必須にする検査を中身のない KDoc で通せないように、空の KDoc と説明のないタグも禁止する。
 * 消してよいかは人が決めるので、自動では直さない。
 */
class OnlyKdocCommentRule :
  RuleV2(
    ruleId = RuleId("$RULE_SET_ID:only-kdoc-comment"),
    about = About(),
  ) {
  override fun beforeVisitChildNodes(
    node: ASTNode,
  ) {
    val message = when (node.elementType) {
      ElementType.EOL_COMMENT, ElementType.BLOCK_COMMENT -> COMMENT_MESSAGE
      ElementType.KDOC -> node.kdocViolation() ?: return
      else -> return
    }
    emit(node.startOffset, message)
  }

  private fun ASTNode.kdocViolation(): String? {
    val content = kdocContent()
    return when {
      parent?.elementType == ElementType.VALUE_PARAMETER -> PARAMETER_MESSAGE
      !isOnDocumentedDeclaration() -> KDOC_MESSAGE
      content.isBlank() -> EMPTY_MESSAGE
      content.replace(CODE_BLOCK, "(コード)").hasTagWithoutDescription() -> TAG_MESSAGE
      else -> null
    }
  }

  private fun ASTNode.kdocContent(): String = text
    .removePrefix("/**")
    .removeSuffix("*/")
    .lines()
    .joinToString("\n") { it.trim().trimStart('*').trim() }

  private fun String.hasTagWithoutDescription(): Boolean = DESCRIBED_TAG.findAll(this).any { tag ->
    val (nameAndDescription) = tag.destructured
    nameAndDescription.trim().split(WHITESPACE, limit = 2).size < 2
  }

  private fun ASTNode.isOnDocumentedDeclaration(): Boolean {
    val declaration = parent ?: return false
    return declaration.elementType in DOCUMENTED_DECLARATIONS &&
      declaration.firstChildNode == this &&
      generateSequence(declaration) { it.parent }.none { it.elementType in LOCAL_SCOPES }
  }

  companion object {
    const val COMMENT_MESSAGE = "KDoc 以外のコメントは書かない。説明は宣言の KDoc に書く"
    const val KDOC_MESSAGE = "KDoc はクラス、関数、プロパティなどの宣言にだけ書く"
    const val PARAMETER_MESSAGE = "引数の説明は、クラスや関数の KDoc に @property か @param で書く"
    const val EMPTY_MESSAGE = "KDoc の中身がない。名前と型から分からないことを書く"
    const val TAG_MESSAGE = "@property と @param には説明を書く"

    private val CODE_BLOCK = Regex("""(?ms)^(`{3,}(?=[^`\n]*$)|~{3,}).*?(?:^\1|\z)""")
    private val DESCRIBED_TAG = Regex("""^@(?:property|param)\b(.*(?:\n(?!@).*)*)""", RegexOption.MULTILINE)
    private val WHITESPACE = Regex("""\s+""")
    private val LOCAL_SCOPES = setOf(ElementType.BLOCK, ElementType.OBJECT_LITERAL)

    private val DOCUMENTED_DECLARATIONS = setOf(
      ElementType.CLASS,
      ElementType.OBJECT_DECLARATION,
      ElementType.FUN,
      ElementType.PROPERTY,
      ElementType.TYPEALIAS,
      ElementType.ENUM_ENTRY,
      ElementType.SECONDARY_CONSTRUCTOR,
    )
  }
}
