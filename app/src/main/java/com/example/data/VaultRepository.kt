package com.example.data

import com.example.security.PasswordStrengthAnalyzer
import com.example.security.VaultCryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class VaultRepository(
    private val dao: PasswordDao,
    private val groupDao: PasswordGroupDao,
    private val crypto: VaultCryptoManager
) {
    val entries: Flow<List<PasswordEntry>> = dao.observeAll()
        .map { entities ->
            entities.map { entity -> entity.toDomain() }
        }
        .flowOn(Dispatchers.Default)

    val groups: Flow<List<PasswordGroup>> = groupDao.observeAll()
        .map { entities ->
            entities.map { it.toDomain() }
        }
        .flowOn(Dispatchers.Default)

    suspend fun saveEntry(entry: PasswordEntry): Long = withContext(Dispatchers.Default) {
        val now = System.currentTimeMillis()
        val strength = PasswordStrengthAnalyzer.analyze(entry.password).level.score
        val entity = PasswordEntity(
            id = entry.id,
            title = entry.title.trim(),
            category = entry.category.name,
            username = entry.username.trim(),
            encryptedPassword = crypto.encrypt(entry.password),
            websiteOrContext = entry.websiteOrContext.trim(),
            encryptedNotes = crypto.encrypt(entry.notes.trim()),
            isFavorite = entry.isFavorite,
            strengthScore = strength,
            createdAt = if (entry.id == 0L) now else entry.createdAt,
            updatedAt = now,
            brandLogoId = entry.brandLogoId.ifBlank { BrandLogo.AUTO },
            groupId = entry.groupId
        )
        if (entry.id == 0L) {
            dao.insert(entity)
        } else {
            dao.update(entity)
            entry.id
        }
    }

    suspend fun toggleFavorite(id: Long, currentFavorite: Boolean) = withContext(Dispatchers.IO) {
        dao.setFavorite(id = id, isFavorite = !currentFavorite, updatedAt = System.currentTimeMillis())
    }

    suspend fun deleteEntry(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
    }

    suspend fun saveGroup(group: PasswordGroup): Long = withContext(Dispatchers.IO) {
        val entity = PasswordGroupEntity(
            id = group.id,
            name = group.name.trim(),
            iconKey = group.icon.key,
            colorHex = group.colorHex,
            createdAt = if (group.id == 0L) System.currentTimeMillis() else group.createdAt
        )
        if (group.id == 0L) {
            groupDao.insert(entity)
        } else {
            groupDao.update(entity)
            group.id
        }
    }

    suspend fun deleteGroup(groupId: Long) = withContext(Dispatchers.IO) {
        // Detach entries safely so passwords are never deleted when a group is removed
        dao.clearGroupAssignment(groupId)
        groupDao.deleteById(groupId)
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        dao.deleteAll()
        groupDao.deleteAll()
    }

    private fun PasswordEntity.toDomain(): PasswordEntry = PasswordEntry(
        id = id,
        title = title,
        category = PasswordCategory.fromName(category),
        username = username,
        password = crypto.decrypt(encryptedPassword),
        websiteOrContext = websiteOrContext,
        notes = crypto.decrypt(encryptedNotes),
        isFavorite = isFavorite,
        strengthScore = strengthScore,
        createdAt = createdAt,
        updatedAt = updatedAt,
        brandLogoId = brandLogoId,
        groupId = groupId
    )

    private fun PasswordGroupEntity.toDomain(): PasswordGroup = PasswordGroup(
        id = id,
        name = name,
        icon = GroupIconOption.fromKey(iconKey),
        colorHex = colorHex,
        createdAt = createdAt
    )
}
