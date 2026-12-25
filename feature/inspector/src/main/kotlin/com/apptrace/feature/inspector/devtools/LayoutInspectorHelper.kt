package com.apptrace.feature.inspector.devtools

import android.view.View
import android.view.ViewGroup

data class LayoutNodeSnapshot(
    val depth: Int,
    val className: String,
    val widthPx: Int,
    val heightPx: Int,
    val paddingSummary: String,
    val visible: Boolean,
)

/**
 * Lightweight on-device view hierarchy snapshotter (no adb / Android Studio required).
 */
object LayoutInspectorHelper {
    fun captureTree(root: View?, maxNodes: Int = 80): List<LayoutNodeSnapshot> {
        if (root == null) return emptyList()
        val out = mutableListOf<LayoutNodeSnapshot>()
        traverse(view = root, depth = 0, out = out, maxNodes = maxNodes)
        return out
    }

    fun formatTree(nodes: List<LayoutNodeSnapshot>): String = buildString {
        nodes.forEach { node ->
            val indent = "  ".repeat(node.depth.coerceAtMost(8))
            val vis = if (node.visible) "" else " [HIDDEN]"
            appendLine("$indent${node.className} (${node.widthPx}x${node.heightPx}px, pad ${node.paddingSummary})$vis")
        }
    }.trimEnd()

    private fun traverse(
        view: View,
        depth: Int,
        out: MutableList<LayoutNodeSnapshot>,
        maxNodes: Int,
    ) {
        if (out.size >= maxNodes) return
        out.add(
            LayoutNodeSnapshot(
                depth = depth,
                className = view.javaClass.simpleName.ifBlank { "View" },
                widthPx = view.width,
                heightPx = view.height,
                paddingSummary = "${view.paddingLeft},${view.paddingTop},${view.paddingRight},${view.paddingBottom}",
                visible = view.visibility == View.VISIBLE,
            ),
        )
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                if (out.size >= maxNodes) return
                traverse(view = view.getChildAt(i), depth = depth + 1, out = out, maxNodes = maxNodes)
            }
        }
    }
}
