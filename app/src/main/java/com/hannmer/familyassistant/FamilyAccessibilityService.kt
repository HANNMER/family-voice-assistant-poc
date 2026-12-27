package com.hannmer.familyassistant

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Read-only observation skeleton.
 *
 * The first version deliberately does not click or swipe other apps. We will add
 * narrowly scoped, verified actions only after observing the target phone UI.
 */
class FamilyAccessibilityService : AccessibilityService() {
    private var latestPackage: String? = null

    override fun onServiceConnected() {
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        latestPackage = event?.packageName?.toString()
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun currentWindowSummary(): WindowSummary {
        val root = rootInActiveWindow
        if (root == null) {
            return WindowSummary(latestPackage, nodeCount = 0, textNodeCount = 0)
        }
        val stats = collectStats(root)
        root.recycle()
        return WindowSummary(latestPackage, stats.nodes, stats.textNodes)
    }

    private fun collectStats(root: AccessibilityNodeInfo): Stats {
        var nodes = 1
        var textNodes = if (!root.text.isNullOrBlank() || !root.contentDescription.isNullOrBlank()) 1 else 0
        for (index in 0 until root.childCount) {
            val child = root.getChild(index) ?: continue
            val childStats = collectStats(child)
            child.recycle()
            nodes += childStats.nodes
            textNodes += childStats.textNodes
        }
        return Stats(nodes, textNodes)
    }

    data class WindowSummary(
        val packageName: String?,
        val nodeCount: Int,
        val textNodeCount: Int,
    )

    private data class Stats(val nodes: Int, val textNodes: Int)

    companion object {
        @Volatile
        var instance: FamilyAccessibilityService? = null
            private set
    }
}
