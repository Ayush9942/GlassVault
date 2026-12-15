package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BrandLogo
import com.example.data.PasswordCategory
import com.example.data.PasswordEntry
import com.example.data.PasswordGroup
import com.example.security.PasswordStrengthAnalyzer
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.BrandLogoPickerDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.GroupEditorDialog
import com.example.ui.components.PasswordAvatar
import com.example.ui.components.PasswordStrengthBar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGlassTokens

@Composable
fun PasswordEditorScreen(
    existingEntry: PasswordEntry?,
    prefilledPassword: String?,
    prefilledGroupId: Long? = null,
    groups: List<PasswordGroup>,
    onCreateGroup: (PasswordGroup, (Long) -> Unit) -> Unit,
    onGenerateQuickPassword: () -> String,
    onSave: (PasswordEntry) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onCancel)

    var title by remember(existingEntry?.id) { mutableStateOf(existingEntry?.title.orEmpty()) }
    var category by remember(existingEntry?.id) {
        mutableStateOf(existingEntry?.category ?: PasswordCategory.LOGIN)
    }
    var brandLogoId by remember(existingEntry?.id) {
        mutableStateOf(existingEntry?.brandLogoId ?: BrandLogo.AUTO)
    }
    var selectedGroupId by remember(existingEntry?.id, prefilledGroupId) {
        mutableStateOf(existingEntry?.groupId ?: prefilledGroupId)
    }
    var username by remember(existingEntry?.id) { mutableStateOf(existingEntry?.username.orEmpty()) }
    var password by remember(existingEntry?.id, prefilledPassword) {
        mutableStateOf(existingEntry?.password ?: prefilledPassword.orEmpty())
    }
    var website by remember(existingEntry?.id) {
        mutableStateOf(existingEntry?.websiteOrContext.orEmpty())
    }
    var notes by remember(existingEntry?.id) { mutableStateOf(existingEntry?.notes.orEmpty()) }
    var isFavorite by remember(existingEntry?.id) { mutableStateOf(existingEntry?.isFavorite ?: false) }
    var showPassword by remember { mutableStateOf(prefilledPassword != null) }
    var showLogoPicker by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }
    var passwordError by remember { mutableStateOf(false) }

    val resolvedBrandLogo = remember(brandLogoId, title, website) {
        BrandLogo.resolve(brandLogoId, title, website)
    }
    val strengthReport = remember(password) { PasswordStrengthAnalyzer.analyze(password) }
    val tokens = LocalGlassTokens.current

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = tokens.borderHighlight.copy(alpha = 0.4f),
        focusedContainerColor = tokens.cardFillStart.copy(alpha = if (tokens.isDark) 0.10f else 0.55f),
        unfocusedContainerColor = tokens.cardFillEnd.copy(alpha = if (tokens.isDark) 0.06f else 0.40f)
    )

    val quickBrands = remember {
        listOf(
            BrandLogo.GOOGLE,
            BrandLogo.GMAIL,
            BrandLogo.INSTAGRAM,
            BrandLogo.YOUTUBE,
            BrandLogo.WHATSAPP,
            BrandLogo.TELEGRAM,
            BrandLogo.GITHUB,
            BrandLogo.NETFLIX
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCard(
                    shape = CircleShape,
                    onClick = onCancel,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("editor_back_button")
                ) {
                    Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (existingEntry == null) {
                        stringResource(R.string.add_password)
                    } else {
                        stringResource(R.string.edit_password)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // App Logo Quick-Picker Glass Card
                GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PasswordAvatar(
                                brandLogo = resolvedBrandLogo,
                                fallbackCategory = category,
                                size = 48.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "App Logo",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val subtitle = when {
                                    brandLogoId == BrandLogo.AUTO && resolvedBrandLogo != null ->
                                        "Auto-matched: ${resolvedBrandLogo.displayName}"
                                    brandLogoId == BrandLogo.AUTO ->
                                        "Auto-detects from title or pick below"
                                    brandLogoId == BrandLogo.NONE ->
                                        "Using ${category.displayName} icon"
                                    else ->
                                        resolvedBrandLogo?.displayName ?: "Custom"
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = { showLogoPicker = true },
                                shape = CircleShape,
                                modifier = Modifier.testTag("open_logo_picker_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Apps,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("All Logos")
                            }
                        }

                        // Popular 1-tap logo strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            quickBrands.forEach { brand ->
                                val selected = resolvedBrandLogo == brand
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(
                                            width = if (selected) 1.5.dp else 0.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                            else Color.Transparent
                                        )
                                        .clickable {
                                            brandLogoId = brand.id
                                            if (title.isBlank()) {
                                                title = brand.displayName
                                                titleError = false
                                            }
                                        }
                                        .padding(3.dp)
                                        .testTag("quick_logo_${brand.id.lowercase()}")
                                ) {
                                    BrandLogoBadge(logo = brand, size = 38.dp)
                                }
                            }
                        }
                    }
                }

                // Custom Group Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Custom Group",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedGroupId == null,
                            onClick = { selectedGroupId = null },
                            label = { Text("No Group") },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = tokens.cardFillStart,
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(
                                    alpha = if (tokens.isDark) 0.24f else 0.16f
                                ),
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        groups.forEach { group ->
                            val selected = selectedGroupId == group.id
                            FilterChip(
                                selected = selected,
                                onClick = { selectedGroupId = group.id },
                                label = { Text(group.name) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = group.icon.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = tokens.cardFillStart,
                                    selectedContainerColor = group.accentColor.copy(
                                        alpha = if (tokens.isDark) 0.26f else 0.18f
                                    ),
                                    selectedLabelColor = group.accentColor,
                                    selectedLeadingIconColor = group.accentColor
                                ),
                                modifier = Modifier.testTag("editor_group_chip_${group.id}")
                            )
                        }
                        FilterChip(
                            selected = false,
                            onClick = { showCreateGroupDialog = true },
                            label = { Text("New Group") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.CreateNewFolder,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = tokens.cardFillStart,
                                labelColor = MaterialTheme.colorScheme.primary,
                                iconColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("editor_new_group_button")
                        )
                    }
                }

                // Category selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Password Type",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PasswordCategory.entries.forEach { item ->
                            val selected = item == category
                            FilterChip(
                                selected = selected,
                                onClick = { category = item },
                                label = { Text(item.displayName) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = tokens.cardFillStart,
                                    selectedContainerColor = item.accentColor.copy(alpha = if (tokens.isDark) 0.24f else 0.18f),
                                    selectedLabelColor = item.accentColor,
                                    selectedLeadingIconColor = item.accentColor
                                )
                            )
                        }
                    }
                }

                // Core Fields Glass Card
                GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = {
                                title = it
                                titleError = false
                            },
                            label = { Text("Title *") },
                            placeholder = { Text("e.g. Google, Gmail, Home Wi-Fi, Bank Card") },
                            isError = titleError,
                            supportingText = if (titleError) {
                                { Text("Please enter a title for this password") }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_title_input")
                        )

                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text(category.usernameHint) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_username_input")
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                passwordError = false
                            },
                            label = { Text("Password / PIN *") },
                            isError = passwordError,
                            supportingText = if (passwordError) {
                                { Text("Password cannot be empty") }
                            } else null,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            visualTransformation = if (showPassword) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            password = onGenerateQuickPassword()
                                            passwordError = false
                                            showPassword = true
                                        },
                                        modifier = Modifier.testTag("editor_generate_password_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = "Generate strong password",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (showPassword) "Hide password" else "Show password"
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_password_input")
                        )

                        if (password.isNotEmpty()) {
                            PasswordStrengthBar(
                                level = strengthReport.level,
                                entropyBits = strengthReport.entropyBits,
                                tip = strengthReport.tip
                            )
                        }
                    }
                }

                // Optional Details Card
                GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        OutlinedTextField(
                            value = website,
                            onValueChange = { website = it },
                            label = { Text(category.websiteHint) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_website_input")
                        )

                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Encrypted Notes (optional)") },
                            placeholder = { Text("Security questions, recovery hints, or extra info") },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_notes_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = tokens.favoriteGold
                                )
                                Column {
                                    Text(
                                        text = "Pin to Favorites",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Keep this password at the top of your vault",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = isFavorite,
                                onCheckedChange = { isFavorite = it }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = {
                        val validTitle = title.isNotBlank()
                        val validPass = password.isNotBlank()
                        titleError = !validTitle
                        passwordError = !validPass
                        if (validTitle && validPass) {
                            onSave(
                                PasswordEntry(
                                    id = existingEntry?.id ?: 0L,
                                    title = title.trim(),
                                    category = category,
                                    username = username.trim(),
                                    password = password,
                                    websiteOrContext = website.trim(),
                                    notes = notes.trim(),
                                    isFavorite = isFavorite,
                                    createdAt = existingEntry?.createdAt ?: System.currentTimeMillis(),
                                    brandLogoId = brandLogoId,
                                    groupId = selectedGroupId,
                                    packageName = existingEntry?.packageName.orEmpty()
                                )
                            )
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_password_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (existingEntry == null) {
                            stringResource(R.string.save_password)
                        } else {
                            stringResource(R.string.update_password)
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showLogoPicker) {
        BrandLogoPickerDialog(
            selectedLogoId = brandLogoId,
            fallbackCategory = category,
            onSelectLogo = { chosenId, displayName ->
                brandLogoId = chosenId
                if (title.isBlank() && !displayName.isNullOrBlank()) {
                    title = displayName
                    titleError = false
                }
            },
            onDismiss = { showLogoPicker = false }
        )
    }

    if (showCreateGroupDialog) {
        GroupEditorDialog(
            onDismiss = { showCreateGroupDialog = false },
            onSave = { newGroup ->
                showCreateGroupDialog = false
                onCreateGroup(newGroup) { createdId ->
                    selectedGroupId = createdId
                }
            }
        )
    }
}
