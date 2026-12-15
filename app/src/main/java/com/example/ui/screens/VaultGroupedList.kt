package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PasswordEntry
import com.example.data.PasswordGroup
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDivider
import com.example.ui.components.GlassIconBadge
import com.example.ui.components.PasswordEntryAvatar

/**
 * Displays passwords organized inside user-created custom groups (expandable cards with
 * brand logo previews), plus an Ungrouped section and quick group creation/management.
 */
@Composable
fun VaultGroupedList(
    groups: List<PasswordGroup>,
    entries: List<PasswordEntry>,
    onCreateGroupClick: () -> Unit,
    onEditGroupClick: (PasswordGroup) -> Unit,
    onDeleteGroupClick: (PasswordGroup) -> Unit,
    onAddPasswordInGroup: (groupId: Long) -> Unit,
    onAddExistingInGroup: (PasswordGroup) -> Unit,
    onEntryClick: (PasswordEntry) -> Unit,
    onToggleFavorite: (PasswordEntry) -> Unit,
    onCopyPassword: (PasswordEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val entriesByGroupId = remember(entries) { entries.groupBy { it.groupId } }
    val validGroupIds = remember(groups) { groups.map { it.id }.toSet() }
    val ungroupedEntries = remember(entries, validGroupIds) {
        entries.filter { it.groupId == null || it.groupId !in validGroupIds }
    }

    // Track expanded/collapsed state per group (default expanded for quick scanning)
    val expandedMap = remember { mutableStateMapOf<Long, Boolean>() }
    var ungroupedExpanded by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 2.dp, bottom = 104.dp)
    ) {
        // Header bar to create a custom group anytime
        item(key = "groups_toolbar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (groups.isEmpty()) "Custom Groups"
                    else "${groups.size} Custom ${if (groups.size == 1) "Group" else "Groups"}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(
                    onClick = onCreateGroupClick,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("create_group_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CreateNewFolder,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Group")
                }
            }
        }

        // Friendly prompt card when user has no custom groups yet
        if (groups.isEmpty()) {
            item(key = "no_groups_hint") {
                GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        GlassIconBadge(
                            icon = Icons.Rounded.CreateNewFolder,
                            tint = MaterialTheme.colorScheme.primary,
                            contentDescription = null,
                            size = 48.dp,
                            iconSize = 24.dp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Make Your Own Password Groups",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Group passwords into folders like Work, Social, Banking, or Family for quick access.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Custom Group Cards
        items(groups, key = { "group_${it.id}" }) { group ->
            val groupEntries = entriesByGroupId[group.id].orEmpty()
            val isExpanded = expandedMap[group.id] ?: true

            CustomGroupSectionCard(
                group = group,
                entries = groupEntries,
                expanded = isExpanded,
                onToggleExpand = { expandedMap[group.id] = !isExpanded },
                onAddInsideGroup = { onAddPasswordInGroup(group.id) },
                onAddExistingToGroup = { onAddExistingInGroup(group) },
                onEditGroup = { onEditGroupClick(group) },
                onDeleteGroup = { onDeleteGroupClick(group) },
                onEntryClick = onEntryClick,
                onToggleFavorite = onToggleFavorite,
                onCopyPassword = onCopyPassword
            )
        }

        // Ungrouped Section (shown whenever any entries have no custom group)
        if (ungroupedEntries.isNotEmpty()) {
            item(key = "ungrouped_section") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassIconBadge(
                                icon = Icons.Rounded.FolderOff,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                contentDescription = "Ungrouped passwords",
                                size = 40.dp,
                                iconSize = 20.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ungrouped",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${ungroupedEntries.size} ${if (ungroupedEntries.size == 1) "password" else "passwords"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { ungroupedExpanded = !ungroupedExpanded }) {
                                Icon(
                                    imageVector = if (ungroupedExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (ungroupedExpanded) "Collapse" else "Expand",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        AnimatedVisibility(visible = ungroupedExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp)
                                    .padding(bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GlassDivider(modifier = Modifier.padding(horizontal = 4.dp))
                                ungroupedEntries.forEach { entry ->
                                    PasswordGlassCard(
                                        entry = entry,
                                        groupBadge = null,
                                        onClick = { onEntryClick(entry) },
                                        onToggleFavorite = { onToggleFavorite(entry) },
                                        onCopyPassword = { onCopyPassword(entry) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomGroupSectionCard(
    group: PasswordGroup,
    entries: List<PasswordEntry>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onAddInsideGroup: () -> Unit,
    onAddExistingToGroup: () -> Unit,
    onEditGroup: () -> Unit,
    onDeleteGroup: () -> Unit,
    onEntryClick: (PasswordEntry) -> Unit,
    onToggleFavorite: (PasswordEntry) -> Unit,
    onCopyPassword: (PasswordEntry) -> Unit
) {
    var addMenuExpanded by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_group_card_${group.id}"),
        shape = RoundedCornerShape(22.dp),
        accentTint = group.accentColor
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Group Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconBadge(
                    icon = group.icon.icon,
                    tint = group.accentColor,
                    contentDescription = group.name,
                    size = 42.dp,
                    iconSize = 21.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (entries.isEmpty()) "No passwords yet"
                        else "${entries.size} ${if (entries.size == 1) "password" else "passwords"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Mini app logo preview when collapsed
                if (!expanded && entries.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        entries.take(3).forEach { entry ->
                            PasswordEntryAvatar(entry = entry, size = 24.dp)
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = { addMenuExpanded = true },
                        modifier = Modifier.testTag("add_in_group_${group.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add password to ${group.name}",
                            tint = group.accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = addMenuExpanded,
                        onDismissRequest = { addMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Add Existing Passwords") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                    contentDescription = null,
                                    tint = group.accentColor
                                )
                            },
                            onClick = {
                                addMenuExpanded = false
                                onAddExistingToGroup()
                            },
                            modifier = Modifier.testTag("add_existing_to_group_${group.id}")
                        )
                        DropdownMenuItem(
                            text = { Text("Create New Password") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                addMenuExpanded = false
                                onAddInsideGroup()
                            },
                            modifier = Modifier.testTag("create_new_in_group_${group.id}")
                        )
                    }
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Group options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit Group") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEditGroup()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Group") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteGroup()
                            }
                        )
                    }
                }

                IconButton(onClick = onToggleExpand) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse ${group.name}" else "Expand ${group.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                        .padding(bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassDivider(modifier = Modifier.padding(horizontal = 4.dp))
                    if (entries.isEmpty()) {
                        Text(
                            text = "Tap + to add a password to \"${group.name}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    } else {
                        entries.forEach { entry ->
                            PasswordGlassCard(
                                entry = entry,
                                groupBadge = null,
                                onClick = { onEntryClick(entry) },
                                onToggleFavorite = { onToggleFavorite(entry) },
                                onCopyPassword = { onCopyPassword(entry) }
                            )
                        }
                    }
                }
            }
        }
    }
}
