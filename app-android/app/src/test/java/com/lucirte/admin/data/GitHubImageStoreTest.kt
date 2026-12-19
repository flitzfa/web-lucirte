package com.lucirte.admin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Verifica la resolución de fallback a raw.githubusercontent.com para fotos recién subidas.
 */
class GitHubImageStoreTest {

    @Test
    fun `converts github pages image url to raw url`() {
        val pagesUrl = "${GitHubImageStore.PAGES_BASE}p/product-1234.jpg"
        val rawUrl = GitHubImageStore.fallbackRawUrl(pagesUrl)

        assertEquals(
            "https://raw.githubusercontent.com/flitzfa/lucirte-imagenes/main/p/product-1234.jpg",
            rawUrl
        )
    }

    @Test
    fun `returns null for already raw external or blank urls`() {
        val alreadyRaw = "https://raw.githubusercontent.com/flitzfa/lucirte-imagenes/main/p/product-1234.jpg"
        assertNull(GitHubImageStore.fallbackRawUrl(alreadyRaw))
        assertNull(GitHubImageStore.fallbackRawUrl("https://example.com/foto.jpg"))
        assertNull(GitHubImageStore.fallbackRawUrl(""))
    }
}
