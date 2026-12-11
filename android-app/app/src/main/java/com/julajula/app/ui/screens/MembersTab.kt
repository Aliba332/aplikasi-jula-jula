package com.julajula.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.julajula.app.data.local.ArisanGroupEntity
import com.julajula.app.data.local.MemberEntity
import com.julajula.app.data.local.PaymentEntity
import com.julajula.app.ui.theme.*

@Composable
fun MembersTab(
    group: ArisanGroupEntity,
    members: List<MemberEntity>,
    payments: List<PaymentEntity>,
    onAddMember: (name: String, phone: String, address: String) -> Unit,
    onEditMember: (MemberEntity, name: String, phone: String, address: String) -> Unit,
    onDeleteMember: (MemberEntity) -> Unit,
    onShuffleMembers: () -> Unit,
    onUnlockShuffle: () -> Unit,
    onManualReorder: (List<MemberEntity>) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var memberToEdit by remember { mutableStateOf<MemberEntity?>(null) }
    var memberToDelete by remember { mutableStateOf<MemberEntity?>(null) }
    var showUbahAcakanDialog by remember { mutableStateOf(false) }

    // Pemilih periode untuk indikator X merah / ✓ hijau pada kartu anggota
    val totalPeriods = maxOf(1, members.size)
    var selectedPeriod by remember(members.size) { mutableIntStateOf(1) }
    if (selectedPeriod > totalPeriods) selectedPeriod = totalPeriods

    val paidMemberIdsThisPeriod = remember(payments, selectedPeriod) {
        payments.filter { it.periodNumber == selectedPeriod && it.isPaid }
            .map { it.memberId }
            .toSet()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // Baris Tombol: Tambah Anggota, Acak, Ubah Acakan
        Button(
            onClick = { showAddDialog = true },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Rounded.PersonAdd, null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Tambahkan Anggota", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Tombol Acak: Nonaktif setelah diklik (group.isShuffled == true)
            Button(
                onClick = onShuffleMembers,
                enabled = !group.isShuffled && members.size >= 2,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SoftGold,
                    contentColor = TextPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Acak", fontWeight = FontWeight.Bold)
            }

            // Tombol Ubah Acakan: Aktif di saat tombol Acak tidak berfungsi
            OutlinedButton(
                onClick = { showUbahAcakanDialog = true },
                enabled = group.isShuffled,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.LockOpen, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Ubah Acakan", fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Pemilih Periode Status Bayar
        Surface(
            color = CardSurface,
            shape = RoundedCornerShape(12.dp),
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Status Bayar Periode:",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (selectedPeriod > 1) selectedPeriod-- },
                        enabled = selectedPeriod > 1,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, null)
                    }
                    Text(
                        text = "Ke-$selectedPeriod",
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary,
                        fontSize = 14.sp
                    )
                    IconButton(
                        onClick = { if (selectedPeriod < totalPeriods) selectedPeriod++ },
                        enabled = selectedPeriod < totalPeriods,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Rounded.ChevronRight, null)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (members.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Belum ada anggota terdaftar.\nKetuk 'Tambahkan Anggota' di atas.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(members, key = { it.id }) { member ->
                    val isPaid = paidMemberIdsThisPeriod.contains(member.id)
                    MemberCard(
                        member = member,
                        isPaid = isPaid,
                        onEdit = { memberToEdit = member },
                        onDelete = { memberToDelete = member }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        MemberFormDialog(
            title = "Tambah Anggota",
            initialName = "",
            initialPhone = "",
            initialAddress = "",
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, address ->
                onAddMember(name, phone, address)
                showAddDialog = false
            }
        )
    }

    memberToEdit?.let { target ->
        MemberFormDialog(
            title = "Edit Anggota",
            initialName = target.name,
            initialPhone = target.phone,
            initialAddress = target.address,
            onDismiss = { memberToEdit = null },
            onSave = { name, phone, address ->
                onEditMember(target, name, phone, address)
                memberToEdit = null
            }
        )
    }

    memberToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { memberToDelete = null },
            title = { Text("Hapus Anggota?") },
            text = { Text("Yakin menghapus ${target.name} dari grup ini?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMember(target)
                        memberToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusUnpaidRed)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { memberToDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showUbahAcakanDialog) {
        UbahAcakanDialog(
            members = members,
            onDismiss = { showUbahAcakanDialog = false },
            onUnlockShuffle = {
                onUnlockShuffle()
                showUbahAcakanDialog = false
            },
            onSaveManualOrder = { updated ->
                onManualReorder(updated)
                showUbahAcakanDialog = false
            }
        )
    }
}

@Composable
private fun MemberCard(
    member: MemberEntity,
    isPaid: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Nomor Urut Hasil Acakan + Indikator Status ✓ / ✕
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(46.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isPaid) StatusPaidBg else StatusUnpaidBg,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isPaid) "✓" else "✕",
                            color = if (isPaid) StatusPaidGreen else StatusUnpaidRed,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                if (member.turnOrder > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Urut #${member.turnOrder}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = member.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = TextPrimary
                )
                Text(
                    text = member.phone,
                    fontSize = 13.sp,
                    color = TextSecondary
                )
                Text(
                    text = if (isPaid) "Sudah bayar" else "Belum bayar",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isPaid) StatusPaidGreen else StatusUnpaidRed
                )
            }

            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, "Edit", tint = EmeraldPrimary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, "Hapus", tint = StatusUnpaidRed)
            }
        }
    }
}

@Composable
private fun MemberFormDialog(
    title: String,
    initialName: String,
    initialPhone: String,
    initialAddress: String,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, address: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf(initialPhone) }
    var address by remember { mutableStateOf(initialAddress) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Anggota") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("No. Handphone / WhatsApp") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Alamat") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), phone.trim(), address.trim()) },
                enabled = name.isNotBlank() && phone.isNotBlank()
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun UbahAcakanDialog(
    members: List<MemberEntity>,
    onDismiss: () -> Unit,
    onUnlockShuffle: () -> Unit,
    onSaveManualOrder: (List<MemberEntity>) -> Unit
) {
    var orderedList by remember(members) { mutableStateOf(members) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ubah Urutan Acakan", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    text = "Anda dapat mengaktifkan kembali tombol 'Acak' atau menggeser urutan secara manual:",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onUnlockShuffle,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Aktifkan Kembali Tombol Acak")
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                    items(orderedList.size) { index ->
                        val item = orderedList[index]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${index + 1} ${item.name}",
                                modifier = Modifier.weight(1f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            IconButton(
                                onClick = {
                                    if (index > 0) {
                                        val mutable = orderedList.toMutableList()
                                        val temp = mutable[index - 1]
                                        mutable[index - 1] = mutable[index]
                                        mutable[index] = temp
                                        orderedList = mutable
                                    }
                                },
                                enabled = index > 0,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, null, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (index < orderedList.lastIndex) {
                                        val mutable = orderedList.toMutableList()
                                        val temp = mutable[index + 1]
                                        mutable[index + 1] = mutable[index]
                                        mutable[index] = temp
                                        orderedList = mutable
                                    }
                                },
                                enabled = index < orderedList.lastIndex,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val renumbered = orderedList.mapIndexed { idx, m ->
                    m.copy(turnOrder = idx + 1, isSynced = false)
                }
                onSaveManualOrder(renumbered)
            }) {
                Text("Simpan Urutan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}
