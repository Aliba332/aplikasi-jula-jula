package com.julajula.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "organizers")
data class OrganizerEntity(
    @PrimaryKey val id: String,
    val uniqueOrganizerCode: String,
    val fullName: String,
    val whatsappNumber: String,
    val email: String,
    val address: String,
    val bankInfo: String,
    val isSynced: Boolean = false
)

@Entity(tableName = "arisan_groups")
data class ArisanGroupEntity(
    @PrimaryKey val id: String,
    val organizerId: String,
    val shareCode: String,
    val groupName: String,
    val periodDays: Int,
    val amountPerPeriod: Long,
    val isShuffled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
)

@Entity(tableName = "members")
data class MemberEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val name: String,
    val phone: String,
    val address: String,
    val turnOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "payments",
    indices = [Index(value = ["memberId", "periodNumber"], unique = true)]
)
data class PaymentEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val memberId: String,
    val periodNumber: Int,
    val isPaid: Boolean = true,
    val paidAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false
)
