import com.intellij.lang.ASTNode
import io.github.ktlint.core.rule.engine.core.api.ElementType
import io.github.ktlint.core.rule.engine.core.api.RuleId
import io.github.ktlint.core.rule.engine.core.api.RuleV2
import io.github.ktlint.core.rule.engine.core.api.children
import io.github.ktlint.core.rule.engine.core.api.indent
import io.github.ktlint.core.rule.engine.core.api.isWhiteSpaceWithNewline
import io.github.ktlint.core.rule.engine.core.api.lastChildLeafOrSelf
import io.github.ktlint.core.rule.engine.core.api.nextCodeLeaf
import io.github.ktlint.core.rule.engine.core.api.nextLeaf
import io.github.ktlint.core.rule.engine.core.api.parent
import io.github.ktlint.core.rule.engine.core.api.upsertWhitespaceAfterMe

/**
 * アノテーションを、宣言の上の行に1つずつ書かせる。
 *
 * `standard:annotation` は、引数なしのアノテーションが1つだけなら宣言と同じ行に書くことを許すので、それを補う。
 * 引数、コンストラクター、プロパティのアクセサー、ラムダ、名前のない関数、object 式、enum の要素、分解宣言に
 * 付けたものは対象にしない。
 */
class AnnotationOnSeparateLineRule :
  RuleV2(
    ruleId = RuleId("$RULE_SET_ID:annotation-on-separate-line"),
    about = About(),
  ) {
  override fun beforeVisitChildNodes(
    node: ASTNode,
  ) {
    if (node.elementType != ElementType.ANNOTATION_ENTRY) return
    val declaration = node.annotatedDeclaration() ?: return
    val lastLeaf = node.lastChildLeafOrSelf
    val nextCode = lastLeaf.nextCodeLeaf ?: return
    val isFollowedByNewline = generateSequence(lastLeaf.nextLeaf) { it.nextLeaf }
      .takeWhile { it != nextCode }
      .any { it.isWhiteSpaceWithNewline }
    if (isFollowedByNewline) return

    emit(nextCode.startOffset, MESSAGE) { lastLeaf.upsertWhitespaceAfterMe(declaration.indent) }
  }

  private fun ASTNode.annotatedDeclaration(): ASTNode? = parent
    ?.takeIf { it.elementType == ElementType.MODIFIER_LIST }
    ?.parent
    ?.takeIf { it.elementType in DECLARATIONS }
    ?.takeUnless { it.isAnonymous() }

  /** companion object は名前がなくても宣言なので、object は式だけを名前なしとして扱う。 */
  private fun ASTNode.isAnonymous(): Boolean = when (elementType) {
    ElementType.OBJECT_DECLARATION -> parent?.elementType == ElementType.OBJECT_LITERAL
    else -> children.none { it.elementType == ElementType.IDENTIFIER }
  }

  companion object {
    const val MESSAGE = "アノテーションは宣言の上の行に1つずつ書く"

    private val DECLARATIONS = setOf(
      ElementType.CLASS,
      ElementType.OBJECT_DECLARATION,
      ElementType.FUN,
      ElementType.PROPERTY,
      ElementType.TYPEALIAS,
    )
  }
}
