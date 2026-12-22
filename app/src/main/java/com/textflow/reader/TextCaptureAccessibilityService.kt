package com.textflow.reader

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TextCaptureAccessibilityService : AccessibilityService() {
    private var capturing = false
    private var finished = false
    private val seen = LinkedHashSet<String>()
    private val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
    private lateinit var output: File
    private lateinit var windowManager: WindowManager
    private var controlPanel: LinearLayout? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        output = File(filesDir, "TextFlow-$stamp.txt")
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        append("=== TextFlow capture started: $stamp ===\n")
        showControls()
        resumeCapture()
    }

    private fun showControls() {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(8, 8, 8, 8)
            setBackgroundColor(0xEE202A44.toInt())
        }
        fun control(label: String, action: () -> Unit) {
            panel.addView(Button(this).apply { text = label; textSize = 11f; setOnClickListener { action() } })
        }
        control("PLAY") { resumeCapture() }
        control("PAUSE") { pauseCapture() }
        control("RESUME") { resumeCapture() }
        control("FINISH") { finishCapture() }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; y = 90 }
        try { windowManager.addView(panel, params); controlPanel = panel } catch (_: Exception) { }
    }

    private fun resumeCapture() {
        if (finished) return
        capturing = true
        Toast.makeText(this, "TextFlow: capturing", Toast.LENGTH_SHORT).show()
    }

    private fun pauseCapture() {
        capturing = false
        Toast.makeText(this, "TextFlow: paused", Toast.LENGTH_SHORT).show()
    }

    private fun finishCapture() {
        if (finished) return
        capturing = false
        finished = true
        append("\n=== TextFlow capture finished: ${Date()} ===\n")
        try { controlPanel?.let { windowManager.removeView(it) } } catch (_: Exception) { }
        controlPanel = null
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, android.net.Uri.fromFile(output))
            putExtra(Intent.EXTRA_SUBJECT, "TextFlow capture")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try { startActivity(Intent.createChooser(share, "Export TextFlow capture").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (_: Exception) { Toast.makeText(this, "Saved locally: ${output.name}", Toast.LENGTH_LONG).show() }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!capturing || finished || event == null) return
        val root = rootInActiveWindow ?: return
        val collected = ArrayList<String>()
        collect(root, collected)
        val block = collected.joinToString("\n").trim()
        if (block.isNotBlank() && seen.add(block)) {
            append("\n--- ${Date()} ---\n$block\n")
        }
    }

    private fun collect(node: AccessibilityNodeInfo?, out: MutableList<String>) {
        if (node == null) return
        val text = node.text?.toString()?.trim().orEmpty()
        val desc = node.contentDescription?.toString()?.trim().orEmpty()
        if (text.isNotBlank()) out.add(text) else if (desc.isNotBlank()) out.add(desc)
        for (i in 0 until node.childCount) collect(node.getChild(i), out)
    }

    private fun append(value: String) {
        try { output.appendText(value) } catch (_: Exception) { }
    }

    override fun onInterrupt() { pauseCapture() }
    override fun onDestroy() {
        try { controlPanel?.let { windowManager.removeView(it) } } catch (_: Exception) { }
        super.onDestroy()
    }
}
