package io.github.acxxcxx.zecwear.ui

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RoadmapTest {
    @Test
    fun `features in development come before planned ones`() {
        val stages = PlannedFeature.entries.map { it.stage }
        assertEquals(stages.sortedBy { it.ordinal }, stages)
    }

    @Test
    fun `every feature has its own title and description`() {
        val texts = PlannedFeature.entries.flatMap { listOf(it.title, it.description) }
        assertEquals(texts.size, texts.toSet().size)
        assertTrue(PlannedFeature.entries.any { it.stage == Stage.IN_DEVELOPMENT })
    }
}
