package com.julajula.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.julajula.app.ui.MainViewModel
import com.julajula.app.ui.screens.*
import com.julajula.app.ui.theme.JulaJulaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            JulaJulaTheme {
                val vm: MainViewModel = viewModel()
                val organizerId by vm.activeOrganizerId.collectAsState()
                val organizer by vm.organizer.collectAsState()
                val groups by vm.groups.collectAsState()
                val selectedGroup by vm.selectedGroup.collectAsState()
                val members by vm.selectedGroupMembers.collectAsState()
                val payments by vm.selectedGroupPayments.collectAsState()
                val isLoadingAuth by vm.isLoadingAuth.collectAsState()
                val authError by vm.authError.collectAsState()
                val isSyncing by vm.isSyncing.collectAsState()
                val isOfflineMode by vm.isOfflineMode.collectAsState()

                var showSettingsDialog by remember { mutableStateOf(false) }

                if (organizerId == null) {
                    LoginScreen(
                        isLoading = isLoadingAuth,
                        errorMessage = authError,
                        onAuthSubmit = { isReg, useWa, name, iden, pass ->
                            vm.authSubmit(isReg, useWa, name, iden, pass)
                        },
                        onContinueOffline = { vm.continueOffline() }
                    )
                } else if (selectedGroup != null) {
                    val activeGroup = selectedGroup!!
                    BackHandler {
                        vm.selectGroup(null)
                    }
                    GroupDetailScreen(
                        group = activeGroup,
                        organizer = organizer,
                        members = members,
                        payments = payments,
                        webViewerBaseUrl = vm.webViewerBaseUrl,
                        onBack = { vm.selectGroup(null) },
                        onAddMember = { name, phone, address ->
                            vm.addMember(activeGroup.id, name, phone, address)
                        },
                        onEditMember = { member, name, phone, address ->
                            vm.editMember(member, name, phone, address)
                        },
                        onDeleteMember = { member -> vm.deleteMember(member) },
                        onShuffleMembers = { vm.shuffleMembers(activeGroup) },
                        onUnlockShuffle = { vm.unlockShuffle(activeGroup) },
                        onManualReorder = { updated -> vm.saveManualOrder(updated) },
                        onConfirmPayment = { member, period ->
                            vm.confirmPayment(activeGroup.id, member, period)
                        },
                        onCancelPayment = { member, period ->
                            vm.cancelPayment(member, period)
                        },
                        onUpdateRules = { name, days, amount ->
                            vm.updateGroupRules(activeGroup, name, days, amount)
                        }
                    )
                } else {
                    HomeScreen(
                        organizer = organizer,
                        groups = groups,
                        isSyncing = isSyncing,
                        isOfflineMode = isOfflineMode,
                        onOpenSettings = { showSettingsDialog = true },
                        onSyncClick = { vm.syncNow() },
                        onAddGroup = { name, days, amount -> vm.addGroup(name, days, amount) },
                        onDeleteGroup = { group -> vm.deleteGroup(group) },
                        onGroupClick = { group -> vm.selectGroup(group.id) }
                    )
                }

                if (showSettingsDialog) {
                    OrganizerSettingsDialog(
                        organizer = organizer,
                        onDismiss = { showSettingsDialog = false },
                        onSave = { name, phone, email, address, bank ->
                            vm.updateOrganizerProfile(name, phone, email, address, bank)
                            showSettingsDialog = false
                        },
                        onLogout = {
                            showSettingsDialog = false
                            vm.logout()
                        }
                    )
                }
            }
        }
    }
}
