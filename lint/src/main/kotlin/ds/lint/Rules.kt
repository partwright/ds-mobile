package ds.lint

import io.gitlab.arturbosch.detekt.api.CodeSmell
import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.api.Debt
import io.gitlab.arturbosch.detekt.api.Entity
import io.gitlab.arturbosch.detekt.api.Issue
import io.gitlab.arturbosch.detekt.api.Rule
import io.gitlab.arturbosch.detekt.api.Severity
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtConstantExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtImportDirective
import org.jetbrains.kotlin.psi.KtLambdaArgument
import org.jetbrains.kotlin.psi.KtPrefixExpression
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtStringTemplateExpression
import org.jetbrains.kotlin.psi.psiUtil.getStrictParentOfType

/** A colour is a palette role: `Color(0x…)` in an app is a hex the theme does not know. */
class NoColorLiteral(config: Config = Config.empty) : Rule(config) {
    override val issue = Issue(javaClass.simpleName, Severity.Style, "A colour comes from Ds.palette, not a hex literal.", Debt.FIVE_MINS)

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val arg = expression.valueArguments.singleOrNull()?.getArgumentExpression()
        if (expression.calleeExpression?.text == "Color" && arg is KtConstantExpression && arg.text.startsWith("0x", ignoreCase = true)) {
            report(CodeSmell(issue, Entity.from(expression), "${expression.text}: take a role from Ds.palette"))
        }
    }
}

/**
 * A size is a theme step: `12.dp` or `13.sp` inline is a stray number. A named layout constant,
 * an UPPER_CASE property, may hold one, as a widget's fixed geometry does.
 */
class NoUnitLiteral(config: Config = Config.empty) : Rule(config) {
    override val issue = Issue(javaClass.simpleName, Severity.Style, "A size comes from Ds.space or Ds.type, or a named layout constant.", Debt.FIVE_MINS)

    override fun visitDotQualifiedExpression(expression: KtDotQualifiedExpression) {
        super.visitDotQualifiedExpression(expression)
        val unit = expression.selectorExpression?.text
        val receiver = expression.receiverExpression.let { if (it is KtPrefixExpression) it.baseExpression else it }
        if (unit !in UNITS || receiver !is KtConstantExpression) return
        val owner = expression.getStrictParentOfType<KtProperty>()?.name
        if (owner != null && CONSTANT.matches(owner)) return
        report(CodeSmell(issue, Entity.from(expression), "${expression.text}: use a theme step or a named layout constant"))
    }

    private companion object {
        val UNITS = setOf("dp", "sp")
        val CONSTANT = Regex("[A-Z][A-Z0-9_]*")
    }
}

/** Foundation only: Material brings its own look, which the style refuses. */
class NoMaterialImport(config: Config = Config.empty) : Rule(config) {
    override val issue = Issue(javaClass.simpleName, Severity.Style, "No androidx.compose.material import: draw with ds widgets.", Debt.TWENTY_MINS)

    override fun visitImportDirective(importDirective: KtImportDirective) {
        super.visitImportDirective(importDirective)
        val path = importDirective.importPath?.pathStr ?: return
        if (path.startsWith("androidx.compose.material")) {
            report(CodeSmell(issue, Entity.from(importDirective), "$path: Material is outside the style"))
        }
    }
}

/**
 * What removes is a bin: a text `Button` of `ButtonKind.DANGER` takes the main action's room. The yes to
 * a question is spelled out, under a `@Suppress` that says so.
 */
class RemoveIsABin(config: Config = Config.empty) : Rule(config) {
    override val issue = Issue(javaClass.simpleName, Severity.Style, "What removes is a bin, an IconButton, not a button of text.", Debt.FIVE_MINS)

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        if (expression.calleeExpression?.text != "Button") return
        // By the value, not the argument's name: the kind may be passed by place or chosen by an `if`.
        if (expression.valueArguments.any { it !is KtLambdaArgument && DANGER.containsMatchIn(it.text) }) {
            report(CodeSmell(issue, Entity.from(expression), "Button of ButtonKind.DANGER: use an IconButton with a bin"))
        }
    }

    private companion object {
        val DANGER = Regex("\\bButtonKind\\.DANGER\\b")
    }
}

/**
 * An icon button's word fits its square: one or two words, each of at most ten letters, the
 * library's `WORD_LETTERS`. Literals only, `word` and `reserve`; a string resource goes unread.
 */
class IconWordFits(config: Config = Config.empty) : Rule(config) {
    override val issue = Issue(javaClass.simpleName, Severity.Defect, "An icon button's word is one or two words of at most ten letters; the rest goes in its name.", Debt.FIVE_MINS)

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        if (expression.calleeExpression?.text != "IconButton") return
        val args = expression.valueArguments
        val word = args.firstOrNull { it.getArgumentName()?.asName?.asString() == "word" }
            ?: args.getOrNull(WORD_AT)?.takeIf { !it.isNamed() && args.take(WORD_AT).none { a -> a.isNamed() } }
        val reserve = args.firstOrNull { it.getArgumentName()?.asName?.asString() == "reserve" }?.getArgumentExpression()
        val literals = listOfNotNull(word?.getArgumentExpression()) +
            ((reserve as? KtCallExpression)?.valueArguments?.mapNotNull { it.getArgumentExpression() } ?: emptyList())
        literals.filterIsInstance<KtStringTemplateExpression>().filter { !it.hasInterpolation() }.forEach { literal ->
            val text = literal.entries.joinToString("") { it.text }
            val words = text.trim().split(SPACE)
            if (words.size > WORDS || words.any { it.length > LETTERS }) {
                report(CodeSmell(issue, Entity.from(literal), "\"$text\": at most $WORDS words of $LETTERS letters under an icon"))
            }
        }
    }

    private companion object {
        const val WORD_AT = 4
        const val WORDS = 2
        const val LETTERS = 10
        val SPACE = Regex("\\s+")
    }
}
