import io.github.ktlint.core.cli.ruleset.core.api.RuleSetV2Provider
import io.github.ktlint.core.rule.engine.core.api.RuleSetId
import io.github.ktlint.core.rule.engine.core.api.RuleV2Provider

internal const val RULE_SET_ID = "project"

/** このプロジェクトの独自の規則を ktlint に登録する。 */
class ProjectRuleSetProvider : RuleSetV2Provider(RuleSetId(RULE_SET_ID)) {
  override fun getRuleProviders(): Set<RuleV2Provider> = setOf(
    RuleV2Provider { AnnotationOnSeparateLineRule() },
    RuleV2Provider { OnlyKdocCommentRule() },
  )
}
