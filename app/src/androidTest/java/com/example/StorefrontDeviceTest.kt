package com.example

import android.graphics.Rect
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.runner.RunWith

/** Run on an empty CI emulator, with all three APKs installed. Never submits an order. */
@RunWith(AndroidJUnit4::class)
class StorefrontDeviceTest {
    private val ui = InstrumentationRegistry.getInstrumentation().uiAutomation

    private fun shell(cmd: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(ui.executeShellCommand(cmd)).bufferedReader().use { it.readText() }

    private fun capture(name: String) {
        shell("screencap -p /data/local/tmp/bwrcart/$name.png")
    }

    private fun nodes(node: AccessibilityNodeInfo): Sequence<AccessibilityNodeInfo> = sequence {
        yield(node)
        for (index in 0 until node.childCount) node.getChild(index)?.let { yieldAll(nodes(it)) }
    }

    private fun find(label: String, matches: (String) -> Boolean = { it == label }): Rect {
        val end = SystemClock.elapsedRealtime() + 45_000
        var visible = listOf<String>()
        while (SystemClock.elapsedRealtime() < end) {
            val root = ui.rootInActiveWindow
            if (root != null) {
                val elements = nodes(root).filter { it.isVisibleToUser }.toList()
                visible = elements.flatMap { listOfNotNull(it.text?.toString(), it.contentDescription?.toString()) }
                val window = Rect().also { root.getBoundsInScreen(it) }
                for (element in elements) {
                    if (!matches(element.text?.toString().orEmpty()) &&
                        !matches(element.contentDescription?.toString().orEmpty())) continue
                    val bounds = Rect().also { element.getBoundsInScreen(it) }
                    if (!bounds.isEmpty && window.contains(bounds.centerX(), bounds.centerY())) return bounds
                }
            }
            SystemClock.sleep(500)
        }
        error("Missing $label. Visible labels $visible")
    }

    private fun tap(bounds: Rect) {
        shell("input tap ${bounds.centerX()} ${bounds.centerY()}")
        SystemClock.sleep(1200)
    }

    private fun tap(label: String) = tap(find(label))

    private fun back() {
        shell("input keyevent BACK")
        SystemClock.sleep(1000)
    }

    private fun launch(activity: String, label: String, name: String) {
        shell("am start -W -n $activity")
        find(label)
        SystemClock.sleep(700)
        capture(name)
    }

    @Test fun appLaunchSearchCartAndCheckout() {
        try {
            launch("in.bwrcart.app.partner/in.bwrcart.partner.PartnerMainActivity", "Partner Sign In", "Rider")
            launch("in.bwrcart.app.admin/in.bwrcart.admin.AdminMainActivity", "Admin Sign In", "Admin")
            launch("in.bwrcart.app.customer/com.example.MainActivity", "Where should we deliver?", "Customer")
            back()
            find("Explore the menu")
            capture("Home")
            tap("Search filters")
            find("Find food & groceries")
            tap("Lowest price")
            // A priced row has at least one available product. Do not hardcode
            // a production shop name, menu item, price, or scroll distance.
            val row = find("priced search result") { it.startsWith("₹") }
            capture("Search")
            tap(row)
            find("Search menu")
            find("ADD")
            capture("Menu")
            tap("ADD")
            tap("View Cart")
            find("Your Cart")
            capture("Cart")
            tap("Proceed to Checkout")
            find("Checkout")
            find("Sign in required")
            capture("Checkout")
            tap("Sign In")
            find("Welcome back")
            back()
            find("Checkout")
        } catch (failure: Throwable) {
            capture("failure")
            throw failure
        }
    }
}
