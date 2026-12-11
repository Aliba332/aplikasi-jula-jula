package com.julajula.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.julajula.app.data.local.ArisanGroupEntity
import com.julajula.app.ui.theme.*

@Composable
fun GroupSettingsTab(
    group: ArisanGroupEntity,
    webViewerBaseUrl: String,
    onUpdateRules: (name: String, periodDays: Int, amount: Long) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var groupName by remember(group) { mutableStateOf(group.groupName) }
    var periodDaysText by remember(group) { mutableStateOf(group.periodDays.toString()) }
    var amountText by remember(group) { mutableStateOf(group.amountPerPeriod.toString()) }

    val periodDays = periodDaysText.toIntOrNull()
    val amount = amountText.toLongOrNull()
    val isPeriodValid = periodDays != null && periodDays in 1..30
    val isValid = groupName.isNotBlank() && isPeriodValid && amount != null && amount > 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Kartu Kode & Link Website Anggota (Read-Only)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = EmeraldLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Akses Pantauan Anggota (Website Read-Only)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldDark
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Bagikan kode ini ke anggota agar mereka bisa mengecek urutan & status bayar lewat browser (tidak bisa diedit):",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = group.shareCode,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = EmeraldPrimary
                    )
                    Button(
                        onClick = {
                            val link = if (webViewerBaseUrl.isNotBlank()) {
                                "$webViewerBaseUrl?kode=${group.shareCode}"
                            } else {
                                group.shareCode
                            }
                            clipboard.setText(AnnotatedString(link))
                            Toast.makeText(context, "Link / Kode disalin!", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Salin Link")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Ubah Aturan Grup",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text("Nama Grup Jula-Jula") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = periodDaysText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() } && input.length <= 2) {
                            periodDaysText = input
                        }
                    },
                    label = { Text("Periode Tagihan (1 - 30 Hari)") },
                    isError = periodDaysText.isNotEmpty() && !isPeriodValid,
                    supportingText = { Text("Berapa hari sekali anggota membayar (1–30)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() }) {
                            amountText = input
                        }
                    },
                    label = { Text("Jumlah Tagihan per Periode (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        if (isValid && periodDays != null && amount != null) {
                            onUpdateRules(groupName.trim(), periodDays, amount)
                            Toast.makeText(context, "Aturan grup diperbarui!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = isValid,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Simpan Aturan Grup", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
