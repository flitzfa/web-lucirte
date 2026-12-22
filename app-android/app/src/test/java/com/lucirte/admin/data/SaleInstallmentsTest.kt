package com.lucirte.admin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SaleInstallmentsTest {

    private val msPerDay = 86_400_000L
    private val baseTime = 1_700_000_000_000L

    private fun twoPartSale(
        paidAmount: Double = 0.0,
        status: SaleStatus = SaleStatus.PENDING,
        paymentMethod: String = PaymentMethods.EN_DOS_VECES
    ) = Sale(
        items = listOf(SaleItem(productName = "Lattafa Yara", quantity = 1, unitPrice = 28_000.0)),
        paidAmount = paidAmount,
        status = status,
        paymentMethod = paymentMethod,
        createdAt = baseTime
    )

    @Test
    fun pendingTwoPartSaleWithinMonthShowsDaysRemaining() {
        val sale = twoPartSale(paidAmount = 14_000.0)
        val status = sale.installmentPlanStatus(nowMillis = baseTime + 12 * msPerDay)

        assertNotNull(status)
        assertFalse(status!!.isOverdue)
        assertEquals(18, status.daysRemaining)
        assertEquals(0, status.overdueWeeks)
        assertEquals("1ra cuota paga · quedan 18 días", status.badgeText)
    }

    @Test
    fun pendingTwoPartSaleOnDay30ShowsDueToday() {
        val sale = twoPartSale(paidAmount = 0.0)
        val status = sale.installmentPlanStatus(nowMillis = baseTime + 30 * msPerDay)

        assertNotNull(status)
        assertFalse(status!!.isOverdue)
        assertEquals(0, status.daysRemaining)
        assertEquals("En 2 veces · vence hoy", status.badgeText)
    }

    @Test
    fun pendingTwoPartSaleOnDay31ShowsOneWeekOverdue() {
        val sale = twoPartSale(paidAmount = 14_000.0)
        val status = sale.installmentPlanStatus(nowMillis = baseTime + 31 * msPerDay)

        assertNotNull(status)
        assertTrue(status!!.isOverdue)
        assertEquals(1, status.overdueWeeks)
        assertEquals("Pasó 1 mes · 1 semana de recargo", status.badgeText)
    }

    @Test
    fun pendingTwoPartSaleOnDay38ShowsTwoWeeksOverdue() {
        val sale = twoPartSale(paidAmount = 14_000.0)
        val status = sale.installmentPlanStatus(nowMillis = baseTime + 38 * msPerDay)

        assertNotNull(status)
        assertTrue(status!!.isOverdue)
        assertEquals(2, status.overdueWeeks)
        assertEquals("Pasó 1 mes · 2 semanas de recargo", status.badgeText)
    }

    @Test
    fun paidOrOtherPaymentMethodReturnsNull() {
        assertNull(twoPartSale(status = SaleStatus.PAID).installmentPlanStatus(baseTime + 40 * msPerDay))
        assertNull(twoPartSale(status = SaleStatus.DELIVERED).installmentPlanStatus(baseTime + 40 * msPerDay))
        assertNull(twoPartSale(paymentMethod = PaymentMethods.EFECTIVO).installmentPlanStatus(baseTime + 40 * msPerDay))
    }
}
