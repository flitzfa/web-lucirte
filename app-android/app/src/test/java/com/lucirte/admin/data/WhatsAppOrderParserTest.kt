package com.lucirte.admin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests del parser de pedidos de WhatsApp de Lucirte (`src/js/cart.js`).
 */
class WhatsAppOrderParserTest {

    private val catalog = listOf(
        Product(
            id = "p1", name = "Lattafa Yara EDP", sku = "LC-001",
            price = 45000.0, costPrice = 28000.0, variants = listOf("100 ml", "50 ml")
        ),
        Product(
            id = "p2", name = "Labial Satinado Rosewood", sku = "LC-009",
            price = 18500.0, costPrice = 9500.0, variants = listOf("Rosewood", "Nude")
        ),
        Product(
            id = "p3", name = "Body Mist Vainilla Cálida", sku = "",
            price = 22000.0, costPrice = 11000.0
        ),
        Product(
            id = "p4", name = "Delineador Waterproof", sku = "LC-050",
            price = 7999.5, costPrice = 3800.0
        )
    )

    @Test
    fun `parses lucirte web cart format`() {
        val message = """
            Hola Lucirte! Quiero hacer este pedido:

            - 2 x Lattafa Yara EDP (100 ml) ($ 45.000 c/u) = $ 90.000
            - 1 x Body Mist Vainilla Cálida ($ 22.000 c/u) = $ 22.000

            Total estimado: $ 112.000
            Entrega: Retiro / Ver sin compromiso en Porteña
            Medio de pago: Transferencia
        """.trimIndent()

        val parsed = WhatsAppOrderParser.parse(message, catalog)

        assertEquals(2, parsed.items.size)
        assertEquals("p1", parsed.items[0].productId)
        assertEquals("Lattafa Yara EDP", parsed.items[0].productName)
        assertEquals("100 ml", parsed.items[0].variant)
        assertEquals(2, parsed.items[0].quantity)
        assertEquals(45000.0, parsed.items[0].unitPrice, 0.01)
        assertEquals(28000.0, parsed.items[0].unitCost, 0.01)

        assertEquals("p3", parsed.items[1].productId)
        assertEquals("", parsed.items[1].variant)
        assertEquals(1, parsed.items[1].quantity)
        assertEquals(22000.0, parsed.items[1].unitPrice, 0.01)

        assertEquals("Transferencia", parsed.paymentMethod)
        assertEquals("Retiro / Ver sin compromiso en Porteña", parsed.deliveryMethod)
    }

    @Test
    fun `parses numbered message with sku and variant`() {
        val message = """
            ¡Hola *Lucirte*! Quiero hacer el siguiente pedido:

            1. 2 × *Lattafa Yara EDP* (Ref: LC-001) (100 ml): $ 90.000
            2. 3 × *Labial Satinado Rosewood* (Ref: LC-009): $ 55.500

            *Total estimado: $ 145.500*

            *Entrega:* Retiro en Porteña
            *Pago:* Efectivo
        """.trimIndent()

        val parsed = WhatsAppOrderParser.parse(message, catalog)

        assertEquals(2, parsed.items.size)
        assertEquals("p1", parsed.items[0].productId)
        assertEquals("100 ml", parsed.items[0].variant)
        assertEquals(2, parsed.items[0].quantity)
        assertEquals("p2", parsed.items[1].productId)
        assertEquals(3, parsed.items[1].quantity)
        assertEquals(18500.0, parsed.items[1].unitPrice, 0.01)
        assertEquals("Efectivo", parsed.paymentMethod)
        assertEquals("Retiro en Porteña", parsed.deliveryMethod)
    }

    @Test
    fun `parses items without match and keeps original name`() {
        val message = """
            - 1 x Perfume edición limitada ($ 31.000 c/u) = $ 31.000
            Total estimado: $ 31.000
        """.trimIndent()

        val parsed = WhatsAppOrderParser.parse(message, catalog)

        assertEquals(1, parsed.items.size)
        assertEquals("", parsed.items[0].productId)
        assertEquals("Perfume edición limitada", parsed.items[0].productName)
        assertEquals(31000.0, parsed.items[0].unitPrice, 0.01)
        assertNull(parsed.paymentMethod)
        assertNull(parsed.deliveryMethod)
    }

