package com.julajula.app.ui.screens

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.julajula.app.ui.theme.*
import com.julajula.app.util.Formatters
import com.julajula.app.util.ThermalPrinterHelper
import com.julajula.app.util.ThermalReceiptData
import kotlinx.coroutines.launch

@Composable
fun ThermalPrintDialog(
    receipt: ThermalReceiptData,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasPermission by remember { mutableStateOf(ThermalPrinterHelper.hasBluetoothPermission(context)) }
    var pairedDevices by remember {
        mutableStateOf(
            if (hasPermission) ThermalPrinterHelper.getPairedDevices(context) else emptyList()
        )
    }
    var selectedDevice by remember { mutableStateOf<BluetoothDevice?>(pairedDevices.firstOrNull()) }
    var isPrinting by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasPermission = results.values.all { it }
        if (hasPermission) {
            pairedDevices = ThermalPrinterHelper.getPairedDevices(context)
            selectedDevice = pairedDevices.firstOrNull()
        } else {
            Toast.makeText(context, "Izin Bluetooth diperlukan untuk mencetak.", Toast.LENGTH_SHORT).show()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cetak Struk 50mm",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = TextPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, "Tutup")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Preview Kertas Thermal 50mm
                Surface(
                    color = Color(0xFFFFFEFA),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, DividerColor),
                    modifier = Modifier.width(240.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = receipt.groupName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Penyelenggara: ${receipt.organizerName}",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center,
                            color = TextSecondary
                        )
                        Text("------------------------", fontFamily = FontFamily.Monospace, color = TextSecondary)

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "PEMBAYARAN KE-${receipt.paymentNumber}",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Text("------------------------", fontFamily = FontFamily.Monospace, color = TextSecondary)

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Tgl    : ${Formatters.formatShortDate(receipt.dateMillis)}",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "Anggota: ${receipt.memberName}",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Jumlah : ${Formatters.formatRupiah(receipt.amount)}",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Text("------------------------", fontFamily = FontFamily.Monospace, color = TextSecondary)
                        Text(
                            text = "TERIMA KASIH",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Pemilihan Printer Bluetooth
                if (!hasPermission) {
                    OutlinedButton(
                        onClick = {
                            val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                arrayOf(
                                    Manifest.permission.BLUETOOTH_CONNECT,
                                    Manifest.permission.BLUETOOTH_SCAN
                                )
                            } else {
                                arrayOf(
                                    Manifest.permission.BLUETOOTH,
                                    Manifest.permission.BLUETOOTH_ADMIN
                                )
                            }
                            permissionLauncher.launch(perms)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Bluetooth, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Izinkan & Cari Printer Bluetooth")
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pilih Printer Terpasang:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary
                        )
                        TextButton(onClick = {
                            pairedDevices = ThermalPrinterHelper.getPairedDevices(context)
                            if (selectedDevice == null) {
                                selectedDevice = pairedDevices.firstOrNull()
                            }
                        }) {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Muat Ulang", fontSize = 12.sp)
                        }
                    }

                    if (pairedDevices.isEmpty()) {
                        Surface(
                            color = SoftGoldLight,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Belum ada printer Bluetooth yang terhubung. Nyalakan Bluetooth & pasangkan (pair) printer di Pengaturan Bluetooth HP.",
                                fontSize = 12.sp,
                                color = TextPrimary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 140.dp)) {
                            items(pairedDevices) { device ->
                                val isSelected = selectedDevice?.address == device.address
                                @Suppress("MissingPermission")
                                val deviceName = device.name ?: "Perangkat Bluetooth"
                                Surface(
                                    color = if (isSelected) EmeraldLight else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedDevice = device }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = { selectedDevice = device }
                                        )
                                        Column {
                                            Text(deviceName, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                            Text(device.address, fontSize = 11.sp, color = TextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        val device = selectedDevice
                        if (device == null) {
                            Toast.makeText(context, "Pilih printer Bluetooth terlebih dahulu!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        isPrinting = true
                        scope.launch {
                            val result = ThermalPrinterHelper.printReceipt50mm(context, device, receipt)
                            isPrinting = false
                            result.onSuccess {
                                Toast.makeText(context, "Struk berhasil dicetak!", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Gagal mencetak", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    enabled = !isPrinting && hasPermission && selectedDevice != null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    if (isPrinting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Mencetak...")
                    } else {
                        Icon(Icons.Rounded.Print, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Print Thermal Bluetooth", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                TextButton(onClick = onDismiss) {
                    Text("Tutup Tanpa Print")
                }
            }
        }
    }
}
