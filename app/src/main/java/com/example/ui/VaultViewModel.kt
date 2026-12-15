package com.example.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.PersistableBundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PasswordCategory
import com.example.data.PasswordEntry
import com.example.data.PasswordGroup
import com.example.data.ThemeMode
import com.example.data.VaultDatabase
import com.example.data.VaultPreferences
import com.example.data.VaultRepository
import com.example.data.VaultSettings
import com.example.data.VaultViewMode
import com.example.security.BackupBundle
import com.example.security.BackupImportResult
import com.example.security.GeneratorConfig
import com.example.security.PasswordGenerator
import com.example.security.PasswordStrengthAnalyzer
import com.example.security.StrengthLevel
import com.example.security.VaultBackupManager
import com.example.security.VaultCryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface VaultFilter {
    data object All : VaultFilter
    data object Favorites : VaultFilter
    data class Category(val category: PasswordCategory) : VaultFilter
}

data class VaultStats(
    val totalCount: Int = 0,
    val favoritesCount: Int = 0,
    val strongCount: Int = 0,
    val weakCount: Int = 0,
    val reusedCount: Int = 0
)

class VaultViewModel(application: Application) : AndroidViewModel(application) {

    private val crypto = VaultCryptoManager()
    private val database = VaultDatabase.getInstance(application)
    private val repository = VaultRepository(
        dao = database.passwordDao(),
        groupDao = database.passwordGroupDao(),
        crypto = crypto
    )
    private val preferences = VaultPreferences(application)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow<VaultFilter>(VaultFilter.All)
    val selectedFilter: StateFlow<VaultFilter> = _selectedFilter.asStateFlow()

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()

    private val _generatorConfig = MutableStateFlow(GeneratorConfig())
    val generatorConfig: StateFlow<GeneratorConfig> = _generatorConfig.asStateFlow()

