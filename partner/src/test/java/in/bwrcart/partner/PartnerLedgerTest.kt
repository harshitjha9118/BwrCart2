package `in`.bwrcart.partner

import `in`.bwrcart.core.model.CodDepositDto
import `in`.bwrcart.core.model.OrderDto
import `in`.bwrcart.core.model.RiderSettlementDto
import org.junit.Assert.assertEquals
import org.junit.Test

class PartnerLedgerTest {

    @Test
    fun riderEarningsAndCodCash_stayStrictlySeparate() {
        val deliveredOrders = listOf(
            OrderDto(id = "o1", status = "delivered", totalInr = 450, riderEarningInr = 25),
            OrderDto(id = "o2", status = "delivered", totalInr = 320, riderEarningInr = 30),
            OrderDto(id = "o3", status = "cancelled", totalInr = 200, riderEarningInr = 25)
        )
        val completed = deliveredOrders.filter { it.status == "delivered" }
        val totalEarned = completed.sumOf { it.riderEarningInr }
        val totalCodCollected = completed.sumOf { it.totalInr }

        val payouts = listOf(RiderSettlementDto(id = "p1", riderId = "r1", amountInr = 25))
        val deposits = listOf(CodDepositDto(id = "d1", riderId = "r1", amountInr = 500))

        val pendingPayout = (totalEarned - payouts.sumOf { it.amountInr }).coerceAtLeast(0)
        val pendingCodCash = (totalCodCollected - deposits.sumOf { it.amountInr }).coerceAtLeast(0)

        assertEquals(55, totalEarned)
        assertEquals(30, pendingPayout)
        assertEquals(770, totalCodCollected)
        assertEquals(270, pendingCodCash)
    }
}
