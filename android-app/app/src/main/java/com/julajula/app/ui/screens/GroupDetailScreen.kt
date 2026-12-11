package com.julajula.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.julajula.app.data.local.ArisanGroupEntity
import com.julajula.app.data.local.MemberEntity
import com.julajula.app.data.local.OrganizerEntity
import com.julajula.app.data.local.PaymentEntity
import com.julajula.app.ui.theme.EmeraldLight
import com.julajula.app.ui.theme.EmeraldPrimary
import com.julajula.app.ui.theme.WarmBackground

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailScreen(
    group: ArisanGroupEntity,
    organizer: OrganizerEntity?,
    members: List<MemberEntity>,
    payments: List<PaymentEntity>,
    webViewerBaseUrl: String,
    onBack: () -> Unit,
    onAddMember: (name: String, phone: String, address: String) -> Unit,
    onEditMember: (MemberEntity, name: String, phone: String, address: String) -> Unit,
    onDeleteMember: (MemberEntity) -> Unit,
    onShuffleMembers: () -> Unit,
    onUnlockShuffle: () -> Unit,
    onManualReorder: (List<MemberEntity>) -> Unit,
    onConfirmPayment: (member: MemberEntity, periodNumber: Int) -> Unit,
    onCancelPayment: (member: MemberEntity, periodNumber: Int) -> Unit,
    onUpdateRules: (name: String, periodDays: Int, amount: Long) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = WarmBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = group.groupName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = EmeraldPrimary)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.Groups, null) },
                    label = { Text("Anggota") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EmeraldPrimary,
                        selectedTextColor = EmeraldPrimary,
                        indicatorColor = EmeraldLight
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.ReceiptLong, null) },
                    label = { Text("Buku Setoran") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EmeraldPrimary,
                        selectedTextColor = EmeraldPrimary,
                        indicatorColor = EmeraldLight
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.Tune, null) },
                    label = { Text("Pengaturan") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EmeraldPrimary,
                        selectedTextColor = EmeraldPrimary,
                        indicatorColor = EmeraldLight
                    )
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (selectedTab) {
                0 -> MembersTab(
                    group = group,
                    members = members,
                    payments = payments,
                    onAddMember = onAddMember,
                    onEditMember = onEditMember,
                    onDeleteMember = onDeleteMember,
                    onShuffleMembers = onShuffleMembers,
                    onUnlockShuffle = onUnlockShuffle,
                    onManualReorder = onManualReorder
                )
                1 -> PaymentMatrixTab(
                    group = group,
                    organizer = organizer,
                    members = members,
                    payments = payments,
                    onConfirmPayment = onConfirmPayment,
                    onCancelPayment = onCancelPayment
                )
                2 -> GroupSettingsTab(
                    group = group,
                    webViewerBaseUrl = webViewerBaseUrl,
                    onUpdateRules = onUpdateRules
                )
            }
        }
    }
}
