package com.example

import com.example.data.model.Order
import com.example.data.model.OrderStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    private fun sampleOrder(status: OrderStatus, createdAtMs: Long) = Order(
        id = "ord_test_1",
        storeId = "shop_1",
        storeName = "Test Kitchen",
        items = emptyList(),
        subtotalInr = 200,
        deliveryChargeInr = 25,
        totalInr = 225,
        addressSummary = "Main Road, Barua Sagar",
        deliveryLat = 25.3772,
        deliveryLng = 78.7311,
        storeLat = 25.3780,
        storeLng = 78.7320,
        customerName = "Customer",
        customerPhone = "9118572113",
        paymentMethod = "Cash on Delivery",
        status = status,
        createdAtMillis = createdAtMs,
        createdAtLabel = "Just now",
        riderName = null,
        riderPhone = null
    )

    @Test
    fun cancelWindow_allowsWithin60SecondsForPendingOrder() {
        val created = 1_000_000L
        val order = sampleOrder(OrderStatus.PENDING, created)
        assertTrue(order.canCancel(created + 45_000L))
        assertEquals(15, order.remainingCancelSeconds(created + 45_000L))
    }

    @Test
    fun cancelWindow_blocksAfter60SecondsOrOncePickedUp() {
        val created = 1_000_000L
        val pending = sampleOrder(OrderStatus.PENDING, created)
        assertFalse(pending.canCancel(created + 61_000L))

        val pickedUp = sampleOrder(OrderStatus.PICKED_UP, created)
        assertFalse(pickedUp.canCancel(created + 10_000L))
    }

    @Test
    fun backendOrderStatuses_mapAccurately() {
        assertEquals(OrderStatus.ARRIVED_SHOP, OrderStatus.fromBackend("arrived_shop"))
        assertEquals(OrderStatus.PICKED_UP, OrderStatus.fromBackend("picked_up"))
        assertEquals(OrderStatus.DELIVERED, OrderStatus.fromBackend("delivered"))
    }
}
