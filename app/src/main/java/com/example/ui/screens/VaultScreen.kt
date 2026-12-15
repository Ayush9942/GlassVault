package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PasswordCategory
import com.example.data.PasswordEntry
import com.example.data.PasswordGroup
import com.example.data.VaultViewMode
import com.example.security.PasswordStrengthAnalyzer
import com.example.security.StrengthLevel
import com.example.ui.VaultFilter
import com.example.ui.VaultStats
import com.example.ui.components.AddExistingToGroupDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDivider
import com.example.ui.components.GlassIconBadge
import com.example.ui.components.GlassStatusPill
import com.example.ui.components.GroupEditorDialog
import com.example.ui.components.PasswordEntryAvatar
import com.example.ui.components.PasswordStrengthBar
import com.example.ui.components.StyledPasswordText
import com.example.ui.components.color
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGlassTokens
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultScreen(
    entries: List<PasswordEntry>,
    allEntries: List<PasswordEntry>,
    groups: List<PasswordGroup>,
    allEntriesCount: Int,
    stats: VaultStats,
    searchQuery: String,
    selectedFilter: VaultFilter,
    viewMode: VaultViewMode,
    isPinEnabled: Boolean,
    onSearchChange: (String) -> Unit,
    onFilterChange: (VaultFilter) -> Unit,
    onViewModeChange: (VaultViewMode) -> Unit,
    onAddClick: (prefilledGroupId: Long?) -> Unit,
    onEditClick: (PasswordEntry) -> Unit,
    onDeleteEntry: (PasswordEntry) -> Unit,
    onToggleFavorite: (PasswordEntry) -> Unit,
    onSaveGroup: (PasswordGroup) -> Unit,
    onDeleteGroup: (PasswordGroup) -> Unit,
    onAssignEntriesToGroup: (List<Long>, PasswordGroup) -> Unit,
    onCopyPassword: (PasswordEntry) -> Unit,
    onCopyUsername: (PasswordEntry) -> Unit,
    onCopyNotes: (PasswordEntry) -> Unit,
    onLockVault: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedEntry by remember { mutableStateOf<PasswordEntry?>(null) }
    var entryPendingDelete by remember { mutableStateOf<PasswordEntry?>(null) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var groupBeingEdited by remember { mutableStateOf<PasswordGroup?>(null) }
    var groupPendingDelete by remember { mutableStateOf<PasswordGroup?>(null) }
    var groupForAddExisting by remember { mutableStateOf<PasswordGroup?>(null) }

    val groupById = remember(groups) { groups.associateBy { it.id } }

    // Keep detail sheet synchronized with latest favorite / edit updates
    val liveSelectedEntry = remember(selectedEntry, entries) {
        selectedEntry?.let { sel -> entries.firstOrNull { it.id == sel.id } ?: sel }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Top Glass Header
            VaultHeader(
                totalCount = stats.totalCount,
                isPinEnabled = isPinEnabled,
                onLockVault = onLockVault
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Search Bar + View Mode Switcher Row (List vs Groups)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassSearchBar(
                    query = searchQuery,
                    onQueryChange = onSearchChange,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("vault_search_input")
                )
                VaultViewModeToggle(
                    viewMode = viewMode,
                    onViewModeChange = onViewModeChange
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // M3 Category & Favorites Filter Row
            CategoryFilterStrip(
                selectedFilter = selectedFilter,
                favoritesCount = stats.favoritesCount,
                onFilterChange = onFilterChange
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Vault Content: Groups Mode or Normal Flat List Mode
            if (viewMode == VaultViewMode.GROUPED) {
                if (allEntriesCount > 0 && entries.isEmpty() && searchQuery.isNotBlank()) {
                    EmptySearchState(
                        onReset = {
                            onSearchChange("")
                            onFilterChange(VaultFilter.All)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                } else {
                    VaultGroupedList(
                        groups = groups,
                        entries = entries,
                        onCreateGroupClick = { showCreateGroupDialog = true },
                        onEditGroupClick = { groupBeingEdited = it },
                        onDeleteGroupClick = { groupPendingDelete = it },
                        onAddPasswordInGroup = { gid -> onAddClick(gid) },
                        onAddExistingInGroup = { group -> groupForAddExisting = group },
                        onEntryClick = { selectedEntry = it },
                        onToggleFavorite = onToggleFavorite,
                        onCopyPassword = onCopyPassword,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else if (allEntriesCount == 0) {
                EmptyVaultState(
                    onAddClick = { onAddClick(null) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else if (entries.isEmpty()) {
                EmptySearchState(
                    onReset = {
                        onSearchChange("")
                        onFilterChange(VaultFilter.All)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 2.dp, bottom = 104.dp)
                ) {
                    items(entries, key = { it.id }) { entry ->
                        PasswordGlassCard(
                            entry = entry,
                            groupBadge = entry.groupId?.let { groupById[it] },
                            onClick = { selectedEntry = entry },
                            onToggleFavorite = { onToggleFavorite(entry) },
                            onCopyPassword = { onCopyPassword(entry) }
                        )
                    }
                }
            }
        }
    }

    // Frosted Detail Modal Sheet
    if (liveSelectedEntry != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedEntry = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            PasswordDetailSheetContent(
                entry = liveSelectedEntry,
                group = liveSelectedEntry.groupId?.let { groupById[it] },
                onToggleFavorite = { onToggleFavorite(liveSelectedEntry) },
                onCopyUsername = { onCopyUsername(liveSelectedEntry) },
                onCopyPassword = { onCopyPassword(liveSelectedEntry) },
                onCopyNotes = { onCopyNotes(liveSelectedEntry) },
                onEdit = {
                    val target = liveSelectedEntry
                    selectedEntry = null
                    onEditClick(target)
                },
                onDelete = {
                    entryPendingDelete = liveSelectedEntry
                }
            )
        }
    }

    // Delete Password Confirmation Dialog
    if (entryPendingDelete != null) {
        val target = entryPendingDelete!!
        AlertDialog(
            onDismissRequest = { entryPendingDelete = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text(text = "Delete \"${target.title}\"?") },
            text = {
                Text(
                    text = "This encrypted password will be permanently erased from this device and cannot be recovered."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEntry(target)
                        entryPendingDelete = null
                        selectedEntry = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_button")
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { entryPendingDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // Create / Edit Custom Group Dialog
    if (showCreateGroupDialog || groupBeingEdited != null) {
        GroupEditorDialog(
            existingGroup = groupBeingEdited,
            onDismiss = {
                showCreateGroupDialog = false
                groupBeingEdited = null
            },
            onSave = { group ->
                onSaveGroup(group)
                showCreateGroupDialog = false
                groupBeingEdited = null
            }
        )
    }

    // Delete Custom Group Confirmation Dialog
    if (groupPendingDelete != null) {
        val targetGroup = groupPendingDelete!!
        AlertDialog(
            onDismissRequest = { groupPendingDelete = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Delete group \"${targetGroup.name}\"?") },
            text = {
                Text("Passwords inside this group will stay safely saved in your vault under Ungrouped.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteGroup(targetGroup)
                        groupPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Delete Group")
                }
            },
            dismissButton = {
                TextButton(onClick = { groupPendingDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // Add Existing Saved Passwords to Custom Group Dialog
    if (groupForAddExisting != null) {
        val targetGroup = groupForAddExisting!!
        AddExistingToGroupDialog(
            targetGroup = targetGroup,
            allEntries = allEntries,
            groupsById = groupById,
            onConfirm = { chosenIds ->
                onAssignEntriesToGroup(chosenIds, targetGroup)
                groupForAddExisting = null
            },
            onDismiss = { groupForAddExisting = null }
        )
    }
}

@Composable
private fun VaultViewModeToggle(
    viewMode: VaultViewMode,
    onViewModeChange: (VaultViewMode) -> Unit
) {
    val tokens = LocalGlassTokens.current
    GlassCard(shape = RoundedCornerShape(18.dp)) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                Triple(VaultViewMode.LIST, Icons.AutoMirrored.Rounded.ViewList, "All passwords"),
                Triple(VaultViewMode.GROUPED, Icons.Rounded.Folder, "Custom groups")
            ).forEach { (mode, icon, desc) ->
                val selected = viewMode == mode
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary.copy(
                                alpha = if (tokens.isDark) 0.24f else 0.16f
                            )
                            else Color.Transparent
                        )
                        .clickable { onViewModeChange(mode) }
                        .testTag("view_mode_${mode.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = desc,
                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VaultHeader(
    totalCount: Int,
    isPinEnabled: Boolean,
    onLockVault: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                GlassStatusPill(
                    text = "Offline · AES-256",
                    icon = Icons.Rounded.Shield,
                    tint = MaterialTheme.colorScheme.tertiary
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (totalCount == 1) "1 encrypted password on device"
                else "$totalCount encrypted passwords on device",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (isPinEnabled) {
            GlassCard(
                shape = CircleShape,
                onClick = onLockVault,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("lock_vault_button")
            ) {
                Box(
                    modifier = Modifier.size(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = stringResource(R.string.lock_vault),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search vault",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            AnimatedVisibility(visible = query.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterStrip(
    selectedFilter: VaultFilter,
    favoritesCount: Int,
    onFilterChange: (VaultFilter) -> Unit
) {
    val tokens = LocalGlassTokens.current
    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = tokens.cardFillStart,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = if (tokens.isDark) 0.24f else 0.16f),
        selectedLabelColor = MaterialTheme.colorScheme.primary,
        selectedLeadingIconColor = MaterialTheme.colorScheme.primary
    )
    val chipBorder = FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = false,
        borderColor = tokens.borderSubtle,
        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedFilter is VaultFilter.All,
            onClick = { onFilterChange(VaultFilter.All) },
            label = { Text("All") },
            colors = chipColors,
            border = chipBorder,
            shape = CircleShape
        )
        FilterChip(
            selected = selectedFilter is VaultFilter.Favorites,
            onClick = { onFilterChange(VaultFilter.Favorites) },
            label = { Text(if (favoritesCount > 0) "Favorites ($favoritesCount)" else "Favorites") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            colors = chipColors,
            border = chipBorder,
            shape = CircleShape
        )
        PasswordCategory.entries.forEach { category ->
            FilterChip(
                selected = selectedFilter == VaultFilter.Category(category),
                onClick = { onFilterChange(VaultFilter.Category(category)) },
                label = { Text(category.displayName) },
                leadingIcon = {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = chipColors,
                border = chipBorder,
                shape = CircleShape
            )
        }
    }
}

@Composable
internal fun PasswordGlassCard(
    entry: PasswordEntry,
    groupBadge: PasswordGroup?,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCopyPassword: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val strength = StrengthLevel.fromScore(entry.strengthScore)

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("password_card_${entry.id}"),
        shape = RoundedCornerShape(20.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PasswordEntryAvatar(entry = entry, size = 44.dp)

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(strength.color())
                    )
                }

                val subtitle = entry.username.ifBlank {
                    entry.websiteOrContext.ifBlank { entry.category.displayName }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "••••••••••••",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        letterSpacing = 1.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                    )
                    if (groupBadge != null) {
                        Text(
                            text = groupBadge.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = groupBadge.accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(groupBadge.accentColor.copy(alpha = 0.14f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("favorite_button_${entry.id}")
            ) {
                Icon(
                    imageVector = if (entry.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (entry.isFavorite) "Remove favorite" else "Mark favorite",
                    tint = if (entry.isFavorite) tokens.favoriteGold else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onCopyPassword,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("quick_copy_button_${entry.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy password for ${entry.title}",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun PasswordDetailSheetContent(
    entry: PasswordEntry,
    group: PasswordGroup?,
    onToggleFavorite: () -> Unit,
    onCopyUsername: () -> Unit,
    onCopyPassword: () -> Unit,
    onCopyNotes: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var passwordVisible by remember(entry.id) { mutableStateOf(false) }
    val report = remember(entry.password) { PasswordStrengthAnalyzer.analyze(entry.password) }
    val tokens = LocalGlassTokens.current
    val formattedDate = remember(entry.updatedAt) {
        DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(entry.updatedAt))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header row with Brand Logo / Category Avatar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PasswordEntryAvatar(entry = entry, size = 52.dp)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassStatusPill(
                        text = entry.category.displayName,
                        tint = entry.category.accentColor
                    )
                    if (group != null) {
                        GlassStatusPill(
                            text = group.name,
                            icon = group.icon.icon,
                            tint = group.accentColor
                        )
                    }
                }
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (entry.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                    contentDescription = "Toggle favorite",
                    tint = if (entry.isFavorite) tokens.favoriteGold else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Username / Identifier Block
        if (entry.username.isNotBlank()) {
            GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.category.usernameHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = entry.username,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = onCopyUsername) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy username",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Password Block
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            accentTint = MaterialTheme.colorScheme.primary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Password / Secret",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        if (passwordVisible) {
                            StyledPasswordText(
                                password = entry.password,
                                fontSize = 17.sp
                            )
                        } else {
                            Text(
                                text = "•".repeat(entry.password.length.coerceIn(8, 20)),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 17.sp,
                                letterSpacing = 2.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    IconButton(
                        onClick = { passwordVisible = !passwordVisible },
                        modifier = Modifier.testTag("toggle_password_visibility")
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (passwordVisible) "Hide password" else "Reveal password",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onCopyPassword,
                        modifier = Modifier.testTag("detail_copy_password")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy password",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                GlassDivider()
                Spacer(modifier = Modifier.height(10.dp))

                PasswordStrengthBar(
                    level = report.level,
                    entropyBits = report.entropyBits,
                    tip = report.tip
                )
            }
        }

        // Website / Context & Encrypted Notes
        if (entry.websiteOrContext.isNotBlank() || entry.notes.isNotBlank()) {
            GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (entry.websiteOrContext.isNotBlank()) {
                        Column {
                            Text(
                                text = "Website / Context",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = entry.websiteOrContext,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    if (entry.websiteOrContext.isNotBlank() && entry.notes.isNotBlank()) {
                        GlassDivider()
                    }
                    if (entry.notes.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Encrypted Notes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = entry.notes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(onClick = onCopyNotes) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy notes",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = "Last updated $formattedDate · Stored offline on device",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onDelete,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("detail_delete_button"),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.delete))
            }

            Button(
                onClick = onEdit,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("detail_edit_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Edit")
            }
        }
    }
}

@Composable
private fun EmptyVaultState(
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(bottom = 84.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlassIconBadge(
                    icon = Icons.Rounded.Lock,
                    tint = MaterialTheme.colorScheme.primary,
                    contentDescription = "Offline encrypted vault",
                    size = 64.dp,
                    iconSize = 30.dp
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = stringResource(R.string.empty_vault_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.empty_vault_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(22.dp))
                Button(
                    onClick = onAddClick,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("empty_add_password_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Store Your First Password")
                }
            }
        }
    }
}

@Composable
private fun EmptySearchState(
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(bottom = 84.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(38.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.empty_search_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.empty_search_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                FilledTonalButton(onClick = onReset, shape = CircleShape) {
                    Text("Clear Search & Filters")
                }
            }
        }
    }
}
