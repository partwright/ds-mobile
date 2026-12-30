package ds.lint

import io.gitlab.arturbosch.detekt.test.lint
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class RulesTest {
    @Test
    fun colorLiteralFailsAndAPaletteRolePasses() {
        assertEquals(1, NoColorLiteral().lint("val a = Color(0xFF000000)\nval b = Color(red = 1f)").size)
    }

    @Test
    fun inlineUnitFailsAndANamedConstantPasses() {
        val code = """
            val CONTROL = 30.dp
            private val TRACK = (-2).dp
            fun f() = Modifier.padding(12.dp).height(CONTROL)
            val title = TextStyle(fontSize = 13.sp)
            val fromTheme = Ds.space.space2
        """.trimIndent()
        assertEquals(listOf("12.dp", "13.sp"), NoUnitLiteral().lint(code).map { it.message.substringBefore(':') })
    }

    @Test
    fun materialImportFails() {
        val code = "import androidx.compose.material3.Text\nimport androidx.compose.foundation.text.BasicText\n"
        assertEquals(1, NoMaterialImport().lint(code).size)
    }

    @Test
    fun anIconWordLongerThanItsSquareFails() {
        val code = """
            fun f() {
                IconButton(icon, "Остановить запись и сохранить её", "stop", Modifier, "Остановить") {}
                IconButton(icon, "Новая", "new", word = "Новая запись") {}
                IconButton(icon, "Stop", "stop", word = "Остановитесь") {}
                IconButton(icon, "Stop", "stop", Modifier, "Stop it right now") {}
                IconButton(icon, "Undo", "undo", word = "Undo", reserve = listOf("Undo", "Восстановить")) {}
                IconButton(icon, "Res", "res", word = stringResource(Res.string.stop)) {}
            }
        """.trimIndent()
        assertEquals(
            listOf("\"Остановитесь\"", "\"Stop it right now\"", "\"Восстановить\""),
            IconWordFits().lint(code).map { it.message.substringBefore(':') },
        )
    }

    @Test
    fun aWordThatRemovesFailsAndABinOrASuppressedYesPasses() {
        val code = """
            fun f() {
                Button("Remove", "remove", kind = ButtonKind.DANGER) {}
                Button("Remove", "remove", Modifier, if (gone) ButtonKind.SECONDARY else ButtonKind.DANGER) {}
                IconButton(bin, "Remove", "remove", kind = ButtonKind.DANGER) {}
                Button("Save", "save", kind = ButtonKind.PRIMARY) {}
                Button("More", "more", onClick = { IconButton(bin, "Remove", "remove") {} })
            }

            @Suppress("RemoveIsABin")
            fun yes() = Button("Yes, remove", "remove_yes", kind = ButtonKind.DANGER) {}
        """.trimIndent()
        assertEquals(2, RemoveIsABin().lint(code).size)
    }

    @Test
    fun theLibraryObeysItsOwnLint() {
        val sources = System.getProperty("ds.sources").split(File.pathSeparator).map(::File)
        val found = sources.flatMap { root -> root.walk().filter { it.extension == "kt" }.toList() }.flatMap { file ->
            // A size or a red button in a test is its input, not the style's look.
            val looks = listOf(NoUnitLiteral(), RemoveIsABin()).takeUnless { "jvmTest" in file.path }.orEmpty()
            (looks + listOf(NoColorLiteral(), NoMaterialImport(), IconWordFits())).flatMap { rule ->
                rule.lint(file.readText()).map { "${file.name}: ${it.message}" }
            }
        }
        assertEquals(emptyList(), found)
    }
}
