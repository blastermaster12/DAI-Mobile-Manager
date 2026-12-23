package com.debasish.dai

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.ArrayDeque
import java.util.Locale

/**
 * Optional, user-enabled accessibility bridge.
 * It reads visible UI text only on explicit request and performs limited,
 * explicit navigation actions. It does not capture screenshots or passwords.
 */
class AresAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        active = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No continuous collection or upload of screen contents.
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (active === this) active = null
        super.onDestroy()
    }

    fun readVisibleText(): String {
        val root = rootInActiveWindow ?: return "Abhi active screen ka text read nahi ho pa raha."
        val output = ArrayList<String>()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty() && output.size < 80) {
            val node = queue.removeFirst()
            val value = node.text?.toString()?.trim().orEmpty()
            if (value.isNotBlank() && !output.contains(value)) output.add(value)
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return output.joinToString(". ").take(3500).ifBlank {
            "Is screen par readable text nahi mila."
        }
    }

    fun runAction(action: String, target: String = ""): Boolean {
        return when (action) {
            "back" -> performGlobalAction(GLOBAL_ACTION_BACK)
            "home" -> performGlobalAction(GLOBAL_ACTION_HOME)
            "scroll_down" -> scrollScreen(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
            "scroll_up" -> scrollScreen(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
            "tap" -> tapVisibleText(target)
            else -> false
        }
    }

    private fun scrollScreen(action: Int): Boolean {
        val root = rootInActiveWindow ?: return false
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            if (node.isScrollable && node.performAction(action)) return true
            for (i in 0 until node.childCount) node.getChild(i)?.let { queue.add(it) }
        }
        return false
    }

    private fun tapVisibleText(target: String): Boolean {
        val needle = target.trim().lowercase(Locale.ROOT)
        if (needle.isBlank()) return false
        val root = rootInActiveWindow ?: return false
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val label = node.text?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
            val description = node.contentDescription?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
            if ((label == needle || description == needle) && node.isEnabled) {
                if (node.isClickable && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
                val parent = node.parent
                if (parent != null && parent.isClickable &&
                    parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
            }
            for (i in 0 until node.childCount) node.getChild(i)?.let { queue.add(it) }
        }
        return false
    }

    companion object {
        @Volatile private var active: AresAccessibilityService? = null

        fun isEnabledInSession(): Boolean = active != null

        fun readScreen(): String? = active?.readVisibleText()

        fun act(action: String, target: String = ""): Boolean =
            active?.runAction(action, target) ?: false
    }
}
