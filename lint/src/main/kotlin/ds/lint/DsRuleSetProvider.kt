package ds.lint

import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.api.RuleSet
import io.gitlab.arturbosch.detekt.api.RuleSetProvider

/** The counterpart of the web half's `ds lint`: an app draws with the theme and the widgets, never beside them. */
class DsRuleSetProvider : RuleSetProvider {
    override val ruleSetId: String = "ds"

    override fun instance(config: Config): RuleSet =
        RuleSet(
            ruleSetId,
            listOf(NoColorLiteral(config), NoUnitLiteral(config), NoMaterialImport(config), IconWordFits(config), RemoveIsABin(config)),
        )
}
