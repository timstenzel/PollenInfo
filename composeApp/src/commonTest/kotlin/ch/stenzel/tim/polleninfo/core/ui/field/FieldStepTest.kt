package ch.stenzel.tim.polleninfo.core.ui.field

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class FieldStepTest {

    @Test
    fun `each field leads to its neighbours`() {
        val (first, second, third) = fieldSteps(3)

        assertSame(second.own, first.next)
        assertSame(first.own, second.previous)
        assertSame(third.own, second.next)
        assertSame(second.own, third.previous)
    }

    @Test
    fun `the first field has none before it and the last none after it`() {
        val steps = fieldSteps(3)

        assertNull(steps.first().previous)
        assertNull(steps.last().next)
    }

    @Test
    fun `every field has a focus of its own`() {
        assertEquals(3, fieldSteps(3).map { it.own }.distinct().size)
    }
}
