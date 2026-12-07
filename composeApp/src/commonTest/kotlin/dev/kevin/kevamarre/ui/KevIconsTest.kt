package dev.kevin.kevamarre.ui

import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.addPathNodes
import dev.kevin.kevamarre.ui.components.KevIcons
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Les arcs SVG écrits en abrégé (« a2 2 0 012 2 ») ne sont pas lus de la même façon partout : sur Android,
 * les icônes perdaient leurs courbes. Chaque arc est donc écrit en toutes lettres, et vérifié ici.
 */
class KevIconsTest {
    private val arcCommand = Regex("[aA]([^a-zA-Z]*)")

    private fun paths(node: VectorNode): List<VectorPath> =
        when (node) {
            is VectorPath -> listOf(node)
            is VectorGroup -> node.flatMap { paths(it) }
        }

    private fun arcs(source: String): List<List<String>> =
        arcCommand.findAll(source).toList().map {
            it.groupValues[1]
                .trim()
                .split(Regex("[\\s,]+"))
        }

    @Test
    fun `chaque arc a ses sept valeurs separees et des drapeaux 0 ou 1`() {
        KevIcons.all
        assertEquals(17, KevIcons.sources.size)
        val checked =
            KevIcons.sources.flatMap { (name, sources) -> sources.flatMap { arcs(it) }.map { name to it } }
        assertTrue(checked.isNotEmpty())
        for ((name, args) in checked) {
            assertEquals(0, args.size % ARC_ARGS, "$name : arc mal écrit $args")
            for (a in args.chunked(ARC_ARGS)) {
                assertTrue(a[3] in FLAGS && a[4] in FLAGS, "$name : drapeaux d'arc $a")
                assertTrue(a.all { it.toFloatOrNull() != null }, "$name : valeurs $a")
            }
        }
    }

    @Test
    fun `le trace lu garde tous les arcs ecrits`() {
        for (icon in KevIcons.all) {
            val sources = KevIcons.sources.getValue(icon.name)
            val written = sources.sumOf { s -> arcs(s).sumOf { it.size / ARC_ARGS } }
            val read =
                paths(icon.root).sumOf { p ->
                    p.pathData.count { it is PathNode.ArcTo || it is PathNode.RelativeArcTo }
                }
            assertEquals(written, read, icon.name)
            assertEquals(sources.size, paths(icon.root).size, icon.name)
            assertEquals(sources.map { addPathNodes(it) }, paths(icon.root).map { it.pathData }, icon.name)
        }
    }

    private companion object {
        const val ARC_ARGS = 7
        val FLAGS = setOf("0", "1")
    }
}
