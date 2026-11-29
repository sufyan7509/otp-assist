package com.sufyan.otpassist

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

class OtpAccessibilityService : AccessibilityService() {

    companion object {
        // Set by MainActivity right before the user switches to the banking app.
        // Cleared immediately after a successful fill so it only ever fires once per OTP.
        @Volatile
        var pendingOtp: String? = null
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val otp = pendingOtp ?: return

        val root = rootInActiveWindow ?: return
        val target = findEditableFocusedNode(root) ?: return

        val success = fillNode(target, otp)
        target.recycle()

        if (success) {
            pendingOtp = null
            Toast.makeText(applicationContext, "OTP filled", Toast.LENGTH_SHORT).show()
        }
    }

    private fun findEditableFocusedNode(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        // Preferred: the node that actually has input focus.
        root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.let { focused ->
            if (focused.isEditable) return focused
            focused.recycle()
        }
        // Fallback: walk the tree for the first editable, focused field.
        return searchEditable(root)
    }

    private fun searchEditable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isEditable && node.isFocused) {
            return AccessibilityNodeInfo.obtain(node)
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val result = searchEditable(child)
            child.recycle()
            if (result != null) return result
        }
        return null
    }

    private fun fillNode(node: AccessibilityNodeInfo, text: String): Boolean {
        val arguments = Bundle()
        arguments.putCharSequence(
            AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
            text
        )
        return node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
    }

    override fun onInterrupt() {
        // No-op
    }
}
