package com.lucirte.admin.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifica que los valores placeholder de `.env.example` no se consideren configuración real.
 */
class FirebaseConfigManagerTest {

    @Test
    fun `rejects blank and example placeholder values`() {
        assertFalse(FirebaseConfigManager.isConfiguredValue(""))
        assertFalse(FirebaseConfigManager.isConfiguredValue("   "))
        assertFalse(FirebaseConfigManager.isConfiguredValue("TU_API_KEY"))
        assertFalse(FirebaseConfigManager.isConfiguredValue("tu-proyecto"))
        assertFalse(FirebaseConfigManager.isConfiguredValue("1:000000000000:web:0000000000000000000000"))
    }

    @Test
    fun `accepts real firebase credential strings`() {
        assertTrue(FirebaseConfigManager.isConfiguredValue("AIzaSyRealKeyExample123456"))
        assertTrue(FirebaseConfigManager.isConfiguredValue("lucirte-prod"))
        assertTrue(FirebaseConfigManager.isConfiguredValue("1:123456789012:web:abcdef1234567890abcdef"))
    }

    @Test
    fun `configuration hint points to env setup`() {
        val hint = FirebaseConfigManager.configurationHint
        assertTrue(hint.contains("app-android/.env.example"))
        assertTrue(hint.contains("app-android/.env"))
    }
}
