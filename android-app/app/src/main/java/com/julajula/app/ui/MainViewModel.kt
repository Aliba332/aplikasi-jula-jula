package com.julajula.app.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.julajula.app.data.local.*
import com.julajula.app.data.remote.*
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    // Nanti diisi URL GitHub Pages Anda di Tahap 6 (boleh dikosongkan dulu sekarang)
    val webViewerBaseUrl: String = ""

    private val db = AppDatabase.getInstance(application)
    private val organizerDao = db.organizerDao()
    private val groupDao = db.groupDao()
    private val memberDao = db.memberDao()
    private val paymentDao = db.paymentDao()
    private val session = SessionManager(application)

    private val _activeOrganizerId = MutableStateFlow(session.organizerId)
    val activeOrganizerId: StateFlow<String?> = _activeOrganizerId

    private val _isOfflineMode = MutableStateFlow(session.isOfflineMode)
    val isOfflineMode: StateFlow<Boolean> = _isOfflineMode

    private val _isLoadingAuth = MutableStateFlow(false)
    val isLoadingAuth: StateFlow<Boolean> = _isLoadingAuth

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing

    private val _selectedGroupId = MutableStateFlow<String?>(null)
    val selectedGroupId: StateFlow<String?> = _selectedGroupId

    val organizer: StateFlow<OrganizerEntity?> = _activeOrganizerId
        .flatMapLatest { id ->
            if (id == null) flowOf(null) else organizerDao.observeOrganizer(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val groups: StateFlow<List<ArisanGroupEntity>> = _activeOrganizerId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else groupDao.observeGroups(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedGroup: StateFlow<ArisanGroupEntity?> = _selectedGroupId
        .flatMapLatest { gid ->
            if (gid == null) flowOf(null) else groupDao.observeGroupById(gid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedGroupMembers: StateFlow<List<MemberEntity>> = _selectedGroupId
        .flatMapLatest { gid ->
            if (gid == null) flowOf(emptyList()) else memberDao.observeMembers(gid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedGroupPayments: StateFlow<List<PaymentEntity>> = _selectedGroupId
        .flatMapLatest { gid ->
            if (gid == null) flowOf(emptyList()) else paymentDao.observePaymentsByGroup(gid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            if (_activeOrganizerId.value != null && !_isOfflineMode.value && isNetworkAvailable()) {
                syncAllInternal(showToast = false)
            }
        }
    }

    fun selectGroup(groupId: String?) {
        _selectedGroupId.value = groupId
    }

    fun authSubmit(
        isRegister: Boolean,
        useWhatsApp: Boolean,
        fullName: String,
        identifier: String,
        password: String
    ) {
        viewModelScope.launch {
            _authError.value = null
            if (!SupabaseClientProvider.isConfigured) {
                _authError.value = "Supabase URL/Key belum diisi. Gunakan 'Mode Offline' dulu atau isi SupabaseClientProvider.kt."
                return@launch
            }
            if (!isNetworkAvailable()) {
                _authError.value = "Tidak ada koneksi internet. Silakan gunakan 'Mode Offline'."
                return@launch
            }

            _isLoadingAuth.value = true
            try {
                val client = SupabaseClientProvider.client
                val authEmail = if (useWhatsApp) {
                    SessionManager.normalizeWhatsAppToEmail(identifier)
                } else {
                    identifier
                }

                if (isRegister) {
                    client.auth.signUpWith(Email) {
                        email = authEmail
                        this.password = password
                    }
                } else {
                    client.auth.signInWith(Email) {
                        email = authEmail
                        this.password = password
                    }
                }

                val userId = client.auth.currentUserOrNull()?.id
                    ?: throw Exception("Gagal mendapatkan ID pengguna. Pastikan 'Confirm email' di Supabase sudah dimatikan.")

                val existingRemote = try {
                    client.from("organizers")
                        .select { filter { eq("id", userId) } }
                        .decodeList<OrganizerDto>()
                        .firstOrNull()
                } catch (_: Exception) {
                    null
                }

                val orgEntity = if (existingRemote != null) {
                    OrganizerEntity(
                        id = existingRemote.id,
                        uniqueOrganizerCode = existingRemote.uniqueOrganizerCode,
                        fullName = existingRemote.fullName,
                        whatsappNumber = existingRemote.whatsappNumber,
                        email = existingRemote.email,
                        address = existingRemote.address,
                        bankInfo = existingRemote.bankInfo,
                        isSynced = true
                    )
                } else {
                    val waNumber = if (useWhatsApp) SessionManager.formatWhatsAppNumber(identifier) else ""
                    val realEmail = if (useWhatsApp) "" else identifier
                    val newOrg = OrganizerEntity(
                        id = userId,
                        uniqueOrganizerCode = SessionManager.generateCode("ORG"),
                        fullName = fullName.ifBlank { "Penyelenggara" },
                        whatsappNumber = waNumber,
                        email = realEmail,
                        address = "",
                        bankInfo = "",
                        isSynced = false
                    )
                    try {
                        client.from("organizers").upsert(
                            OrganizerDto(
                                id = newOrg.id,
                                uniqueOrganizerCode = newOrg.uniqueOrganizerCode,
                                fullName = newOrg.fullName,
                                whatsappNumber = newOrg.whatsappNumber,
                                email = newOrg.email,
                                address = newOrg.address,
                                bankInfo = newOrg.bankInfo
                            )
                        )
                        newOrg.copy(isSynced = true)
                    } catch (_: Exception) {
                        newOrg
                    }
                }

                organizerDao.upsert(orgEntity)
                session.organizerId = orgEntity.id
                session.isOfflineMode = false
                _isOfflineMode.value = false
                _activeOrganizerId.value = orgEntity.id

                syncAllInternal(showToast = false)
            } catch (e: Exception) {
                _authError.value = e.message ?: "Terjadi kesalahan saat masuk."
            } finally {
                _isLoadingAuth.value = false
            }
        }
    }

    fun continueOffline() {
        viewModelScope.launch {
            val offlineId = session.getOrCreateLocalOfflineId()
            val existing = organizerDao.getOrganizer(offlineId)
            if (existing == null) {
                organizerDao.upsert(
                    OrganizerEntity(
                        id = offlineId,
                        uniqueOrganizerCode = SessionManager.generateCode("OFF"),
                        fullName = "Penyelenggara Offline",
                        whatsappNumber = "",
                        email = "",
                        address = "",
                        bankInfo = "",
                        isSynced = false
                    )
                )
            }
            session.organizerId = offlineId
            session.isOfflineMode = true
            _isOfflineMode.value = true
            _activeOrganizerId.value = offlineId
        }
    }

    fun logout() {
        viewModelScope.launch {
            try {
                if (SupabaseClientProvider.isConfigured && !_isOfflineMode.value) {
                    SupabaseClientProvider.client.auth.signOut()
                }
            } catch (_: Exception) {
            }
            session.clearSession()
            _selectedGroupId.value = null
            _isOfflineMode.value = false
            _activeOrganizerId.value = null
        }
    }

    fun updateOrganizerProfile(
        fullName: String,
        phone: String,
        email: String,
        address: String,
        bankInfo: String
    ) {
        viewModelScope.launch {
            val current = organizer.value ?: return@launch
            val updated = current.copy(
                fullName = fullName,
                whatsappNumber = phone,
                email = email,
                address = address,
                bankInfo = bankInfo,
                isSynced = false
            )
            organizerDao.upsert(updated)
            Toast.makeText(getApplication(), "Profil disimpan!", Toast.LENGTH_SHORT).show()
            syncInBackgroundIfOnline()
        }
    }

    fun addGroup(name: String, periodDays: Int, amount: Long) {
        viewModelScope.launch {
            val orgId = _activeOrganizerId.value ?: return@launch
            val group = ArisanGroupEntity(
                id = UUID.randomUUID().toString(),
                organizerId = orgId,
                shareCode = SessionManager.generateCode("JULA"),
                groupName = name,
                periodDays = periodDays,
                amountPerPeriod = amount,
                isShuffled = false,
                isSynced = false
            )
            groupDao.upsert(group)
            syncInBackgroundIfOnline()
        }
    }

    fun deleteGroup(group: ArisanGroupEntity) {
        viewModelScope.launch {
            groupDao.softDelete(group.id)
            syncInBackgroundIfOnline()
        }
    }

    fun updateGroupRules(group: ArisanGroupEntity, name: String, periodDays: Int, amount: Long) {
        viewModelScope.launch {
            groupDao.upsert(
                group.copy(
                    groupName = name,
                    periodDays = periodDays,
                    amountPerPeriod = amount,
                    isSynced = false
                )
            )
            syncInBackgroundIfOnline()
        }
    }

    fun addMember(groupId: String, name: String, phone: String, address: String) {
        viewModelScope.launch {
            val currentCount = memberDao.getActiveMembers(groupId).size
            val member = MemberEntity(
                id = UUID.randomUUID().toString(),
                groupId = groupId,
                name = name,
                phone = phone,
                address = address,
                turnOrder = currentCount + 1,
                isSynced = false
            )
            memberDao.upsert(member)
            syncInBackgroundIfOnline()
        }
    }

    fun editMember(member: MemberEntity, name: String, phone: String, address: String) {
        viewModelScope.launch {
            memberDao.upsert(
                member.copy(
                    name = name,
                    phone = phone,
                    address = address,
                    isSynced = false
                )
            )
            syncInBackgroundIfOnline()
        }
    }

    fun deleteMember(member: MemberEntity) {
        viewModelScope.launch {
            memberDao.softDelete(member.id)
            syncInBackgroundIfOnline()
        }
    }

    fun shuffleMembers(group: ArisanGroupEntity) {
        viewModelScope.launch {
            val active = memberDao.getActiveMembers(group.id)
            if (active.size < 2) return@launch
            val shuffled = active.shuffled().mapIndexed { idx, m ->
                m.copy(turnOrder = idx + 1, isSynced = false)
            }
            memberDao.updateAll(shuffled)
            groupDao.upsert(group.copy(isShuffled = true, isSynced = false))
            Toast.makeText(getApplication(), "Urutan anggota berhasil diacak!", Toast.LENGTH_SHORT).show()
            syncInBackgroundIfOnline()
        }
    }

    fun unlockShuffle(group: ArisanGroupEntity) {
        viewModelScope.launch {
            groupDao.upsert(group.copy(isShuffled = false, isSynced = false))
            Toast.makeText(getApplication(), "Tombol Acak diaktifkan kembali.", Toast.LENGTH_SHORT).show()
            syncInBackgroundIfOnline()
        }
    }

    fun saveManualOrder(updatedMembers: List<MemberEntity>) {
        viewModelScope.launch {
            memberDao.updateAll(updatedMembers)
            Toast.makeText(getApplication(), "Urutan diperbarui!", Toast.LENGTH_SHORT).show()
            syncInBackgroundIfOnline()
        }
    }

    fun confirmPayment(groupId: String, member: MemberEntity, periodNumber: Int) {
        viewModelScope.launch {
            val deterministicId = UUID.nameUUIDFromBytes("${member.id}_$periodNumber".toByteArray()).toString()
            val payment = PaymentEntity(
                id = deterministicId,
                groupId = groupId,
                memberId = member.id,
                periodNumber = periodNumber,
                isPaid = true,
                paidAt = System.currentTimeMillis(),
                isSynced = false
            )
            paymentDao.upsert(payment)
            syncInBackgroundIfOnline()
        }
    }

    fun cancelPayment(member: MemberEntity, periodNumber: Int) {
        viewModelScope.launch {
            val existing = paymentDao.getPayment(member.id, periodNumber)
            paymentDao.deletePayment(member.id, periodNumber)
            if (existing != null && SupabaseClientProvider.isConfigured && !_isOfflineMode.value && isNetworkAvailable()) {
                try {
                    SupabaseClientProvider.client.from("payments").delete {
                        filter { eq("id", existing.id) }
                    }
                } catch (_: Exception) {
                }
            }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            syncAllInternal(showToast = true)
        }
    }

    private fun syncInBackgroundIfOnline() {
        if (!_isOfflineMode.value && SupabaseClientProvider.isConfigured && isNetworkAvailable()) {
            viewModelScope.launch { syncAllInternal(showToast = false) }
        }
    }

    private suspend fun syncAllInternal(showToast: Boolean) {
        val orgId = _activeOrganizerId.value ?: return
        if (_isOfflineMode.value || !SupabaseClientProvider.isConfigured || !isNetworkAvailable()) {
            if (showToast) {
                Toast.makeText(getApplication(), "Tidak ada internet / Mode Offline aktif.", Toast.LENGTH_SHORT).show()
            }
            return
        }

        _isSyncing.value = true
        try {
            val client = SupabaseClientProvider.client

            // 1. Push Profil Penyelenggara
            val localOrg = organizerDao.getOrganizer(orgId)
            if (localOrg != null && !localOrg.isSynced) {
                client.from("organizers").upsert(
                    OrganizerDto(
                        id = localOrg.id,
                        uniqueOrganizerCode = localOrg.uniqueOrganizerCode,
                        fullName = localOrg.fullName,
                        whatsappNumber = localOrg.whatsappNumber,
                        email = localOrg.email,
                        address = localOrg.address,
                        bankInfo = localOrg.bankInfo
                    )
                )
                organizerDao.upsert(localOrg.copy(isSynced = true))
            }

            // 2. Push Grup (Hapus atau Upsert)
            val unsyncedGroups = groupDao.getUnsyncedGroups(orgId)
            for (g in unsyncedGroups) {
                if (g.isDeleted) {
                    client.from("arisan_groups").delete { filter { eq("id", g.id) } }
                    groupDao.upsert(g.copy(isSynced = true))
                } else {
                    client.from("arisan_groups").upsert(
                        ArisanGroupDto(
                            id = g.id,
                            organizerId = g.organizerId,
                            shareCode = g.shareCode,
                            groupName = g.groupName,
                            periodDays = g.periodDays,
                            amountPerPeriod = g.amountPerPeriod,
                            isShuffled = g.isShuffled
                        )
                    )
                    groupDao.upsert(g.copy(isSynced = true))
                }
            }

            // 3. Push Anggota
            val unsyncedMembers = memberDao.getUnsyncedMembers()
            for (m in unsyncedMembers) {
                if (m.isDeleted) {
                    client.from("members").delete { filter { eq("id", m.id) } }
                    memberDao.upsert(m.copy(isSynced = true))
                } else {
                    client.from("members").upsert(
                        MemberDto(
                            id = m.id,
                            groupId = m.groupId,
                            name = m.name,
                            phone = m.phone,
                            address = m.address,
                            turnOrder = m.turnOrder
                        )
                    )
                    memberDao.upsert(m.copy(isSynced = true))
                }
            }

            // 4. Push Pembayaran
            val unsyncedPayments = paymentDao.getUnsyncedPayments()
            for (p in unsyncedPayments) {
                client.from("payments").upsert(
                    PaymentDto(
                        id = p.id,
                        groupId = p.groupId,
                        memberId = p.memberId,
                        periodNumber = p.periodNumber,
                        isPaid = p.isPaid
                    )
                )
                paymentDao.upsert(p.copy(isSynced = true))
            }

            // 5. Pull Data Terbaru dari Cloud (jika login di HP baru)
            val remoteGroups = client.from("arisan_groups")
                .select { filter { eq("organizer_id", orgId) } }
                .decodeList<ArisanGroupDto>()

            for (rg in remoteGroups) {
                val localExisting = groupDao.getGroupById(rg.id)
                if (localExisting?.isDeleted == true) continue
                groupDao.upsert(
                    ArisanGroupEntity(
                        id = rg.id,
                        organizerId = rg.organizerId,
                        shareCode = rg.shareCode,
                        groupName = rg.groupName,
                        periodDays = rg.periodDays,
                        amountPerPeriod = rg.amountPerPeriod,
                        isShuffled = rg.isShuffled,
                        createdAt = localExisting?.createdAt ?: System.currentTimeMillis(),
                        isSynced = true,
                        isDeleted = false
                    )
                )

                val remoteMembers = client.from("members")
                    .select { filter { eq("group_id", rg.id) } }
                    .decodeList<MemberDto>()
                memberDao.upsertAll(
                    remoteMembers.map { rm ->
                        MemberEntity(
                            id = rm.id,
                            groupId = rm.groupId,
                            name = rm.name,
                            phone = rm.phone,
                            address = rm.address,
                            turnOrder = rm.turnOrder,
                            isSynced = true
                        )
                    }
                )

                val remotePayments = client.from("payments")
                    .select { filter { eq("group_id", rg.id) } }
                    .decodeList<PaymentDto>()
                paymentDao.upsertAll(
                    remotePayments.map { rp ->
                        PaymentEntity(
                            id = rp.id,
                            groupId = rp.groupId,
                            memberId = rp.memberId,
                            periodNumber = rp.periodNumber,
                            isPaid = rp.isPaid,
                            isSynced = true
                        )
                    }
                )
            }

            if (showToast) {
                Toast.makeText(getApplication(), "Sinkronisasi Cloud berhasil!", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            if (showToast) {
                Toast.makeText(getApplication(), "Gagal sinkron: ${e.message}", Toast.LENGTH_LONG).show()
            }
        } finally {
            _isSyncing.value = false
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
