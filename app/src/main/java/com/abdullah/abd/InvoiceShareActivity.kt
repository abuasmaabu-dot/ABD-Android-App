package com.abdullah.abd

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Button
import android.widget.ScrollView

class InvoiceShareActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uris = linkedSetOf<Uri>()
        @Suppress("DEPRECATION")
        if (intent.action == Intent.ACTION_SEND) {
            intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)?.let { uris.add(it) }
        } else if (intent.action == Intent.ACTION_SEND_MULTIPLE) {
            intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)?.let { uris.addAll(it) }
        }
        intent.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) clip.getItemAt(i).uri?.let { uris.add(it) }
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32,48,32,32)
        }
        val status = TextView(this).apply {
            textSize = 18f
            text = "ABD COLLECTS\nPDF sharing test\nChecking received files..."
        }
        layout.addView(status)
        layout.addView(Button(this).apply {
            text = "Close test"
            setOnClickListener { finish() }
        })
        setContentView(ScrollView(this).apply { addView(layout) })
        Thread {
            val results = uris.mapIndexed { index, uri ->
                val valid = runCatching {
                    require(uri.scheme == "content")
                    contentResolver.openInputStream(uri)?.use { input ->
                        val header = ByteArray(5)
                        java.io.DataInputStream(input).readFully(header)
                        String(header, Charsets.US_ASCII) == "%PDF-"
                    } ?: false
                }.getOrDefault(false)
                "File ${index+1}: " + if (valid) "PDF readable" else "Cannot verify PDF"
            }
            runOnUiThread {
                status.text = "ABD COLLECTS\nPDF sharing test\nReceived: ${uris.size}\n\n" +
                    results.joinToString("\n") + "\n\nTest only. No files saved or financial records changed."
            }
        }.start()
    }
}
