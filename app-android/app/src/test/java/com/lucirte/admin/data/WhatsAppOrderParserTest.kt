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

    @Test
    fun `parses exact cart js items with and without variant and no space after dollar`() {
        val message = """
            Hola Lucirte! Quiero hacer este pedido:

            - 2 x Lattafa Yara Eau de Parfum 100 ml ($28.500 c/u) = $57.000
            - 1 x Labial Mate Terciopelo (Rojo Rubí) ($8.900 c/u) = $8.900

            Total estimado: $65.900
            Entrega: Retiro / Ver sin compromiso en Porteña
            Medio de pago: En 2 veces (dentro de 1 mes)
        """.trimIndent()

        val parsed = WhatsAppOrderParser.parse(message, emptyList())

        assertEquals(2, parsed.items.size)
        assertEquals("Lattafa Yara Eau de Parfum 100 ml", parsed.items[0].productName)
        assertEquals("", parsed.items[0].variant)
        assertEquals(2, parsed.items[0].quantity)
        assertEquals(28500.0, parsed.items[0].unitPrice, 0.01)

        assertEquals("Labial Mate Terciopelo", parsed.items[1].productName)
        assertEquals("Rojo Rubí", parsed.items[1].variant)
        assertEquals(1, parsed.items[1].quantity)
        assertEquals(8900.0, parsed.items[1].unitPrice, 0.01)

        assertEquals("Retiro / Ver sin compromiso en Porteña", parsed.deliveryMethod)
        assertEquals(PaymentMethods.EN_DOS_VECES, parsed.paymentMethod)
        assertTrue(PaymentMethods.ALL.contains(parsed.paymentMethod))
    }

    @Test
    fun `preserves all lucirte delivery and payment options including single line paste`() {
        val freyreSingleLine = "Hola Lucirte! Quiero hacer este pedido: " +
            "- 2 x Lattafa Yara Eau de Parfum 100 ml ($28.500 c/u) = $57.000 " +
            "- 1 x Labial Mate Terciopelo (Rojo Rubí) ($8.900 c/u) = $8.900 " +
            "Total estimado: $65.900 " +
            "Entrega: Coordinar entrega en Freyre " +
            "Medio de pago: En 2 veces (dentro de 1 mes)"

        val parsedFreyre = WhatsAppOrderParser.parse(freyreSingleLine, emptyList())
        assertEquals(2, parsedFreyre.items.size)
        assertEquals("Coordinar entrega en Freyre", parsedFreyre.deliveryMethod)
        assertEquals("En 2 veces (dentro de 1 mes)", parsedFreyre.paymentMethod)

        val envioMessage = """
            Hola Lucirte! Quiero hacer este pedido:

            - 1 x Body Mist Vainilla Cálida ($ 22.000 c/u) = $ 22.000

            Total estimado: $ 22.000
            Entrega: Envío a coordinar
            Medio de pago: Efectivo
        """.trimIndent()

        val parsedEnvio = WhatsAppOrderParser.parse(envioMessage, catalog)
        assertEquals("Envío a coordinar", parsedEnvio.deliveryMethod)
        assertEquals(PaymentMethods.EFECTIVO, parsedEnvio.paymentMethod)

        val sale = Sale(
            customerName = "Camila",
            items = parsedFreyre.items,
            paymentMethod = parsedFreyre.paymentMethod!!,
            deliveryMethod = parsedFreyre.deliveryMethod!!
        )
        val roundtrip = Sale.fromMap("s2", sale.toMap())
        assertEquals(PaymentMethods.EN_DOS_VECES, roundtrip.paymentMethod)
        assertEquals("Coordinar entrega en Freyre", roundtrip.deliveryMethod)
    }

    @Test
    fun `does not misclassify compra as transferencia`() {
        val message = """
            - 1 x Body Mist Vainilla Cálida ($ 22.000 c/u) = $ 22.000
            Medio de pago: Pago en la compra
        """.trimIndent()

        val parsed = WhatsAppOrderParser.parse(message, catalog)
        assertEquals(PaymentMethods.OTRO, parsed.paymentMethod)
    }
}
