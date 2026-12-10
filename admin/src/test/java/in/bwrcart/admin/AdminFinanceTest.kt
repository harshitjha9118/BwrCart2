package `in`.bwrcart.admin

import `in`.bwrcart.core.model.OrderDto
import org.junit.Assert.assertEquals
import org.junit.Test

class AdminFinanceTest {

    @Test
    fun grossDeliveryMargin_equalsDeliveryFeesMinusRiderEarnings() {
        val orders = listOf(
            OrderDto(id = "1", status = "delivered", totalInr = 300, deliveryChargeInr = 35, riderEarningInr = 25),
            OrderDto(id = "2", status = "delivered", totalInr = 500, deliveryChargeInr = 30, riderEarningInr = 25),
            OrderDto(id = "3", status = "pending", totalInr = 200, deliveryChargeInr = 25, riderEarningInr = 20)
        )
        val delivered = orders.filter { it.status == "delivered" }
        val feeRevenue = delivered.sumOf { it.deliveryChargeInr }
        val riderEarnings = delivered.sumOf { it.riderEarningInr }
        val grossDeliveryMargin = feeRevenue - riderEarnings

        assertEquals(65, feeRevenue)
        assertEquals(50, riderEarnings)
        assertEquals(15, grossDeliveryMargin)
    }
}