    @Test
    fun `parses argentine prices with thousands dots and decimals`() {
        val message = """
            1. 2 × *Delineador Waterproof* (Ref: LC-050) (Negro): $ 15.999
            2. 4 × *Body Mist Vainilla Cálida*: $ 1.000.500
        """.trimIndent()

        val parsed = WhatsAppOrderParser.parse(message, catalog)

        assertEquals(2, parsed.items.size)
        assertEquals(7999.5, parsed.items[0].unitPrice, 0.01)
        assertEquals("Negro", parsed.items[0].variant)
        assertEquals(250125.0, parsed.items[1].unitPrice, 0.5)
        assertEquals(4, parsed.items[1].quantity)
    }

    @Test
    fun `parses flattened single line message`() {
        val flattened = "Hola Lucirte! Quiero hacer este pedido: " +
            "- 1 x Lattafa Yara EDP (50 ml) ($ 45.000 c/u) = $ 45.000 " +
            "- 2 x Delineador Waterproof ($ 8.000 c/u) = $ 16.000 " +
            "Total estimado: $ 61.000 Entrega: Envío en Porteña Medio de pago: Transferencia"

        val parsed = WhatsAppOrderParser.parse(flattened, catalog)

        assertEquals(2, parsed.items.size)
        assertEquals("50 ml", parsed.items[0].variant)
        assertEquals("p1", parsed.items[0].productId)
        assertEquals("p4", parsed.items[1].productId)
        assertEquals(2, parsed.items[1].quantity)
        assertEquals("Envío en Porteña", parsed.deliveryMethod)
        assertEquals("Transferencia", parsed.paymentMethod)
    }

    @Test
    fun `does not invent items from unrelated chat`() {
        val parsed = WhatsAppOrderParser.parse("Hola, ¿tenés stock de labiales nude?", catalog)

        assertTrue(parsed.items.isEmpty())
        assertNull(parsed.paymentMethod)
        assertNull(parsed.deliveryMethod)
    }

    @Test
    fun `handles accented and lowercase product names`() {
        val message = """
            1. 2 × *body mist vainilla calida*: $ 44.000
        """.trimIndent()

        val parsed = WhatsAppOrderParser.parse(message, catalog)

        assertEquals("p3", parsed.items[0].productId)
        assertEquals("Body Mist Vainilla Cálida", parsed.items[0].productName)
        assertEquals(22000.0, parsed.items[0].unitPrice, 0.01)
    }

    @Test
    fun `calculates sale deposit and profit correctly`() {
        val sale = Sale(
            id = "s1",
            customerName = "Sofía",
            items = listOf(
                SaleItem(productId = "p1", productName = "Lattafa Yara EDP", quantity = 2, unitPrice = 45000.0, unitCost = 28000.0)
            ),
            discount = 5000.0,
            shipping = 3000.0,
            paidAmount = 30000.0,
            status = SaleStatus.PENDING
        )

        assertEquals(88000.0, sale.total, 0.01)
        assertEquals(56000.0, sale.totalCost, 0.01)
        assertEquals(29000.0, sale.estimatedProfit, 0.01)
        assertTrue(sale.hasCostData)
        assertEquals(58000.0, sale.remainingAmount, 0.01)
        assertTrue(sale.isDepositOnly)

        val roundtrip = Sale.fromMap("s1", sale.toMap())
        assertEquals(sale.customerName, roundtrip.customerName)
        assertEquals(1, roundtrip.items.size)
        assertEquals(88000.0, roundtrip.total, 0.01)
        assertEquals(56000.0, roundtrip.totalCost, 0.01)
        assertEquals(29000.0, roundtrip.estimatedProfit, 0.01)
        assertEquals(58000.0, roundtrip.remainingAmount, 0.01)
    }
}
