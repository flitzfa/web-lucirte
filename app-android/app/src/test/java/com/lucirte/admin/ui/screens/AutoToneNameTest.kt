package com.lucirte.admin.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class AutoToneNameTest {

    @Test
    fun `empty list suggests Variante 01`() {
        assertEquals("Variante 01", nextAutoToneName(emptyList()))
    }

    @Test
    fun `increments sequentially with two-digit padding`() {
        assertEquals("Variante 02", nextAutoToneName(listOf("Variante 01")))
        assertEquals("Variante 03", nextAutoToneName(listOf("Variante 01", "Variante 02")))
        assertEquals("Variante 10", nextAutoToneName((1..9).map { "Variante 0$it" }))
        assertEquals("Variante 11", nextAutoToneName(listOf("Variante 01", "Variante 10")))
    }

    @Test
    fun `handles renamed and custom variants gracefully`() {
        assertEquals("Variante 02", nextAutoToneName(listOf("Variante 01 Rosewood")))
        assertEquals("Variante 04", nextAutoToneName(listOf("Nude", "Variante 02", "Variante 03")))
        assertEquals("Variante 01", nextAutoToneName(listOf("100 ml", "50 ml")))
    }
}
