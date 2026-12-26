package com.abdullah.abd

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.abdullah.abd.data.AbdDatabase
import java.util.Locale

@Composable
internal fun CollectionCorrectionPanel(database: AbdDatabase, theme: AppTheme) {
    var refresh by remember { mutableIntStateOf(0) }
    val rows = remember(refresh) { database.correctablePayments() }
    var selected by remember { mutableStateOf<AbdDatabase.CorrectablePayment?>(null) }
    var reason by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    fun amount(value:Double) = String.format(Locale.US,"AED %,.2f",value)
    Text("Correct an incorrect collection",fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=10.dp))
    Text("Only today's entries in an open week, before cash submission, without same-day shop commission. Corrections preserve the original entry and add an audited reversal.",fontSize=12.sp)
    if(rows.isEmpty()) Text("No eligible entries.",modifier=Modifier.padding(vertical=12.dp),fontSize=13.sp)
    rows.forEach { row ->
        Card(Modifier.fillMaxWidth().padding(vertical=4.dp),shape=RoundedCornerShape(12.dp),colors=CardDefaults.cardColors(containerColor=theme.panel)) {
            Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(row.shop,fontWeight=FontWeight.Bold)
                Text("POS "+row.pos+" • "+row.time,fontSize=11.sp)
                Text(amount(row.amount),fontWeight=FontWeight.Bold,color=theme.accent)
                if(row.note.isNotBlank()) Text(row.note,fontSize=11.sp)
                OutlinedButton(onClick={selected=row;reason="";message=""},modifier=Modifier.fillMaxWidth()) { Text("Review correction") }
            }
        }
    }
    if(message.isNotBlank()) Text(message,fontSize=12.sp,color=theme.accent)
    selected?.let { row ->
        AlertDialog(onDismissRequest={selected=null},title={Text("Reverse this entry?")},text={
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text("POS "+row.pos+" • "+row.shop)
                Text("Original: "+amount(row.amount))
                Text("Reversal: "+amount(-row.amount),fontWeight=FontWeight.Bold)
                Text("Only confirm if the original entry was incorrect. This changes today's collection and net amount.")
                OutlinedTextField(reason,{reason=it.take(200)},label={Text("Reason for correction")},modifier=Modifier.fillMaxWidth())
            }
        },confirmButton={
            TextButton(enabled=reason.trim().length>=3,onClick={
                try {
                    database.reverseCollection(row.id,reason)
                    message="Correction saved. Original and reversal retained."
                    refresh++
                    selected=null
                } catch(e:Exception) {
                    message=e.message ?: "Correction failed"
                    selected=null
                }
            }) { Text("Confirm reversal") }
        },dismissButton={TextButton(onClick={selected=null}){Text("Cancel")}})
    }
}
