package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.PasswordEntry
import com.example.ui.components.GlassAuroraBackground
import com.example.ui.screens.GeneratorScreen
import com.example.ui.screens.PasswordEditorScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.LocalGlassTokens
import kotlinx.coroutines.launch

private enum class VaultTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    VAULT("vault", R.string.nav_vault, Icons.Rounded.Lock, Icons.Outlined.Lock),
    GENERATOR("generator", R.string.nav_generator, Icons.Rounded.Key, Icons.Outlined.Key),
    SETTINGS("settings", R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
}

private sealed interface EditorState {
    data object Closed : EditorState
    data class Open(
        val existing: PasswordEntry? = null,
        val prefilledPassword: String? = null
    ) : EditorState
}

@Composable
fun GlassVaultApp(
    viewModel: VaultViewModel,
    modifier: Modifier = Modifier
) {
    val entries by viewModel.filteredEntries.collectAsStateWithLifecycle()
    val allEntries by viewModel.allEntries.collectAsStateWithLifecycle()
    val stats by viewModel.vaultStats.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
    val settingsLoaded by viewModel.settingsLoaded.collectAsStateWithLifecycle()
    val generatorConfig by viewModel.generatorConfig.collectAsStateWithLifecycle()
    val generatedPassword by viewModel.generatedPassword.collectAsStateWithLifecycle()

    val pagerState = rememberPagerState(
        initialPage = VaultTab.VAULT.ordinal,
        pageCount = { VaultTab.entries.size }
    )
    val coroutineScope = rememberCoroutineScope()
    val currentTab = VaultTab.entries[pagerState.currentPage]
    var editorState by remember { mutableStateOf<EditorState>(EditorState.Closed) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    GlassAuroraBackground(modifier = modifier) {
        if (!settingsLoaded) {
            Box(modifier = Modifier.fillMaxSize())
        } else if (isLocked && settings.isPinEnabled) {
            PinLockScreen(
                onVerifyPin = { pin -> viewModel.unlockWithPin(pin) }
            )
        } else if (editorState is EditorState.Open) {
            val openState = editorState as EditorState.Open
            PasswordEditorScreen(
                existingEntry = openState.existing,
                prefilledPassword = openState.prefilledPassword,
                onGenerateQuickPassword = { viewModel.quickGenerateStrongPassword() },
                onSave = { entry ->
                    viewModel.saveEntry(entry) {
                        editorState = EditorState.Closed
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(VaultTab.VAULT.ordinal)
                        }
                    }
                },
                onCancel = { editorState = EditorState.Closed }
            )
        } else {
            val tokens = LocalGlassTokens.current
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 640.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (useNavRail) {
                        GlassNavigationRail(
                            currentTab = currentTab,
                            onSelectTab = { tab ->
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(tab.ordinal)
                                }
                            }
                        )
                    }

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        snackbarHost = {
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier.navigationBarsPadding()
                            )
                        },
                        floatingActionButton = {
                            AnimatedVisibility(
                                visible = currentTab == VaultTab.VAULT,
                                enter = scaleIn() + fadeIn(),
                                exit = scaleOut() + fadeOut()
                            ) {
                                ExtendedFloatingActionButton(
                                    onClick = { editorState = EditorState.Open() },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null
                                        )
                                    },
                                    text = { Text(stringResource(R.string.add_password)) },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier.testTag("add_password_fab")
                                )
                            }
                        },
                        bottomBar = {
                            if (!useNavRail) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    NavigationBar(
                                        containerColor = tokens.navBarFill,
                                        tonalElevation = 0.dp,
                                        windowInsets = WindowInsets(0, 0, 0, 0),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(26.dp))
                                            .border(
                                                BorderStroke(1.dp, tokens.borderHighlight.copy(alpha = 0.45f)),
                                                RoundedCornerShape(26.dp)
                                            )
                                    ) {
                                        VaultTab.entries.forEach { tab ->
                                            val selected = currentTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = {
                                                    coroutineScope.launch {
                                                        pagerState.animateScrollToPage(tab.ordinal)
                                                    }
                                                },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = stringResource(tab.labelRes)
                                                    )
                                                },
                                                label = { Text(stringResource(tab.labelRes)) },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                                    indicatorColor = tokens.navIndicatorFill,
                                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                ),
                                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        HorizontalPager(
                            state = pagerState,
                            beyondViewportPageCount = 1,
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .padding(innerPadding)
                                .testTag("main_tab_pager")
                        ) { page ->
                            when (VaultTab.entries[page]) {
                                VaultTab.VAULT -> VaultScreen(
                                    entries = entries,
                                    allEntriesCount = allEntries.size,
                                    stats = stats,
                                    searchQuery = searchQuery,
                                    selectedFilter = selectedFilter,
                                    isPinEnabled = settings.isPinEnabled,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onFilterChange = viewModel::updateFilter,
                                    onAddClick = { editorState = EditorState.Open() },
                                    onEditClick = { entry ->
                                        editorState = EditorState.Open(existing = entry)
                                    },
                                    onDeleteEntry = viewModel::deleteEntry,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onCopyPassword = { entry ->
                                        viewModel.copyToClipboard(
                                            label = entry.title,
                                            text = entry.password,
                                            isSensitive = true,
                                            feedbackMessage = "Password copied for ${entry.title}"
                                        )
                                    },
                                    onCopyUsername = { entry ->
                                        viewModel.copyToClipboard(
                                            label = "${entry.title} username",
                                            text = entry.username,
                                            isSensitive = false,
                                            feedbackMessage = "Username copied"
                                        )
                                    },
                                    onCopyNotes = { entry ->
                                        viewModel.copyToClipboard(
                                            label = "${entry.title} notes",
                                            text = entry.notes,
                                            isSensitive = true,
                                            feedbackMessage = "Notes copied"
                                        )
                                    },
                                    onLockVault = viewModel::lockVault
                                )

                                VaultTab.GENERATOR -> GeneratorScreen(
                                    config = generatorConfig,
                                    generatedPassword = generatedPassword,
                                    onConfigChange = viewModel::updateGeneratorConfig,
                                    onRegenerate = viewModel::regeneratePassword,
                                    onCopyPassword = { secret ->
                                        viewModel.copyToClipboard(
                                            label = "Generated password",
                                            text = secret,
                                            isSensitive = true,
                                            feedbackMessage = "Generated password copied"
                                        )
                                    },
                                    onSaveToVault = { secret ->
                                        editorState = EditorState.Open(prefilledPassword = secret)
                                    }
                                )

                                VaultTab.SETTINGS -> SettingsScreen(
                                    settings = settings,
                                    stats = stats,
                                    onThemeModeChange = viewModel::setThemeMode,
                                    onSetPin = viewModel::setMasterPin,
                                    onRemovePin = viewModel::removeMasterPin,
                                    onAutoLockChange = viewModel::setAutoLockOnBackground,
                                    onAutoClearClipboardChange = viewModel::setAutoClearClipboard,
                                    onScreenPrivacyChange = viewModel::setScreenPrivacy,
                                    onCopyContact = { label, value ->
                                        viewModel.copyToClipboard(
                                            label = label,
                                            text = value,
                                            isSensitive = false,
                                            feedbackMessage = "$label copied: $value"
                                        )
                                    },
                                    onClearAllVault = viewModel::clearAllEntries
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassNavigationRail(
    currentTab: VaultTab,
    onSelectTab: (VaultTab) -> Unit
) {
    val tokens = LocalGlassTokens.current
    NavigationRail(
        containerColor = tokens.navBarFill,
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 10.dp, top = 12.dp, bottom = 12.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(tokens.navBarFill)
            .border(
                BorderStroke(1.dp, tokens.borderHighlight.copy(alpha = 0.4f)),
                RoundedCornerShape(24.dp)
            )
    ) {
        VaultTab.entries.forEach { tab ->
            val selected = currentTab == tab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = stringResource(tab.labelRes)
                    )
                },
                label = { Text(stringResource(tab.labelRes)) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = tokens.navIndicatorFill,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("rail_tab_${tab.route}")
            )
        }
    }
}
