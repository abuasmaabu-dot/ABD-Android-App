package com.abdullah.abd

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.abdullah.abd.data.AbdDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.DataOutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@Composable
internal fun DataExportPanel(database: AbdDatabase, theme: AppTheme) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var restorePassword by remember { mutableStateOf("") }
    var candidate by remember { mutableStateOf<org.json.JSONObject?>(null) }
    var confirmRestore by remember { mutableStateOf(false) }
    val restorePicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val pass = restorePassword.toCharArray()
            restorePassword = ""
            candidate = null
            busy = true
            scope.launch {
                try {
                    val decoded = withContext(Dispatchers.IO) {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                            val out = java.io.ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            while (true) {
                                val n = input.read(buffer)
                                if(n<0) break
                                require(out.size()+n <= 32*1024*1024) { "Backup exceeds 32 MB" }
                                out.write(buffer,0,n)
                            }
                            out.toByteArray()
                        } ?: error("Cannot open backup")
                        val stream = java.io.DataInputStream(bytes.inputStream())
                        val magic = ByteArray(4).also { stream.readFully(it) }
                        require(String(magic,Charsets.US_ASCII)=="ABD1") { "Not an ABD backup" }
                        val iterations = stream.readInt()
                        require(iterations in 100000..1000000) { "Invalid backup parameters" }
                        val salt = ByteArray(16).also { stream.readFully(it) }
                        val nonce = ByteArray(12).also { stream.readFully(it) }
                        val spec = PBEKeySpec(pass,salt,iterations,256)
                        val key = try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded } finally { spec.clearPassword() }
                        try {
                            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                            cipher.init(Cipher.DECRYPT_MODE,SecretKeySpec(key,"AES"),GCMParameterSpec(128,nonce))
                            val clear = cipher.doFinal(stream.readBytes())
                            try {
                                org.json.JSONObject(String(clear,Charsets.UTF_8)).also {
                                    require(it.getInt("format")==1 && it.getInt("schema_version")==7) { "Unsupported backup version" }
                                    val tables = it.getJSONArray("tables")
                                    require(tables.length() in 1..30) { "Invalid table count" }
                                    for (i in 0 until tables.length()) tables.getJSONObject(i).getJSONArray("rows")
                                }
                            } finally { clear.fill(0) }
                        } finally { key.fill(0) }
                    }
                    candidate = decoded
                    message = "Password and encrypted file verified. Review the snapshot below."
                } catch(e: kotlinx.coroutines.CancellationException) { throw e }
                catch(e: Exception) { message = "Cannot verify backup: incorrect password, damaged file, or unsupported format." }
                finally { pass.fill('\u0000'); busy=false }
            }
        }
    }

    val picker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            busy = true
            val pass = password.toCharArray()
            password = ""
            confirm = ""
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val snapshot = database.exportDataSnapshot()
                        val settings = org.json.JSONObject()
                        listOf("abd_settings", "abd_work_requests", "abd_skipped_shops", "abd_wifi_allowances", "abd_cash_draft").forEach { name ->
                            val values = org.json.JSONObject()
                            context.getSharedPreferences(name, android.content.Context.MODE_PRIVATE).all.forEach { (key,value) ->
                                when(value) {
                                    is Set<*> -> values.put(key,org.json.JSONArray(value.toList()))
                                    null -> values.put(key,org.json.JSONObject.NULL)
                                    else -> values.put(key,value)
                                }
                            }
                            settings.put(name,values)
                        }
                        snapshot.put("preferences",settings).put("format",1).put("exported_at",java.time.Instant.now().toString())
                        val random = SecureRandom()
                        val salt = ByteArray(16).also { random.nextBytes(it) }
                        val nonce = ByteArray(12).also { random.nextBytes(it) }
                        val iterations = 210000
                        val spec = PBEKeySpec(pass,salt,iterations,256)
                        val key = try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded } finally { spec.clearPassword() }
                        val clear = snapshot.toString().toByteArray(Charsets.UTF_8)
                        try {
                            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                            cipher.init(Cipher.ENCRYPT_MODE,SecretKeySpec(key,"AES"),GCMParameterSpec(128,nonce))
                            val encrypted = cipher.doFinal(clear)
                            context.contentResolver.openOutputStream(uri,"wt")?.use { stream ->
                                DataOutputStream(stream).use { out ->
                                    out.writeBytes("ABD1")
                                    out.writeInt(iterations)
                                    out.write(salt)
                                    out.write(nonce)
                                    out.write(encrypted)
                                }
                            } ?: error("Cannot open export destination")
                        } finally { key.fill(0); clear.fill(0) }
                    }
                    message = "Encrypted data snapshot saved."
                } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (e: Exception) { message = e.message ?: "Export failed" }
                finally { pass.fill('\u0000'); busy = false }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(12.dp),colors=CardDefaults.cardColors(containerColor=theme.panel)) {
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
            Text("ENCRYPTED DATA SNAPSHOT",fontWeight=FontWeight.Bold,color=theme.accent)
            Text("Exports database tables and app preferences. Choose a private folder or your Drive document provider. Keep the original data until a restore has been tested.",fontSize=12.sp)
            OutlinedTextField(password,{password=it},label={Text("Export password (10+ characters)")},singleLine=true,modifier=Modifier.fillMaxWidth(),enabled=!busy,visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password))
            OutlinedTextField(confirm,{confirm=it},label={Text("Confirm password")},singleLine=true,modifier=Modifier.fillMaxWidth(),enabled=!busy,visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password))
            Text("Keep this password separately. There is no password recovery. Original invoice PDFs are not included.",fontSize=11.sp)
            Button(onClick={
                message=""
                picker.launch("ABD-Data-"+java.time.LocalDate.now(java.time.ZoneId.of("Asia/Dubai"))+".abdbackup")
            },enabled=!busy && password.length>=10 && password==confirm,modifier=Modifier.fillMaxWidth()) { Text("Export encrypted snapshot") }
            if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if(message.isNotBlank()) Text(message,fontSize=12.sp,color=theme.accent)
        }
    }
    Spacer(Modifier.height(12.dp))
    Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(12.dp),colors=CardDefaults.cardColors(containerColor=theme.panel)) {
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text("VERIFY / RESTORE DATABASE",fontWeight=FontWeight.Bold,color=theme.accent)
            Text("Restore is available only on a fresh, empty database. This restores database records, not appearance, Work Done requests or other saved preferences. Existing data is never overwritten.",fontSize=12.sp)
            OutlinedTextField(restorePassword,{restorePassword=it},label={Text("Backup password")},singleLine=true,modifier=Modifier.fillMaxWidth(),enabled=!busy,visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password))
            OutlinedButton(onClick={candidate=null;message="";restorePicker.launch(arrayOf("*/*"))},enabled=!busy && restorePassword.isNotBlank(),modifier=Modifier.fillMaxWidth()) { Text("Open and verify backup") }
            candidate?.let { snapshot ->
                val tables=snapshot.getJSONArray("tables")
                val count=(0 until tables.length()).sumOf { tables.getJSONObject(it).getJSONArray("rows").length() }
                Text("Exported: "+snapshot.optString("exported_at"),fontSize=11.sp)
                Text("Database rows: $count • Tables: "+tables.length(),fontSize=12.sp)
                Button(onClick={confirmRestore=true},enabled=!busy,modifier=Modifier.fillMaxWidth()) { Text("Restore to empty database") }
                TextButton(onClick={candidate=null}) { Text("Close preview") }
            }
        }
    }
    if(confirmRestore) AlertDialog(onDismissRequest={confirmRestore=false},title={Text("Restore database?")},text={Text("All database records in this backup will be imported only if this installation contains no records. App preferences will not be restored.")},confirmButton={
        TextButton(onClick={
            val snapshot=candidate
            confirmRestore=false
            if(snapshot!=null) {
                busy=true
                scope.launch {
                    try {
                        val count=withContext(Dispatchers.IO){database.restoreDataSnapshot(snapshot)}
                        message="Restored $count database rows. Return Home to refresh."
                        candidate=null
                    } catch(e:kotlinx.coroutines.CancellationException){throw e}
                    catch(e:Exception){message=e.message ?: "Restore failed; database unchanged."}
                    finally{busy=false}
                }
            }
        }) { Text("Confirm restore") }
    },dismissButton={TextButton(onClick={confirmRestore=false}){Text("Cancel")}})

}
