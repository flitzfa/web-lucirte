package com.lucirte.admin.ui.screens

import com.lucirte.admin.data.Product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductListFilterSortTest {

    private val sampleProducts = listOf(
        Product(
            id = "1",
            name = "Lattafa Yara EDP",
            category = "Perfumes",
            price = 45000.0,
            image = "https://example.com/1.jpg",
            variants = listOf("100 ml", "50 ml"),
            sku = "LC-001",
            createdAt = 100L,
            paused = false
        ),
        Product(
            id = "2",
            name = "Labial Satinado",
            category = "Labiales",
            price = 18500.0,
            image = "",
            variants = listOf("Rosewood", "Nude"),
            sku = "LC-009",
            createdAt = 300L,
            paused = true,
            outOfStockVariants = listOf("Nude")
        ),
        Product(
            id = "3",
            name = "Body Mist Vainilla Cálida",
            category = "Body Mist",
            price = 22000.0,
            image = "https://example.com/3.jpg",
            variants = emptyList(),
            sku = "BM-05",
            createdAt = 200L,
            paused = false
        )
    )

    @Test
    fun searchMatchesSkuAndVariantAccentsIgnored() {
        val bySku = filterAndSortProducts(sampleProducts, "Todos", "lc-009", ProductSortOption.NEWEST)
        assertEquals(listOf("2"), bySku.map { it.id })

        val byVariant = filterAndSortProducts(sampleProducts, "Todos", "rosewood", ProductSortOption.NEWEST)
        assertEquals(listOf("2"), byVariant.map { it.id })

        val byName = filterAndSortProducts(sampleProducts, "Todos", "calida", ProductSortOption.NEWEST)
        assertEquals(listOf("3"), byName.map { it.id })
    }

    @Test
    fun sortOptionsOrderProductsCorrectly() {
        assertEquals(
            listOf("2", "3", "1"),
            filterAndSortProducts(sampleProducts, "Todos", "", ProductSortOption.NEWEST).map { it.id }
        )
        assertEquals(
            listOf("3", "2", "1"),
            filterAndSortProducts(sampleProducts, "Todos", "", ProductSortOption.NAME_ASC).map { it.id }
        )
        assertEquals(
            listOf("2", "3", "1"),
            filterAndSortProducts(sampleProducts, "Todos", "", ProductSortOption.PRICE_ASC).map { it.id }
        )
        assertEquals(
            listOf("1", "3", "2"),
            filterAndSortProducts(sampleProducts, "Todos", "", ProductSortOption.PRICE_DESC).map { it.id }
        )
        assertEquals(
            "2",
            filterAndSortProducts(sampleProducts, "Todos", "", ProductSortOption.MISSING_IMAGE).first().id
        )
        assertEquals(
            "2",
            filterAndSortProducts(sampleProducts, "Todos", "", ProductSortOption.PAUSED_FIRST).first().id
        )
    }

    @Test
    fun productFromMapIsBackwardCompatibleAndPreservesStockFields() {
        val legacy = Product.fromMap("legacy", mapOf("name" to "Afnan 9PM", "price" to 52000))
        assertFalse(legacy.paused)
        assertTrue(legacy.outOfStockVariants.isEmpty())
        assertEquals("perfumes", legacy.category)

        val roundtrip = Product.fromMap("2", sampleProducts[1].toMap())
        assertTrue(roundtrip.paused)
        assertEquals(listOf("Nude"), roundtrip.outOfStockVariants)
    }
}
