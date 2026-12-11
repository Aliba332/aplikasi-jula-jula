package com.julajula.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OrganizerDto(
    val id: String,
    @SerialName("unique_organizer_code") val uniqueOrganizerCode: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("whatsapp_number") val whatsappNumber: String = "",
    val email: String = "",
    val address: String = "",
    @SerialName("bank_info") val bankInfo: String = ""
)

@Serializable
data class ArisanGroupDto(
    val id: String,
    @SerialName("organizer_id") val organizerId: String,
    @SerialName("share_code") val shareCode: String,
    @SerialName("group_name") val groupName: String,
    @SerialName("period_days") val periodDays: Int,
    @SerialName("amount_per_period") val amountPerPeriod: Long,
    @SerialName("is_shuffled") val isShuffled: Boolean = false
)

@Serializable
data class MemberDto(
    val id: String,
    @SerialName("group_id") val groupId: String,
    val name: String,
    val phone: String,
    val address: String = "",
    @SerialName("turn_order") val turnOrder: Int = 0
)

@Serializable
data class PaymentDto(
    val id: String,
    @SerialName("group_id") val groupId: String,
    @SerialName("member_id") val memberId: String,
    @SerialName("period_number") val periodNumber: Int,
    @SerialName("is_paid") val isPaid: Boolean = true
)
