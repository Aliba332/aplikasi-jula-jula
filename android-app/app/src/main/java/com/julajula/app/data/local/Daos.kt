package com.julajula.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface OrganizerDao {
    @Query("SELECT * FROM organizers WHERE id = :id LIMIT 1")
    fun observeOrganizer(id: String): Flow<OrganizerEntity?>

    @Query("SELECT * FROM organizers WHERE id = :id LIMIT 1")
    suspend fun getOrganizer(id: String): OrganizerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(organizer: OrganizerEntity)
}

@Dao
interface GroupDao {
    @Query("SELECT * FROM arisan_groups WHERE organizerId = :organizerId AND isDeleted = 0 ORDER BY createdAt DESC")
    fun observeGroups(organizerId: String): Flow<List<ArisanGroupEntity>>

    @Query("SELECT * FROM arisan_groups WHERE id = :groupId LIMIT 1")
    fun observeGroupById(groupId: String): Flow<ArisanGroupEntity?>

    @Query("SELECT * FROM arisan_groups WHERE id = :groupId LIMIT 1")
    suspend fun getGroupById(groupId: String): ArisanGroupEntity?

    @Query("SELECT * FROM arisan_groups WHERE organizerId = :organizerId AND isSynced = 0")
    suspend fun getUnsyncedGroups(organizerId: String): List<ArisanGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(group: ArisanGroupEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(groups: List<ArisanGroupEntity>)

    @Query("UPDATE arisan_groups SET isDeleted = 1, isSynced = 0 WHERE id = :groupId")
    suspend fun softDelete(groupId: String)
}

@Dao
interface MemberDao {
    @Query("SELECT * FROM members WHERE groupId = :groupId AND isDeleted = 0 ORDER BY CASE WHEN turnOrder = 0 THEN 999999 ELSE turnOrder END ASC, createdAt ASC")
    fun observeMembers(groupId: String): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members WHERE groupId = :groupId AND isDeleted = 0")
    suspend fun getActiveMembers(groupId: String): List<MemberEntity>

    @Query("SELECT * FROM members WHERE isSynced = 0")
    suspend fun getUnsyncedMembers(): List<MemberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(member: MemberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(members: List<MemberEntity>)

    @Update
    suspend fun updateAll(members: List<MemberEntity>)

    @Query("UPDATE members SET isDeleted = 1, isSynced = 0 WHERE id = :memberId")
    suspend fun softDelete(memberId: String)
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments WHERE groupId = :groupId")
    fun observePaymentsByGroup(groupId: String): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE memberId = :memberId AND periodNumber = :periodNumber LIMIT 1")
    suspend fun getPayment(memberId: String, periodNumber: Int): PaymentEntity?

    @Query("SELECT * FROM payments WHERE isSynced = 0")
    suspend fun getUnsyncedPayments(): List<PaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(payment: PaymentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(payments: List<PaymentEntity>)

    @Query("DELETE FROM payments WHERE memberId = :memberId AND periodNumber = :periodNumber")
    suspend fun deletePayment(memberId: String, periodNumber: Int)
}
