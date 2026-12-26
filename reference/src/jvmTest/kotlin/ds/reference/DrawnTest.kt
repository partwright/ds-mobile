package ds.reference

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Every public widget against the gallery. */
class DrawnTest {
    @Test
    fun everyPublicWidgetIsDrawn() {
        val public = Regex("""^fun (?:<[^>]+> )?([A-Z]\w*)\(""", RegexOption.MULTILINE)
        val widgets = File(System.getProperty("ds.widgets")).listFiles { f -> f.extension == "kt" }!!
            .flatMap { f -> public.findAll(f.readText()).map { it.groupValues[1] } }.toSortedSet()
        assertTrue(widgets.isNotEmpty(), "no widgets found under ${System.getProperty("ds.widgets")}")
        assertEquals(widgets, SPECIMENS.map { it.name }.toSortedSet(), "the reference must draw every public widget, and only those")
    }
}
