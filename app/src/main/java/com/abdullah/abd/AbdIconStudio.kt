package com.abdullah.abd

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext

internal object AbdIconStudio {
    val names = listOf("Ivory Ticket", "Emerald Growth", "Graphite Dial", "Amethyst Growth", "Burgundy Growth", "Pearl Connect", "ABD ONE", "POS Verified", "Calendar Check", "Retail Store", "Target Focus", "Green Motion", "Teal Growth", "Coral classic")
    val icons = listOf(R.drawable.abd_icon_01,R.drawable.abd_icon_02,R.drawable.abd_icon_03,R.drawable.abd_icon_04,R.drawable.abd_icon_05,R.drawable.abd_icon_06,R.drawable.ribbon_mark,R.drawable.abd_icon_08,R.drawable.abd_icon_09,R.drawable.abd_icon_10,R.drawable.abd_icon_11,R.drawable.abd_icon_12,R.drawable.abd_icon_07,R.drawable.abd_one_logo)
    const val defaultIndex = 6
    private fun prefs(context: Context) = context.getSharedPreferences("abd_settings", Context.MODE_PRIVATE)
    fun selected(context: Context): Int = prefs(context).getInt("launcher_icon_index", defaultIndex).coerceIn(icons.indices)
    fun logoResource(context: Context): Int = icons[selected(context)]
    fun select(context: Context, index: Int) {
        require(index in icons.indices)
        val pm = context.packageManager
        val components = icons.indices.map { ComponentName(context.packageName, MainActivity::class.java.name.substringBeforeLast('.') + ".LauncherIcon" + (it + 1)) }
        val enable = PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        val disable = PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        val flags = PackageManager.DONT_KILL_APP
        if (Build.VERSION.SDK_INT >= 33) {
            pm.setComponentEnabledSettings(components.mapIndexed { i, component -> PackageManager.ComponentEnabledSetting(component, if (i == index) enable else disable, flags) })
        } else {
            pm.setComponentEnabledSetting(components[index], enable, flags)
            components.forEachIndexed { i, component -> if (i != index) pm.setComponentEnabledSetting(component, disable, flags) }
        }
        prefs(context).edit().putInt("launcher_icon_index", index).apply()
    }
}

@Composable
internal fun AppIconStudio(theme: AppTheme) {
    val context = LocalContext.current
    var selected by remember { mutableIntStateOf(AbdIconStudio.selected(context)) }
    var pending by remember { mutableStateOf<Int?>(null) }
    var message by remember { mutableStateOf("") }
    Spacer(Modifier.height(20.dp))
    OneHeading("APP ICON STUDIO")
    Text("14 launcher icons. Independent of colour theme.", fontSize = 12.sp)
    AbdIconStudio.names.indices.chunked(3).forEach { group ->
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            group.forEach { index ->
                Card(onClick = { if (selected != index) pending = index }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = if (selected == index) theme.accent.copy(alpha = 0.18f) else theme.panel)) {
                    Column(Modifier.fillMaxWidth().padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        BrandImage(AbdIconStudio.icons[index], Modifier.size(58.dp))
                        Text(AbdIconStudio.names[index], fontSize = 10.sp, fontWeight = FontWeight.Medium)
                        Text(if (selected == index) "Selected" else if (index == AbdIconStudio.defaultIndex) "Default" else "Select", color = theme.accent, fontSize = 10.sp)
                    }
                }
            }
        }
    }
    OutlinedButton(onClick = { pending = AbdIconStudio.defaultIndex }, modifier = Modifier.fillMaxWidth()) { Text("Restore ABD ONE") }
    if (message.isNotBlank()) Text(message, fontSize = 12.sp)
    pending?.let { index ->
        AlertDialog(onDismissRequest = { pending = null }, title = { OneHeading("Change app icon?") }, text = { Text("Use ${AbdIconStudio.names[index]}? Your records will not change. The launcher may take a moment to refresh or the app may close.") }, confirmButton = {
            TextButton(onClick = {
                try { AbdIconStudio.select(context, index); selected = index; message = "Icon selected. Check your launcher." }
                catch (e: Exception) { message = e.message ?: "Icon change failed" }
                pending = null
            }) { Text("Apply") }
        }, dismissButton = { TextButton(onClick = { pending = null }) { Text("Cancel") } })
    }
}
