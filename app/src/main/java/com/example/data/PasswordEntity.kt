package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "passwords")
data class PasswordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val category: String,
    val username: String,
    val encryptedPassword: String,
    val websiteOrContext: String,
    val encryptedNotes: String,
    val isFavorite: Boolean = false,
    val strengthScore: Int = 2,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val brandLogoId: String = BrandLogo.AUTO,
    val groupId: Long? = null,
    val packageName: String = ""
)

data class PasswordEntry(
    val id: Long = 0L,
    val title: String,
    val category: PasswordCategory = PasswordCategory.LOGIN,
    val username: String = "",
    val password: String,
    val websiteOrContext: String = "",
    val notes: String = "",
    val isFavorite: Boolean = false,
    val strengthScore: Int = 2,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val brandLogoId: String = BrandLogo.AUTO,
    val groupId: Long? = null,
    val packageName: String = ""
) {
    val resolvedBrandLogo: BrandLogo?
        get() = BrandLogo.resolve(brandLogoId, title, "$websiteOrContext $packageName")
}
