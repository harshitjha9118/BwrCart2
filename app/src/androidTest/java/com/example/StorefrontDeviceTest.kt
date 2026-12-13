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

    private fun find(label: String, scroll: Boolean = false): AccessibilityNodeInfo {
        val end = SystemClock.elapsedRealtime() + 45_000
        var visible = listOf<String>()
        while (SystemClock.elapsedRealtime() < end) {
            val elements = ui.rootInActiveWindow?.let { nodes(it).filter { n -> n.isVisibleToUser }.toList() }.orEmpty()
            visible = elements.flatMap { listOfNotNull(it.text?.toString(), it.contentDescription?.toString()) }
            val element = elements.firstOrNull { it.text?.toString() == label || it.contentDescription?.toString() == label }
            if (element != null) {
                val rect = Rect()
                element.getBoundsInScreen(rect)
                if (!rect.isEmpty && (!scroll || rect.bottom < 1570)) return element
            }
            if (scroll && visible.any { it == "Explore" || it == "Search filters" }) {
                shell("input swipe 540 1430 540 1010 650")
            }
            SystemClock.sleep(600)
        }
        error("Missing $label. Visible labels $visible")
    }

    private fun tap(label: String, scroll: Boolean = false) {
        val node = find(label, scroll)
        val action = generateSequence(node) { it.parent }.firstOrNull { it.isClickable }
        check(action != null && action.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            "Could not activate $label"
        }
        SystemClock.sleep(1100)
    }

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
            find("Search filters")
            tap("Search filters")
            find("Find food & groceries")
            capture("Search")
            back()
            find("Explore the menu", scroll = true)
            capture("Home")
            find("ADD", scroll = true)
            capture("Menu")
            tap("ADD", scroll = true)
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
