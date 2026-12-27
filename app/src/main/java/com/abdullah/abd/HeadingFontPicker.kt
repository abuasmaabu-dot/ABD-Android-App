package com.abdullah.abd

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Font files imported by the user stay off GitHub and out of Android backups.
internal class HeadingFontStore(private val context: Context) {
    private val file = File(context.noBackupFilesDir, "heading.font")
    var custom by mutableStateOf<FontFamily?>(null)
        private set

    private fun read(source: File): FontFamily {
        val face = Typeface.Builder(source).build() ?: error("Invalid font")
        return FontFamily(face)
    }

    suspend fun load() {
        custom = withContext(Dispatchers.IO) { runCatching { read(file) }.getOrNull() }
    }

    suspend fun install(uri: Uri) {
        custom = withContext(Dispatchers.IO) {
            val temp = File.createTempFile("heading", ".tmp", context.noBackupFilesDir)
            try {
                val stream = context.contentResolver.openInputStream(uri) ?: error("Cannot open font")
                stream.use { input ->
                    temp.outputStream().use { out ->
                        val buf = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val count = input.read(buf)
                            if (count < 0) break
                            total += count
                            require(total <= 8 * 1024 * 1024) { "Font exceeds 8 MB" }
                            out.write(buf, 0, count)
                        }
                    }
                }
                val family = read(temp)
                check(temp.renameTo(file))
                family
            } finally {
                temp.delete()
            }
        }
    }

    fun reset(): Boolean {
        if (file.exists() && !file.delete()) return false
        custom = null
        return true
    }
}

internal val LocalHeadingStore = staticCompositionLocalOf<HeadingFontStore> { error("Missing heading store") }

@Composable
internal fun HeadingFontPicker() {
    val store = LocalHeadingStore.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                store.install(uri)
                message = "Heading font applied on this device."
            } catch (e: java.util.concurrent.CancellationException) {
                throw e
            } catch (e: Exception) {
                message = "Choose a valid TTF or OTF file up to 8 MB."
            } finally { busy = false }
        }
    }
    OneHeading("Heading font", fontSize = 18.sp)
    Text("Import a licensed font for headings only. Amounts and shop names keep their current font.", fontSize = 13.sp)
    OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
        Text(if (busy) "Loading font…" else "Choose TTF or OTF")
    }
    if (store.custom != null) TextButton(enabled = !busy, onClick = {
        message = if (store.reset()) "Default heading font restored." else "Could not restore the default."
    }) { Text("Restore default heading font") }
    if (message.isNotEmpty()) Text(message, fontSize = 12.sp)
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
}