    private val _generatedPassword = MutableStateFlow(PasswordGenerator.generate(GeneratorConfig()))
    val generatedPassword: StateFlow<String> = _generatedPassword.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    val settings: StateFlow<VaultSettings> = preferences.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = VaultSettings()
        )

    val allEntries: StateFlow<List<PasswordEntry>> = repository.entries
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val groups: StateFlow<List<PasswordGroup>> = repository.groups
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val filteredEntries: StateFlow<List<PasswordEntry>> = combine(
        allEntries,
        groups,
        _searchQuery,
        _selectedFilter
    ) { entries, customGroups, query, filter ->
        val groupNameMap = customGroups.associate { it.id to it.name.lowercase() }
        val trimmed = query.trim().lowercase()
        entries.filter { entry ->
            val matchesFilter = when (filter) {
                VaultFilter.All -> true
                VaultFilter.Favorites -> entry.isFavorite
                is VaultFilter.Category -> entry.category == filter.category
            }
            val groupName = entry.groupId?.let { groupNameMap[it] }.orEmpty()
            val matchesQuery = trimmed.isEmpty() ||
                entry.title.lowercase().contains(trimmed) ||
                entry.username.lowercase().contains(trimmed) ||
                entry.websiteOrContext.lowercase().contains(trimmed) ||
                entry.category.displayName.lowercase().contains(trimmed) ||
                groupName.contains(trimmed) ||
                (entry.resolvedBrandLogo?.displayName?.lowercase()?.contains(trimmed) == true)
            matchesFilter && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val vaultStats: StateFlow<VaultStats> = allEntries
        .combine(MutableStateFlow(Unit)) { entries, _ ->
            val passwordFrequency = entries
                .filter { it.password.isNotEmpty() }
                .groupingBy { it.password }
                .eachCount()

            VaultStats(
                totalCount = entries.size,
                favoritesCount = entries.count { it.isFavorite },
                strongCount = entries.count {
                    StrengthLevel.fromScore(it.strengthScore).score >= StrengthLevel.STRONG.score
                },
                weakCount = entries.count {
                    StrengthLevel.fromScore(it.strengthScore).score <= StrengthLevel.WEAK.score
                },
                reusedCount = entries.count { (passwordFrequency[it.password] ?: 0) > 1 }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = VaultStats()
        )

    private var clipboardClearJob: Job? = null

    init {
        viewModelScope.launch {
            val initial = preferences.settingsFlow.first()
            _isLocked.value = initial.isPinEnabled
            _settingsLoaded.value = true
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateFilter(filter: VaultFilter) {
        _selectedFilter.value = filter
    }

    fun saveEntry(entry: PasswordEntry, onSaved: (() -> Unit)? = null) {
        viewModelScope.launch {
            val isNew = entry.id == 0L
            repository.saveEntry(entry)
            _snackbarMessages.tryEmit(if (isNew) "Saved to offline vault" else "Password entry updated")
            onSaved?.invoke()
        }
    }

    fun toggleFavorite(entry: PasswordEntry) {
        viewModelScope.launch {
            repository.toggleFavorite(entry.id, entry.isFavorite)
        }
    }

    fun deleteEntry(entry: PasswordEntry) {
        viewModelScope.launch {
            repository.deleteEntry(entry.id)
            _snackbarMessages.tryEmit("Removed \"${entry.title}\"")
        }
    }

    fun saveGroup(group: PasswordGroup, onSaved: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            val isNew = group.id == 0L
            val id = repository.saveGroup(group)
            _snackbarMessages.tryEmit(
                if (isNew) "Created group \"${group.name}\"" else "Updated group \"${group.name}\""
            )
            onSaved?.invoke(id)
        }
    }

    fun deleteGroup(group: PasswordGroup) {
        viewModelScope.launch {
            repository.deleteGroup(group.id)
            _snackbarMessages.tryEmit("Deleted group \"${group.name}\" (passwords kept safely)")
        }
    }

    fun assignEntriesToGroup(entryIds: List<Long>, group: PasswordGroup) {
        if (entryIds.isEmpty()) return
        viewModelScope.launch {
            repository.assignEntriesToGroup(entryIds, group.id)
            val label = if (entryIds.size == 1) "1 password" else "${entryIds.size} passwords"
            _snackbarMessages.tryEmit("Added $label to \"${group.name}\"")
        }
    }

    fun clearAllEntries() {
        viewModelScope.launch {
            repository.clearAll()
            _snackbarMessages.tryEmit("All vault entries permanently deleted")
        }
    }

    fun exportBackupToUri(uri: Uri, passphrase: String?) {
        viewModelScope.launch {
            val currentEntries = repository.entries.first()
            val currentGroups = repository.groups.first()
            if (currentEntries.isEmpty()) {
                _snackbarMessages.tryEmit("No passwords to export yet")
                return@launch
            }
            val result = runCatching {
                val json = withContext(Dispatchers.Default) {
                    VaultBackupManager.createBackupJson(currentEntries, currentGroups, passphrase)
                }
                withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("Unable to open destination file")
                }
            }
            if (result.isSuccess) {
                val count = currentEntries.size
                val label = if (count == 1) "1 password" else "$count passwords"
                val suffix = if (!passphrase.isNullOrBlank()) " (AES-256 encrypted)" else ""
                _snackbarMessages.tryEmit("Exported $label$suffix")
            } else {
                _snackbarMessages.tryEmit("Export failed. Please try another location.")
            }
        }
    }

    fun importBackupFromUri(uri: Uri, onPassphraseRequired: (String) -> Unit) {
        viewModelScope.launch {
            val rawContent = runCatching {
                withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: error("Unable to open selected file")
                }
            }.getOrNull()

            if (rawContent.isNullOrBlank()) {
                _snackbarMessages.tryEmit("Could not read selected backup file")
                return@launch
            }

            when (val parsed = withContext(Dispatchers.Default) { VaultBackupManager.parseBackupJson(rawContent) }) {
                is BackupImportResult.Success -> restoreBundle(parsed.bundle)
                is BackupImportResult.NeedsPassphrase -> onPassphraseRequired(parsed.rawContent)
                is BackupImportResult.Error -> _snackbarMessages.tryEmit(parsed.message)
            }
        }
    }

    fun decryptAndImportBackup(
        rawContent: String,
        passphrase: String,
        onResult: (errorMessage: String?) -> Unit
    ) {
        viewModelScope.launch {
            when (
                val parsed = withContext(Dispatchers.Default) {
                    VaultBackupManager.parseBackupJson(rawContent, passphrase)
                }
            ) {
                is BackupImportResult.Success -> {
                    restoreBundle(parsed.bundle)
                    onResult(null)
                }
                is BackupImportResult.NeedsPassphrase -> onResult("Please enter the backup passphrase")
                is BackupImportResult.Error -> onResult(parsed.message)
            }
        }
    }

    private suspend fun restoreBundle(bundle: BackupBundle) {
        if (bundle.entries.isEmpty() && bundle.groups.isEmpty()) {
            _snackbarMessages.tryEmit("Backup file contains no passwords")
            return
        }

        // Restore custom groups first and map normalized group name -> local ID
        val groupIdByName = repository.groups.first()
            .associate { it.name.trim().lowercase() to it.id }
            .toMutableMap()

        bundle.groups.forEach { group ->
            val key = group.name.trim().lowercase()
            if (key.isNotEmpty() && !groupIdByName.containsKey(key)) {
                val createdId = repository.saveGroup(group.copy(id = 0L))
                groupIdByName[key] = createdId
            }
        }

        val existingKeys = repository.entries.first()
            .map { Triple(it.title.lowercase(), it.username.lowercase(), it.password) }
            .toMutableSet()

        var addedCount = 0
        var skippedCount = 0
        bundle.entries.forEach { record ->
            val entry = record.entry
            val key = Triple(entry.title.lowercase(), entry.username.lowercase(), entry.password)
            if (existingKeys.add(key)) {
                val resolvedGroupId = record.groupName?.trim()?.lowercase()?.let { gKey ->
                    groupIdByName[gKey] ?: repository.saveGroup(PasswordGroup(name = record.groupName.trim())).also {
                        groupIdByName[gKey] = it
                    }
                }
                repository.saveEntry(entry.copy(id = 0L, groupId = resolvedGroupId))
                addedCount++
            } else {
                skippedCount++
            }
        }

        val message = when {
            addedCount == 0 -> "All $skippedCount passwords are already in your vault"
            skippedCount == 0 -> if (addedCount == 1) "Restored 1 password" else "Restored $addedCount passwords"
            else -> "Restored $addedCount passwords ($skippedCount already existed)"
        }
        _snackbarMessages.tryEmit(message)
    }

    fun updateGeneratorConfig(transform: (GeneratorConfig) -> GeneratorConfig) {
        val next = transform(_generatorConfig.value)
        _generatorConfig.value = next
        _generatedPassword.value = PasswordGenerator.generate(next)
    }

    fun regeneratePassword() {
        _generatedPassword.value = PasswordGenerator.generate(_generatorConfig.value)
    }

    fun quickGenerateStrongPassword(): String {
        return PasswordGenerator.generate(
            GeneratorConfig(
                length = 16,
                includeUppercase = true,
                includeLowercase = true,
                includeDigits = true,
                includeSymbols = true,
                excludeAmbiguous = true
            )
        )
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setVaultViewMode(mode: VaultViewMode) {
        viewModelScope.launch { preferences.setVaultViewMode(mode) }
    }

    fun setScreenPrivacy(enabled: Boolean) {
        viewModelScope.launch { preferences.setScreenPrivacy(enabled) }
    }

    fun setAutoClearClipboard(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoClearClipboard(enabled) }
    }

    fun setAutoLockOnBackground(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoLockOnBackground(enabled) }
    }

    fun setAutofillEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutofillEnabled(enabled) }
    }

    fun setAutofillAutoSaveEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutofillAutoSaveEnabled(enabled) }
    }

    fun setAutofillRequireBiometric(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutofillRequireBiometric(enabled) }
    }

    fun showMessage(message: String) {
        _snackbarMessages.tryEmit(message)
    }

    fun setMasterPin(pin: String) {
        viewModelScope.launch {
            val hashed = crypto.hashPin(pin)
            preferences.setPinHash(hashed)
            _snackbarMessages.tryEmit("Vault PIN protection enabled")
        }
    }

    fun removeMasterPin() {
        viewModelScope.launch {
            preferences.setPinHash(null)
            _isLocked.value = false
            _snackbarMessages.tryEmit("Vault PIN lock disabled")
        }
    }

    fun unlockWithPin(pin: String): Boolean {
        val valid = crypto.verifyPin(pin, settings.value.pinHash)
        if (valid) {
            _isLocked.value = false
        }
        return valid
    }

    fun lockVault() {
        if (settings.value.isPinEnabled) {
            _isLocked.value = true
        }
    }

    fun onAppBackgrounded() {
        val current = settings.value
        if (current.isPinEnabled && current.autoLockOnBackground) {
            _isLocked.value = true
        }
    }

    fun copyToClipboard(label: String, text: String, isSensitive: Boolean, feedbackMessage: String) {
        if (text.isEmpty()) return
        val context = getApplication<Application>()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = ClipData.newPlainText(label, text)
        if (isSensitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        clipboard.setPrimaryClip(clip)
        _snackbarMessages.tryEmit(feedbackMessage)

        if (isSensitive && settings.value.autoClearClipboard) {
            clipboardClearJob?.cancel()
            clipboardClearJob = viewModelScope.launch {
                delay(30_000L)
                val currentClipText = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
                if (currentClipText == text) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        clipboard.clearPrimaryClip()
                    } else {
                        clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
                    }
                }
            }
        }
    }

    fun analyzeStrength(password: String) = PasswordStrengthAnalyzer.analyze(password)
}
