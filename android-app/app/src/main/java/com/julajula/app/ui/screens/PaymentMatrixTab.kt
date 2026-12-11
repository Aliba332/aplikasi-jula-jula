package com.julajula.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.julajula.app.data.local.ArisanGroupEntity
import com.julajula.app.data.local.MemberEntity
import com.julajula.app.data.local.OrganizerEntity
import com.julajula.app.data.local.PaymentEntity
import com.julajula.app.ui.theme.*
import com.julajula.app.util.Formatters
import com.julajula.app.util.ThermalReceiptData

@Composable
fun PaymentMatrixTab(
    group: ArisanGroupEntity,
    organizer: OrganizerEntity?,
    members: List<MemberEntity>,
    payments: List<PaymentEntity>,
    onConfirmPayment: (member: MemberEntity, periodNumber: Int) -> Unit,
    onCancelPayment: (member: MemberEntity, periodNumber: Int) -> Unit
) {
    if (members.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Belum ada anggota terdaftar.\nTambahkan anggota dulu di tab Anggota.",
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val totalPeriods = members.size
    val horizontalScrollState = rememberScrollState()

    val paidMap = remember(payments) {
        payments.filter { it.isPaid }
            .associateBy { "${it.memberId}_${it.periodNumber}" }
    }

    var pendingConfirm by remember { mutableStateOf<Pair<MemberEntity, Int>?>(null) }
    var alreadyPaidTarget by remember { mutableStateOf<Pair<MemberEntity, Int>?>(null) }
    var receiptToPrint by remember { mutableStateOf<ThermalReceiptData?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        Surface(
            color = EmeraldLight,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Geser kotak centang ke samping untuk melihat Periode 1 s.d. $totalPeriods. Ketuk kotak kosong untuk mencatat pembayaran & cetak struk.",
                fontSize = 12.sp,
                color = EmeraldDark,
                modifier = Modifier.padding(10.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Tabel
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EmeraldPrimary)
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Nama Anggota",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .width(135.dp)
                            .padding(horizontal = 12.dp)
                    )

                    Row(modifier = Modifier.horizontalScroll(horizontalScrollState)) {
                        for (period in 1..totalPeriods) {
                            Text(
                                text = "Ke-$period",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(50.dp)
                            )
                        }
                    }
                }

                // Isi Matriks Anggota x Periode
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(members, key = { it.id }) { member ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(135.dp)
                                    .padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = if (member.turnOrder > 0) "${member.turnOrder}. ${member.name}" else member.name,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(modifier = Modifier.horizontalScroll(horizontalScrollState)) {
                                for (period in 1..totalPeriods) {
                                    val isChecked = paidMap.containsKey("${member.id}_$period")
                                    Box(
                                        modifier = Modifier.width(50.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = { wantCheck ->
                                                if (wantCheck) {
                                                    pendingConfirm = member to period
                                                } else {
                                                    alreadyPaidTarget = member to period
                                                }
                                            },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = StatusPaidGreen,
                                                uncheckedColor = TextSecondary
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = DividerColor)
                    }
                }
            }
        }
    }

    // Jendela Peringatan Konfirmasi Pembayaran
    pendingConfirm?.let { (member, period) ->
        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            title = { Text("Konfirmasi Pembayaran", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Apakah anggota \"${member.name}\" telah membayar untuk Periode ke-$period sebesar ${Formatters.formatRupiah(group.amountPerPeriod)}?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConfirmPayment(member, period)
                        receiptToPrint = ThermalReceiptData(
                            dateMillis = System.currentTimeMillis(),
                            groupName = group.groupName,
                            organizerName = organizer?.fullName?.ifBlank { "Penyelenggara" } ?: "Penyelenggara",
                            paymentNumber = period,
                            memberName = member.name,
                            amount = group.amountPerPeriod
                        )
                        pendingConfirm = null
                    }
                ) {
                    Text("Lanjutkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirm = null }) {
                    Text("Batal")
                }
            }
        )
    }

    // Dialog jika kotak sudah tercentang diklik kembali (bisa cetak ulang atau batalkan)
    alreadyPaidTarget?.let { (member, period) ->
        val existing = paidMap["${member.id}_$period"]
        AlertDialog(
            onDismissRequest = { alreadyPaidTarget = null },
            title = { Text("Pembayaran Sudah Tercatat", fontWeight = FontWeight.Bold) },
            text = {
                Text("${member.name} sudah tercatat membayar pada Periode ke-$period.")
            },
            confirmButton = {
                Button(onClick = {
                    receiptToPrint = ThermalReceiptData(
                        dateMillis = existing?.paidAt ?: System.currentTimeMillis(),
                        groupName = group.groupName,
                        organizerName = organizer?.fullName?.ifBlank { "Penyelenggara" } ?: "Penyelenggara",
                        paymentNumber = period,
                        memberName = member.name,
                        amount = group.amountPerPeriod
                    )
                    alreadyPaidTarget = null
                }) {
                    Icon(Icons.Rounded.Print, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cetak Ulang Struk")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            onCancelPayment(member, period)
                            alreadyPaidTarget = null
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = StatusUnpaidRed)
                    ) {
                        Text("Hapus Centang")
                    }
                    TextButton(onClick = { alreadyPaidTarget = null }) {
                        Text("Tutup")
                    }
                }
            }
        )
    }

    // Jendela Print Thermal 50mm
    receiptToPrint?.let { receipt ->
        ThermalPrintDialog(
            receipt = receipt,
            onDismiss = { receiptToPrint = null }
        )
    }
}
