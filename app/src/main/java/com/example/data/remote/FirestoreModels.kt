package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class DebtDirection(val code: String, val labelSr: String) {
    KO_MENI_DUGUJE("KO_MENI_DUGUJE", "Ko meni duguje"),
    KOME_JA_DUGUJEM("KOME_JA_DUGUJEM", "Kome ja dugujem");

    companion object {
        fun fromCode(raw: String): DebtDirection =
            entries.firstOrNull { it.code == raw } ?: KO_MENI_DUGUJE
    }
}

enum class DebtStatus(val label: String) {
    AKTIVNO("Aktivno"),
    VRACENO("Vraćeno");

    companion object {
        fun fromLabel(raw: String): DebtStatus =
            entries.firstOrNull { it.label == raw } ?: AKTIVNO
    }
}

enum class AppThemeMode(val code: String) {
    DARK("DARK"),
    LIGHT("LIGHT");

    companion object {
        fun fromCode(raw: String): AppThemeMode =
            entries.firstOrNull { it.code == raw } ?: DARK
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val avatarColorHex: String = "#3A4FFF",
    val avatarUri: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProfileSettingsDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
    val activeYear: Long = 2026L,
    val activeMonth: Long = 12L,
    val exchangeRate: Double = 117.0,
    val expenseCategories: List<String> = listOf("RAČUNI", "DODATNO", "OSTALO"),
    val incomeCategories: List<String> = listOf("Plata", "Freelance", "Bonus", "Ostali prihodi"),
    val debtCategories: List<String> = listOf("Pozajmica", "Usluga", "Kupovina", "Ostalo"),
    val themeMode: String = AppThemeMode.DARK.code,
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrihodDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
    val year: Long = 2026L,
    val month: Long = 12L,
    val day: Long = 1L,
    val dateIso: String = "2026-12-01",
    val category: String = "Plata",
    val description: String = "",
    val amountRsd: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RashodDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
    val year: Long = 2026L,
    val month: Long = 12L,
    val day: Long = 1L,
    val dateIso: String = "2026-12-01",
    val category: String = "RAČUNI",
    val description: String = "",
    val amountRsd: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UstedjenoDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
    val year: Long = 2026L,
    val month: Long = 12L,
    val day: Long = 1L,
    val dateIso: String = "",
    val amountEur: Double = 0.0,
    val exchangeRate: Double = 117.0,
    val amountRsd: Double = 0.0,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DugovanjeDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
    val dateIso: String = "2026-12-01",
    val person: String = "",
    val category: String = "Pozajmica",
    val amountRsd: Double = 0.0,
    val direction: String = DebtDirection.KO_MENI_DUGUJE.code,
    val status: String = DebtStatus.AKTIVNO.label,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
