package com.pixelguard.applock.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.annotation.DrawableRes
import com.pixelguard.applock.ui.theme.PixelExpressiveShapes
import com.pixelguard.applock.ui.theme.PixelGuardIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.material3.nonInteractiveScrollbar
import com.pixelguard.applock.data.model.isPinOnly
import com.pixelguard.applock.data.model.isNotificationMasked
import com.pixelguard.applock.data.model.getUserCustomTags
import com.pixelguard.applock.data.model.isCustomized
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.pixelguard.applock.R
import com.pixelguard.applock.data.model.AppCategory
import com.pixelguard.applock.data.model.AppItem
import com.pixelguard.applock.data.model.AppSortOrder
import com.pixelguard.applock.data.model.LockType
import com.pixelguard.applock.ui.theme.semanticColors
import com.pixelguard.applock.ui.common.HapticManager
import kotlinx.coroutines.launch
import org.json.JSONObject

@DrawableRes
private fun AppCategory.iconRes(filled: Boolean = false): Int = when (this) {
    AppCategory.FINANCIAL -> if (filled) PixelGuardIcons.Drawables.AccountBalanceFilled else PixelGuardIcons.Drawables.AccountBalance
    AppCategory.SOCIAL -> if (filled) PixelGuardIcons.Drawables.ChatBubbleFilled else PixelGuardIcons.Drawables.ChatBubble
    AppCategory.SENSITIVE -> if (filled) PixelGuardIcons.Drawables.PhotoLibraryFilled else PixelGuardIcons.Drawables.PhotoLibrary
    AppCategory.SYSTEM -> if (filled) PixelGuardIcons.Drawables.SettingsFilled else PixelGuardIcons.Drawables.Settings
    AppCategory.OTHER -> PixelGuardIcons.Drawables.Apps
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onNavigateToSettings: () -> Unit,
    onNavigateToIntruders: () -> Unit,
    onNavigateToPermissions: () -> Unit
) {
    val apps by viewModel.filteredApps.collectAsState()
    val allApps by viewModel.installedApps.collectAsState()
    val query by viewModel.searchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val selectedTag by viewModel.selectedTag.collectAsState()
    val isOnlyLocked by viewModel.isOnlyLockedFilterActive.collectAsState()
    val isOnlyCustomized by viewModel.isOnlyCustomizedFilterActive.collectAsState()
    val permissionStatus by viewModel.permissionStatus.collectAsState()
    val intruders by viewModel.intruderRecords.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val context = LocalContext.current
    val hapticManager = remember(context) { HapticManager(context) }
    var selectedAppForProfile by remember { mutableStateOf<AppItem?>(null) }
    var showCreateTagDialog by remember { mutableStateOf(false) }
    var tagToDelete by remember { mutableStateOf<String?>(null) }
    val userTags = remember(prefs.userCustomTagsJson) { prefs.getUserCustomTags() }
    val systemAnimationsEnabled = remember(context) {
        try {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f
            ) != 0f
        } catch (_: Exception) {
            true
        }
    }
    val effectiveAnimations = prefs.isAnimationsEnabled && systemAnimationsEnabled

    val lockedCount = allApps.count { it.isLocked }
    val customizedCount = remember(allApps, prefs) { allApps.count { prefs.isCustomized(it.packageName) } }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val listState = rememberLazyListState()
    var fabMenuExpanded by remember { mutableStateOf(false) }
    BackHandler(enabled = fabMenuExpanded) {
        fabMenuExpanded = false
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    Box(
                        modifier = Modifier
                            .padding(start = 12.dp)
                            .size(36.dp)
                            .clip(PixelExpressiveShapes.securityCrestShape())
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = PixelGuardIcons.Filled.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLargeEmphasized
                    )
                },
                subtitle = {
                    Text(
                        text = if (lockedCount > 0) "$lockedCount apps protected" else "No apps locked",
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                actions = {
                    BadgedBox(
                        badge = {
                            if (intruders.isNotEmpty()) {
                                Badge(containerColor = MaterialTheme.colorScheme.error) {
                                    Text(intruders.size.toString())
                                }
                            }
                        }
                    ) {
                        IconButton(
                            onClick = onNavigateToIntruders,
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                painter = PixelGuardIcons.Filled.Shield,
                                contentDescription = stringResource(R.string.intruders_title)
                            )
                        }
                    }

                    IconButton(
                        onClick = onNavigateToSettings,
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(
                            painter = PixelGuardIcons.Outlined.Settings,
                            contentDescription = stringResource(R.string.settings_title)
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButtonMenu(
                expanded = fabMenuExpanded,
                button = {
                    ToggleFloatingActionButton(
                        checked = fabMenuExpanded,
                        onCheckedChange = {
                            hapticManager.tapClick(prefs.isHapticsEnabled)
                            fabMenuExpanded = it
                        }
                    ) {
                        Icon(
                            painter = if (checkedProgress > 0.5f) PixelGuardIcons.Outlined.Close else PixelGuardIcons.Outlined.Tune,
                            contentDescription = "Quick Actions"
                        )
                    }
                }
            ) {
                FloatingActionButtonMenuItem(
                    onClick = {
                        fabMenuExpanded = false
                        hapticManager.tapClick(prefs.isHapticsEnabled)
                        showCreateTagDialog = true
                    },
                    text = { Text("Create Custom Tag") },
                    icon = { Icon(painter = PixelGuardIcons.Filled.Label, contentDescription = null) }
                )
                if (lockedCount < allApps.size) {
                    FloatingActionButtonMenuItem(
                        onClick = {
                            fabMenuExpanded = false
                            hapticManager.tapClick(prefs.isHapticsEnabled)
                            viewModel.protectAllSensitiveApps()
                        },
                        text = { Text("Shield Financial & Social") },
                        icon = { Icon(painter = PixelGuardIcons.Filled.Shield, contentDescription = null) }
                    )
                }
                FloatingActionButtonMenuItem(
                    onClick = {
                        fabMenuExpanded = false
                        onNavigateToSettings()
                    },
                    text = { Text("Security Preferences") },
                    icon = { Icon(painter = PixelGuardIcons.Filled.Settings, contentDescription = null) }
                )
            }
        }
    ) { innerPadding ->
        val graceMap = remember(prefs.appGracePeriodsJson) {
            try {
                val json = JSONObject(prefs.appGracePeriodsJson)
                val map = mutableMapOf<String, Int>()
                val keys = json.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    map[k] = json.getInt(k)
                }
                map
            } catch (_: Exception) {
                emptyMap()
            }
        }
        val scrollIndicatorState = listState.scrollIndicatorState

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .let { base ->
                    if (scrollIndicatorState != null) {
                        base.nonInteractiveScrollbar(
                            state = scrollIndicatorState,
                            orientation = Orientation.Vertical
                        )
                    } else {
                        base
                    }
                },
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            // Permission Banner (if not fully granted)
            if (!permissionStatus.isAllGranted) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clickable { onNavigateToPermissions() },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        shape = MaterialTheme.shapes.largeIncreased
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = PixelGuardIcons.Filled.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Setup Required for Android 17",
                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = "Tap to grant Accessibility and Overlay permissions to activate locking.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }

            // Hero Security Health Gauge Section
            item {
                SecurityHealthGaugeCard(
                    allApps = allApps,
                    lockedCount = lockedCount,
                    isAnimationsEnabled = effectiveAnimations,
                    onProtectSensitive = {
                        hapticManager.tapClick(prefs.isHapticsEnabled)
                        viewModel.protectAllSensitiveApps()
                    },
                    onUnlockAll = {
                        hapticManager.tapClick(prefs.isHapticsEnabled)
                        viewModel.unlockAllApps()
                    }
                )
            }

            // Search Bar with Integrated Sort Menu
            item {
                var sortMenuExpanded by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val searchBarState = rememberSearchBarState()
                    val searchFieldState = rememberTextFieldState(initialText = query)
                    LaunchedEffect(query) {
                        if (query != searchFieldState.text.toString()) {
                            searchFieldState.setTextAndPlaceCursorAtEnd(query)
                        }
                    }

                    SearchBarDefaults.InputField(
                        textFieldState = searchFieldState,
                        searchBarState = searchBarState,
                        onSearch = {},
                        modifier = Modifier.weight(1f),
                        inputTransformation = {
                            val updated = asCharSequence().toString()
                            if (updated != query) {
                                viewModel.onSearchQueryChanged(updated)
                            }
                        },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.main_search_hint),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = {
                            Icon(painter = PixelGuardIcons.Outlined.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (searchFieldState.text.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        searchFieldState.clearText()
                                        viewModel.onSearchQueryChanged("")
                                    },
                                    shapes = IconButtonDefaults.shapes()
                                ) {
                                    Icon(painter = PixelGuardIcons.Outlined.Close, contentDescription = stringResource(R.string.common_clear))
                                }
                            }
                        },
                        colors = SearchBarDefaults.inputFieldColors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // Sort By Expressive MenuPopup
                    Box {
                        val sortLabel = when (prefs.appSortOrder) {
                            AppSortOrder.NAME_ASC -> stringResource(R.string.main_sort_name_asc)
                            AppSortOrder.LOCKED_FIRST -> stringResource(R.string.main_sort_locked_first)
                            AppSortOrder.CATEGORY -> stringResource(R.string.main_sort_category)
                        }

                        AssistChip(
                            onClick = {
                                hapticManager.tapClick(prefs.isHapticsEnabled)
                                sortMenuExpanded = true
                            },
                            modifier = Modifier.widthIn(max = 172.dp),
                            label = {
                                Text(
                                    text = "${stringResource(R.string.main_sort_by)}: $sortLabel",
                                    style = MaterialTheme.typography.labelMediumEmphasized,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    painter = PixelGuardIcons.Outlined.Sort,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    painter = PixelGuardIcons.Outlined.ArrowDropDown,
                                    contentDescription = "Change Sort Order",
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            shape = MaterialTheme.shapes.medium
                        )

                        val sortOptions = listOf(
                            AppSortOrder.NAME_ASC to R.string.main_sort_name_asc,
                            AppSortOrder.LOCKED_FIRST to R.string.main_sort_locked_first,
                            AppSortOrder.CATEGORY to R.string.main_sort_category
                        )

                        DropdownMenuPopup(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            DropdownMenuGroup(shapes = MenuDefaults.groupShape(0, 1)) {
                                sortOptions.forEachIndexed { idx, (order, labelRes) ->
                                    val selected = prefs.appSortOrder == order
                                    SelectableDropdownMenuItem(
                                        selected = selected,
                                        onClick = {
                                            hapticManager.tapClick(prefs.isHapticsEnabled)
                                            viewModel.setSortOrder(order)
                                            sortMenuExpanded = false
                                        },
                                        text = { Text(stringResource(labelRes)) },
                                        shapes = MenuDefaults.itemShape(idx, sortOptions.size),
                                        leadingIcon = {
                                            if (selected) {
                                                Icon(
                                                    painter = PixelGuardIcons.Outlined.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            } else {
                                                Spacer(modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Category Filter Chips with Pinned "Locked Only" Filter Chip
            item {
                val categoryCounts = remember(allApps) { allApps.groupingBy { it.category }.eachCount() }
                LazyRow(
                    modifier = Modifier
                        .testTag("filter_chips_row")
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = isOnlyLocked,
                            onClick = {
                                hapticManager.tapClick(prefs.isHapticsEnabled)
                                viewModel.toggleOnlyLockedFilter()
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.main_filter_locked_only, lockedCount),
                                    style = if (isOnlyLocked) MaterialTheme.typography.labelLargeEmphasized else MaterialTheme.typography.labelLarge
                                )
                            },
                            shapes = FilterChipDefaults.shapes(),
                            leadingIcon = {
                                Icon(
                                    painter = if (isOnlyLocked) PixelGuardIcons.Filled.Lock else PixelGuardIcons.Outlined.LockOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                    item {
                        FilterChip(
                            selected = isOnlyCustomized,
                            onClick = {
                                hapticManager.tapClick(prefs.isHapticsEnabled)
                                viewModel.toggleOnlyCustomizedFilter()
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.main_filter_customized, customizedCount),
                                    style = if (isOnlyCustomized) MaterialTheme.typography.labelLargeEmphasized else MaterialTheme.typography.labelLarge
                                )
                            },
                            shapes = FilterChipDefaults.shapes(),
                            leadingIcon = {
                                Icon(
                                    painter = PixelGuardIcons.Outlined.Tune,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedCategory == null && selectedTag == null && !isOnlyLocked && !isOnlyCustomized,
                            onClick = {
                                hapticManager.keypadTick(prefs.isHapticsEnabled)
                                if (isOnlyLocked) viewModel.toggleOnlyLockedFilter()
                                if (isOnlyCustomized) viewModel.toggleOnlyCustomizedFilter()
                                viewModel.onCategorySelected(null)
                                viewModel.onTagSelected(null)
                            },
                            label = { Text("All (${allApps.size})") },
                            shapes = FilterChipDefaults.shapes(),
                            leadingIcon = {
                                Icon(
                                    painter = PixelGuardIcons.Outlined.Apps,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                    items(userTags) { tag ->
                        val count = remember(allApps, tag) {
                            allApps.count { it.customTags.any { t -> t.equals(tag, ignoreCase = true) } }
                        }
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = {
                                hapticManager.keypadTick(prefs.isHapticsEnabled)
                                viewModel.onTagSelected(if (selectedTag == tag) null else tag)
                            },
                            label = { Text("#$tag ($count)") },
                            shapes = FilterChipDefaults.shapes(),
                            leadingIcon = {
                                Icon(
                                    painter = PixelGuardIcons.Filled.Label,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = {
                                hapticManager.tapClick(prefs.isHapticsEnabled)
                                showCreateTagDialog = true
                            },
                            label = {
                                Text(
                                    text = "+ Tag",
                                    style = MaterialTheme.typography.labelMediumEmphasized
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    painter = PixelGuardIcons.Outlined.Add,
                                    contentDescription = "New Tag",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            shape = MaterialTheme.shapes.medium
                        )
                    }
                    items(AppCategory.values()) { category ->
                        val count = categoryCounts[category] ?: 0
                        if (count > 0) {
                            val catIconRes = category.iconRes(filled = selectedCategory == category)
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = {
                                    hapticManager.keypadTick(prefs.isHapticsEnabled)
                                    viewModel.onCategorySelected(category)
                                },
                                label = { Text("${category.displayName} ($count)") },
                                shapes = FilterChipDefaults.shapes(),
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(catIconRes),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Contextual Category Batch Action Strip
            if (selectedCategory != null) {
                item {
                    val categoryApps = remember(allApps, selectedCategory) {
                        allApps.filter { it.category == selectedCategory }
                    }
                    val lockedInCategory = categoryApps.count { it.isLocked }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (lockedInCategory > 0) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline
                                        )
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "$lockedInCategory of ${categoryApps.size} protected",
                                    style = MaterialTheme.typography.bodyMediumEmphasized,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))

                            BatchLockButtonGroup(
                                lockedInGroup = lockedInCategory,
                                totalInGroup = categoryApps.size,
                                onLockAll = {
                                    hapticManager.tapClick(prefs.isHapticsEnabled)
                                    viewModel.lockCategory(selectedCategory!!)
                                },
                                onUnlockAll = {
                                    hapticManager.tapClick(prefs.isHapticsEnabled)
                                    viewModel.unlockCategory(selectedCategory!!)
                                }
                            )
                        }
                    }
                }
            }

            // Contextual Tag Batch Action Strip
            if (selectedTag != null) {
                item {
                    val currentTag = selectedTag!!
                    val tagApps = remember(allApps, currentTag) {
                        allApps.filter { it.customTags.any { t -> t.equals(currentTag, ignoreCase = true) } }
                    }
                    val lockedInTag = tagApps.count { it.isLocked }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (lockedInTag > 0) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline
                                        )
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "$lockedInTag of ${tagApps.size} in #$currentTag",
                                    style = MaterialTheme.typography.bodyMediumEmphasized,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BatchLockButtonGroup(
                                    lockedInGroup = lockedInTag,
                                    totalInGroup = tagApps.size,
                                    onLockAll = {
                                        hapticManager.tapClick(prefs.isHapticsEnabled)
                                        viewModel.lockTag(currentTag)
                                    },
                                    onUnlockAll = {
                                        hapticManager.tapClick(prefs.isHapticsEnabled)
                                        viewModel.unlockTag(currentTag)
                                    }
                                )
                                IconButton(
                                    onClick = { tagToDelete = currentTag },
                                    shapes = IconButtonDefaults.shapes(),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        painter = PixelGuardIcons.Outlined.Delete,
                                        contentDescription = "Delete Tag",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Empty State Card when filter/search yields 0 results
            if (apps.isEmpty() && allApps.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(PixelExpressiveShapes.shieldSoftBurstShape())
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = if (query.isNotBlank()) PixelGuardIcons.Outlined.Search
                                        else if (isOnlyLocked) PixelGuardIcons.Outlined.LockOpen
                                        else PixelGuardIcons.Outlined.Apps,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = if (query.isNotBlank()) "No apps found for \"$query\""
                                    else if (isOnlyLocked) "No protected apps yet"
                                    else "No apps match this category",
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (query.isNotBlank()) "Check the spelling or clear your search query."
                                    else if (isOnlyLocked) "Tap the lock toggle on any app in your list to protect it."
                                    else "Try selecting another category or resetting active filters.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            FilledTonalButton(
                                onClick = {
                                    hapticManager.tapClick(prefs.isHapticsEnabled)
                                    viewModel.resetFilters()
                                },
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Icon(
                                    painter = PixelGuardIcons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (query.isNotBlank()) "Clear search" else "Reset filters",
                                    style = MaterialTheme.typography.labelLargeEmphasized
                                )
                            }
                        }
                    }
                }
            }

            // Apps List with O(1) memory lookup & SegmentedListItem group styling
            itemsIndexed(
                items = apps,
                key = { _, app -> app.packageName },
                contentType = { _, _ -> "app_item" }
            ) { index, app ->
                val appGraceSeconds = graceMap[app.packageName]
                val isPinOnly = remember(prefs.pinOnlyPackagesJson, app.packageName) {
                    prefs.isPinOnly(app.packageName)
                }
                val isNotificationMasked = remember(prefs.notificationExemptPackagesJson, prefs.isNotificationShieldEnabled, app.packageName) {
                    prefs.isNotificationMasked(app.packageName)
                }
                AppListItem(
                    app = app,
                    index = index,
                    totalCount = apps.size,
                    isAnimationsEnabled = effectiveAnimations,
                    isPerAppGraceEnabled = prefs.isPerAppGraceEnabled,
                    appGraceSeconds = appGraceSeconds,
                    isPinOnly = isPinOnly,
                    lockType = prefs.lockType,
                    isNotificationMasked = isNotificationMasked,
                    onOpenProfile = {
                        hapticManager.tapClick(prefs.isHapticsEnabled)
                        selectedAppForProfile = app
                    },
                    onToggle = {
                        hapticManager.tapClick(prefs.isHapticsEnabled)
                        viewModel.toggleAppLock(app.packageName, app.isLocked)
                    }
                )
            }
        }
    }

    // Material 3 Modal Bottom Sheet for App Protection Profile
    if (selectedAppForProfile != null) {
        val target = selectedAppForProfile!!
        val currentTargetApp = allApps.find { it.packageName == target.packageName } ?: target
        val isTargetLocked = currentTargetApp.isLocked
        val currentSec = remember(prefs.appGracePeriodsJson, target.packageName) {
            try {
                val json = JSONObject(prefs.appGracePeriodsJson)
                if (json.has(target.packageName)) json.getInt(target.packageName) else -1
            } catch (_: Exception) { -1 }
        }
        val isPinOnlyActive = remember(prefs.pinOnlyPackagesJson, target.packageName) {
            prefs.isPinOnly(target.packageName)
        }
        val isNotifMaskedActive = remember(prefs.notificationExemptPackagesJson, prefs.isNotificationShieldEnabled, target.packageName) {
            prefs.isNotificationMasked(target.packageName)
        }
        val sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        )

        ModalBottomSheet(
            onDismissRequest = { selectedAppForProfile = null },
            sheetState = sheetState,
            shape = MaterialTheme.shapes.extraLarge,
            dragHandle = { BottomSheetDefaults.DragHandle() },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AppSecurityProfileSheetContent(
                target = currentTargetApp,
                isTargetLocked = isTargetLocked,
                currentSec = currentSec,
                isPinOnlyActive = isPinOnlyActive,
                lockType = prefs.lockType,
                isNotifMaskedActive = isNotifMaskedActive,
                isGlobalNotifShieldEnabled = prefs.isNotificationShieldEnabled,
                onToggleLock = { checked ->
                    hapticManager.tapClick(prefs.isHapticsEnabled)
                    viewModel.toggleAppLock(target.packageName, isTargetLocked)
                },
                onTogglePinOnly = { checked ->
                    hapticManager.tapClick(prefs.isHapticsEnabled)
                    viewModel.togglePinOnly(target.packageName, checked)
                },
                onToggleNotifMasking = { checked ->
                    hapticManager.tapClick(prefs.isHapticsEnabled)
                    viewModel.toggleNotificationMasking(target.packageName, checked)
                },
                onSelectGraceSeconds = { sec ->
                    hapticManager.tapClick(prefs.isHapticsEnabled)
                    viewModel.setAppGracePeriod(target.packageName, sec)
                },
                userCustomTags = userTags,
                onSelectCategory = { cat ->
                    hapticManager.tapClick(prefs.isHapticsEnabled)
                    viewModel.setCategoryOverride(target.packageName, cat)
                },
                onAddTag = { tag ->
                    hapticManager.tapClick(prefs.isHapticsEnabled)
                    viewModel.addTagToApp(target.packageName, tag)
                },
                onRemoveTag = { tag ->
                    hapticManager.tapClick(prefs.isHapticsEnabled)
                    viewModel.removeTagFromApp(target.packageName, tag)
                },
                onCreateAndAddTag = { newTag ->
                    hapticManager.tapClick(prefs.isHapticsEnabled)
                    viewModel.addTagToApp(target.packageName, newTag)
                }
            )
        }
    }

    if (showCreateTagDialog) {
        CreateTagDialog(
            userTags = userTags,
            onDismiss = { showCreateTagDialog = false },
            onCreateTag = { clean ->
                viewModel.createUserTag(clean)
                showCreateTagDialog = false
            }
        )
    }

    if (tagToDelete != null) {
        val tag = tagToDelete!!
        AlertDialog(
            onDismissRequest = { tagToDelete = null },
            title = { Text("Delete Tag #$tag?", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                Text(
                    text = "This will remove the tag from all assigned apps. The apps will not be unlocked.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteUserTag(tag)
                        tagToDelete = null
                    },
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { tagToDelete = null },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppSecurityProfileSheetContent(
    target: AppItem,
    isTargetLocked: Boolean,
    currentSec: Int,
    isPinOnlyActive: Boolean,
    isNotifMaskedActive: Boolean,
    isGlobalNotifShieldEnabled: Boolean,
    onToggleLock: (Boolean) -> Unit,
    onTogglePinOnly: (Boolean) -> Unit,
    onToggleNotifMasking: (Boolean) -> Unit,
    onSelectGraceSeconds: (Int) -> Unit,
    lockType: LockType = LockType.PIN,
    userCustomTags: List<String> = emptyList(),
    onSelectCategory: (AppCategory?) -> Unit = {},
    onAddTag: (String) -> Unit = {},
    onRemoveTag: (String) -> Unit = {},
    onCreateAndAddTag: (String) -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp)
    ) {
        // Header: Icon, Name, Package & Lock Switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (target.iconBitmap != null) {
                Image(
                    bitmap = target.iconBitmap.asImageBitmap(),
                    contentDescription = target.appName,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(MaterialTheme.shapes.medium)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = PixelGuardIcons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = target.appName,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = target.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Switch(
                checked = isTargetLocked,
                onCheckedChange = onToggleLock,
                thumbContent = if (isTargetLocked) {
                    {
                        Icon(
                            painter = PixelGuardIcons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(SwitchDefaults.IconSize)
                        )
                    }
                } else null
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        // Category & Tags Section
        Text(
            text = "Category & Tags",
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(10.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val catIconRes = target.category.iconRes(filled = true)
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(catIconRes),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Category",
                                style = MaterialTheme.typography.titleSmallEmphasized
                            )
                            Text(
                                text = target.category.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Box {
                        var categoryMenuExpanded by remember { mutableStateOf(false) }
                        AssistChip(
                            onClick = { categoryMenuExpanded = true },
                            label = { Text("Change", style = MaterialTheme.typography.labelMediumEmphasized) },
                            trailingIcon = {
                                Icon(
                                    painter = PixelGuardIcons.Outlined.ArrowDropDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            shape = MaterialTheme.shapes.small
                        )

                        DropdownMenuPopup(
                            expanded = categoryMenuExpanded,
                            onDismissRequest = { categoryMenuExpanded = false }
                        ) {
                            val categories = AppCategory.values()
                            DropdownMenuGroup(shapes = MenuDefaults.groupShape(0, 2)) {
                                categories.forEachIndexed { idx, cat ->
                                    val selected = target.category == cat
                                    SelectableDropdownMenuItem(
                                        selected = selected,
                                        onClick = {
                                            categoryMenuExpanded = false
                                            onSelectCategory(cat)
                                        },
                                        text = { Text(cat.displayName) },
                                        shapes = MenuDefaults.itemShape(idx, categories.size),
                                        leadingIcon = {
                                            if (selected) {
                                                Icon(
                                                    painter = PixelGuardIcons.Outlined.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            } else {
                                                Spacer(modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    )
                                }
                            }
                            DropdownMenuGroup(shapes = MenuDefaults.groupShape(1, 2)) {
                                DropdownMenuItem(
                                    text = { Text("Reset to Default", color = MaterialTheme.colorScheme.error) },
                                    shape = MenuDefaults.standaloneItemShape,
                                    leadingIcon = {
                                        Icon(
                                            painter = PixelGuardIcons.Outlined.Refresh,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        categoryMenuExpanded = false
                                        onSelectCategory(null)
                                    }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                // Custom Tags Row
                Text(
                    text = "Custom Tags",
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                var showAddTagDialog by remember { mutableStateOf(false) }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(target.customTags) { tag ->
                        InputChip(
                            selected = true,
                            onClick = { onRemoveTag(tag) },
                            label = { Text("#$tag", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                            shapes = InputChipDefaults.shapes(),
                            trailingIcon = {
                                Icon(
                                    painter = PixelGuardIcons.Outlined.Close,
                                    contentDescription = "Remove tag",
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        )
                    }

                    item {
                        AssistChip(
                            onClick = { showAddTagDialog = true },
                            label = { Text("+ Add Tag", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                            leadingIcon = {
                                Icon(
                                    painter = PixelGuardIcons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            shape = MaterialTheme.shapes.small
                        )
                    }
                }

                if (showAddTagDialog) {
                    AddTagToAppDialog(
                        existingUserTags = userCustomTags,
                        assignedTags = target.customTags,
                        onDismiss = { showAddTagDialog = false },
                        onAddExistingTag = { tag ->
                            onAddTag(tag)
                            showAddTagDialog = false
                        },
                        onCreateAndAddTag = { newTag ->
                            onCreateAndAddTag(newTag)
                            showAddTagDialog = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        val rulesAlpha by animateFloatAsState(
            targetValue = if (isTargetLocked) 1.0f else 0.38f,
            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            label = "rules_alpha"
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = rulesAlpha }
        ) {
            // Advanced Security Settings Section
            Text(
                text = "Security Rules",
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
            ) {
                SegmentedListItem(
                    checked = isPinOnlyActive,
                    onCheckedChange = onTogglePinOnly,
                    shapes = ListItemDefaults.segmentedShapes(index = 0, count = 2),
                    colors = ListItemDefaults.segmentedColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                    ),
                    leadingContent = {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(PixelExpressiveShapes.securityCrestShape())
                                .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = PixelGuardIcons.Filled.Key,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    supportingContent = {
                        Text(
                            text = if (lockType == LockType.PATTERN) {
                                "Skip fingerprint and face unlock; always ask for your pattern."
                            } else {
                                "Skip fingerprint and face unlock; always ask for your passcode."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = isPinOnlyActive,
                            onCheckedChange = null,
                            thumbContent = if (isPinOnlyActive) {
                                {
                                    Icon(
                                        painter = PixelGuardIcons.Outlined.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            } else null
                        )
                    }
                ) {
                    Text(
                        text = if (lockType == LockType.PATTERN) {
                            "Always Ask for Pattern"
                        } else {
                            "Always Ask for Passcode"
                        },
                        style = MaterialTheme.typography.bodyMediumEmphasized
                    )
                }

                SegmentedListItem(
                    checked = isNotifMaskedActive && isGlobalNotifShieldEnabled,
                    onCheckedChange = onToggleNotifMasking,
                    enabled = isGlobalNotifShieldEnabled,
                    shapes = ListItemDefaults.segmentedShapes(index = 1, count = 2),
                    colors = ListItemDefaults.segmentedColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    ),
                    leadingContent = {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(PixelExpressiveShapes.securityCrestShape())
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = PixelGuardIcons.Filled.Notifications,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    supportingContent = {
                        Text(
                            text = if (!isGlobalNotifShieldEnabled)
                                "Notification Privacy is turned off in Settings"
                            else
                                "Hides message details in notifications while this app is locked",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = isNotifMaskedActive,
                            enabled = isGlobalNotifShieldEnabled,
                            onCheckedChange = null,
                            thumbContent = if (isNotifMaskedActive) {
                                {
                                    Icon(
                                        painter = PixelGuardIcons.Outlined.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            } else null
                        )
                    }
                ) {
                    Text(
                        text = "Hide Notification Previews",
                        style = MaterialTheme.typography.bodyMediumEmphasized
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Re-lock Timeout (Grace Period) Section
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = PixelGuardIcons.Filled.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "When to Lock This App",
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val graceOptions = listOf(
                -1 to Pair("Default", "Uses your global setting from Settings"),
                0 to Pair("Immediately", "Locks after you leave, with a 15-second buffer to copy codes"),
                com.pixelguard.applock.domain.usecase.SessionManager.GRACE_UNTIL_SCREEN_OFF to Pair("When Screen Off", "Stays unlocked while using your phone; locks when the screen turns off"),
                30 to Pair("30s", "Locks 30 seconds after leaving"),
                60 to Pair("1m", "Locks 1 minute after leaving"),
                300 to Pair("5m", "Locks 5 minutes after leaving"),
                900 to Pair("15m", "Locks 15 minutes after leaving")
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                itemsIndexed(graceOptions) { idx, (sec, details) ->
                    val (chipLabel, _) = details
                    val selected = currentSec == sec
                    val toggleShapes = when (idx) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        graceOptions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    FilledTonalToggleButton(
                        checked = selected,
                        onCheckedChange = { onSelectGraceSeconds(sec) },
                        shapes = toggleShapes,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        if (selected) {
                            Icon(
                                painter = PixelGuardIcons.Outlined.Check,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = chipLabel,
                            style = if (selected) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            val currentDesc = graceOptions.find { it.first == currentSec }?.second?.second
                ?: "Uses your global setting from Settings"

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = currentDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AddTagToAppDialog(
    existingUserTags: List<String>,
    assignedTags: List<String>,
    onDismiss: () -> Unit,
    onAddExistingTag: (String) -> Unit,
    onCreateAndAddTag: (String) -> Unit
) {
    val newTagState = rememberTextFieldState()
    val newTagInput = newTagState.text.toString()
    var inputError by remember { mutableStateOf<String?>(null) }
    val tagInputFilter = remember {
        InputTransformation {
            for (i in 0 until length) {
                val c = charAt(i)
                if (!(c.isLetterOrDigit() || c == '_' || c == '-')) {
                    revertAllChanges()
                    return@InputTransformation
                }
            }
        }
    }
    val lastTagText = remember { mutableStateOf("") }
    LaunchedEffect(newTagInput) {
        if (lastTagText.value != newTagInput) {
            lastTagText.value = newTagInput
            inputError = null
        }
    }
    val availableExisting = remember(existingUserTags, assignedTags) {
        existingUserTags.filterNot { existing ->
            assignedTags.any { it.equals(existing, ignoreCase = true) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Tag to App", style = MaterialTheme.typography.titleLargeEmphasized) },
        text = {
            Column {
                if (availableExisting.isNotEmpty()) {
                    Text(
                        text = "Choose existing tag:",
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(availableExisting) { tag ->
                            SuggestionChip(
                                onClick = { onAddExistingTag(tag) },
                                label = { Text("#$tag", style = MaterialTheme.typography.labelSmall) },
                                shape = MaterialTheme.shapes.small
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(14.dp))
                }

                Text(
                    text = "Or create a new tag:",
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    state = newTagState,
                    inputTransformation = tagInputFilter,
                    placeholder = { Text("Tag name (e.g. Work)") },
                    leadingIcon = { Icon(painter = PixelGuardIcons.Outlined.Label, contentDescription = null) },
                    shape = MaterialTheme.shapes.medium,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    isError = inputError != null,
                    supportingText = inputError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = newTagInput.trim()
                    if (clean.isBlank()) {
                        inputError = "Tag name cannot be empty"
                    } else if (assignedTags.any { it.equals(clean, ignoreCase = true) }) {
                        inputError = "App already has this tag"
                    } else {
                        onCreateAndAddTag(clean)
                    }
                },
                shapes = ButtonDefaults.shapes()
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shapes = ButtonDefaults.shapes()
            ) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CreateTagDialog(
    userTags: List<String>,
    onDismiss: () -> Unit,
    onCreateTag: (String) -> Unit
) {
    val newTagNameState = rememberTextFieldState()
    val newTagName = newTagNameState.text.toString()
    var tagError by remember { mutableStateOf<String?>(null) }
    val tagInputFilter = remember {
        InputTransformation {
            for (i in 0 until length) {
                val c = charAt(i)
                if (!(c.isLetterOrDigit() || c == '_' || c == '-')) {
                    revertAllChanges()
                    return@InputTransformation
                }
            }
        }
    }
    val lastTagNameText = remember { mutableStateOf("") }
    LaunchedEffect(newTagName) {
        if (lastTagNameText.value != newTagName) {
            lastTagNameText.value = newTagName
            tagError = null
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create New Tag", style = MaterialTheme.typography.titleLargeEmphasized) },
        text = {
            Column {
                Text(
                    text = "Tags let you group apps (e.g. Work, Crypto, Kids) and lock or filter them in 1 tap.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    state = newTagNameState,
                    inputTransformation = tagInputFilter,
                    placeholder = { Text("Tag name (e.g. Work)") },
                    leadingIcon = { Icon(painter = PixelGuardIcons.Outlined.Label, contentDescription = null) },
                    shape = MaterialTheme.shapes.medium,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    isError = tagError != null,
                    supportingText = tagError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = newTagName.trim()
                    if (clean.isBlank()) {
                        tagError = "Tag name cannot be empty"
                    } else if (userTags.any { it.equals(clean, ignoreCase = true) }) {
                        tagError = "Tag already exists"
                    } else {
                        onCreateTag(clean)
                    }
                },
                shapes = ButtonDefaults.shapes()
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shapes = ButtonDefaults.shapes()
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SecurityHealthGaugeCard(
    allApps: List<AppItem>,
    lockedCount: Int,
    isAnimationsEnabled: Boolean,
    onProtectSensitive: () -> Unit,
    onUnlockAll: () -> Unit
) {
    val sensitiveApps = remember(allApps) {
        allApps.filter {
            it.category == AppCategory.FINANCIAL ||
            it.category == AppCategory.SENSITIVE ||
            it.category == AppCategory.SOCIAL
        }
    }
    val lockedSensitiveCount = remember(sensitiveApps) { sensitiveApps.count { it.isLocked } }
    val unprotectedSensitiveCount = sensitiveApps.size - lockedSensitiveCount

    val securityPercentage = remember(allApps.size, sensitiveApps.size, lockedSensitiveCount, lockedCount) {
        if (allApps.isEmpty()) 0
        else if (sensitiveApps.isEmpty()) ((lockedCount.toFloat() / allApps.size) * 100).toInt()
        else ((lockedSensitiveCount.toFloat() / sensitiveApps.size) * 100).toInt()
    }

    val animatedProgress by animateFloatAsState(
        targetValue = securityPercentage / 100f,
        animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
        label = "gauge_progress"
    )

    val amberColor = MaterialTheme.semanticColors.amber
    val gaugeColor = when {
        securityPercentage >= 80 -> MaterialTheme.colorScheme.primary
        securityPercentage >= 40 -> amberColor
        else -> MaterialTheme.colorScheme.error
    }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = MaterialTheme.shapes.largeIncreased,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Material 3 1.5.0 CircularWavyProgressIndicator Score Gauge (62dp)
            Box(
                modifier = Modifier.size(62.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularWavyProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.size(62.dp),
                    color = gaugeColor,
                    trackColor = trackColor,
                    amplitude = if (isAnimationsEnabled) {
                        WavyProgressIndicatorDefaults.indicatorAmplitude
                    } else {
                        { 0f }
                    }
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$securityPercentage%",
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Score",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Status Title & Subtitle Summary
            Column(modifier = Modifier.weight(1f)) {
                val statusText = when {
                    unprotectedSensitiveCount == 0 && lockedCount > 0 -> "Shield Active"
                    lockedCount == 0 -> "Unprotected"
                    else -> "Attention Needed"
                }

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = gaugeColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "$lockedCount of ${allApps.size} apps secured",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (unprotectedSensitiveCount > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = PixelGuardIcons.Filled.Warning,
                            contentDescription = null,
                            tint = amberColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$unprotectedSensitiveCount critical at risk",
                            style = MaterialTheme.typography.labelSmallEmphasized,
                            color = amberColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Expressive Morphing Action Buttons
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Button(
                    onClick = onProtectSensitive,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        painter = PixelGuardIcons.Filled.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (unprotectedSensitiveCount > 0) "Lock Critical" else "Protect Sensitive",
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (lockedCount > 0) {
                    var showUnlockConfirmDialog by remember { mutableStateOf(false) }

                    OutlinedButton(
                        onClick = { showUnlockConfirmDialog = true },
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "Unlock All",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    if (showUnlockConfirmDialog) {
                        AlertDialog(
                            onDismissRequest = { showUnlockConfirmDialog = false },
                            title = { Text("Unlock All Apps?", style = MaterialTheme.typography.titleLargeEmphasized) },
                            text = { Text("This will disarm locking on all $lockedCount protected applications.") },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        showUnlockConfirmDialog = false
                                        onUnlockAll()
                                    },
                                    shapes = ButtonDefaults.shapes(),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Text("Confirm")
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = { showUnlockConfirmDialog = false },
                                    shapes = ButtonDefaults.shapes()
                                ) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BatchLockButtonGroup(
    lockedInGroup: Int,
    totalInGroup: Int,
    onLockAll: () -> Unit,
    onUnlockAll: () -> Unit
) {
    val showLock = lockedInGroup < totalInGroup
    val showUnlock = lockedInGroup > 0
    if (!showLock && !showUnlock) return

    val lockLabel = stringResource(R.string.main_batch_lock_all)
    val unlockLabel = stringResource(R.string.main_batch_unlock_all)

    ButtonGroup(
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        }
    ) {
        if (showLock) {
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = onLockAll,
                        shapes = ButtonDefaults.shapes(),
                        interactionSource = interactionSource,
                        modifier = Modifier.animateWidth(interactionSource),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = lockLabel,
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                },
                menuContent = { menuState ->
                    DropdownMenuItem(
                        text = { Text(lockLabel) },
                        shape = if (showUnlock) MenuDefaults.leadingItemShape else MenuDefaults.standaloneItemShape,
                        onClick = {
                            menuState.dismiss()
                            onLockAll()
                        }
                    )
                }
            )
        }
        if (showUnlock) {
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    OutlinedButton(
                        onClick = onUnlockAll,
                        shapes = ButtonDefaults.shapes(),
                        interactionSource = interactionSource,
                        modifier = Modifier.animateWidth(interactionSource),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = unlockLabel,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                },
                menuContent = { menuState ->
                    DropdownMenuItem(
                        text = { Text(unlockLabel) },
                        shape = if (showLock) MenuDefaults.trailingItemShape else MenuDefaults.standaloneItemShape,
                        onClick = {
                            menuState.dismiss()
                            onUnlockAll()
                        }
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppListItem(
    app: AppItem,
    index: Int,
    totalCount: Int,
    isAnimationsEnabled: Boolean,
    isPerAppGraceEnabled: Boolean,
    appGraceSeconds: Int?,
    isPinOnly: Boolean,
    isNotificationMasked: Boolean,
    onOpenProfile: () -> Unit,
    onToggle: () -> Unit,
    lockType: LockType = LockType.PIN
) {
    val shackleOffset by animateDpAsState(
        targetValue = if (app.isLocked) 0.dp else (-3).dp,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "shackle_offset"
    )
    val shackleRotation by animateFloatAsState(
        targetValue = if (app.isLocked) 0f else -14f,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "shackle_rotation"
    )
    val lockScale by animateFloatAsState(
        targetValue = if (app.isLocked) 1.05f else 0.92f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "lock_scale"
    )

    val coroutineScope = rememberCoroutineScope()
    val dismissState = rememberSwipeToDismissBoxState()
    val segmentedShapes = ListItemDefaults.segmentedShapes(index = index, count = totalCount)
    val segmentedColors = ListItemDefaults.segmentedColors(
        containerColor = if (app.isLocked)
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        else
            MaterialTheme.colorScheme.surfaceContainerLow
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        onDismiss = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> onToggle()
                SwipeToDismissBoxValue.EndToStart -> onOpenProfile()
                SwipeToDismissBoxValue.Settled -> {}
            }
            coroutineScope.launch { dismissState.reset() }
        },
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val alignment = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                else -> Alignment.Center
            }
            val bgColor by animateColorAsState(
                targetValue = when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> if (app.isLocked) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                    SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)
                    else -> Color.Transparent
                },
                label = "swipe_bg"
            )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(segmentedShapes.shape)
            .background(bgColor)
            .padding(horizontal = 20.dp),
        contentAlignment = alignment
    ) {
        when (direction) {
            SwipeToDismissBoxValue.StartToEnd -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = if (app.isLocked) PixelGuardIcons.Outlined.LockOpen else PixelGuardIcons.Filled.Lock,
                        contentDescription = null,
                        tint = if (app.isLocked) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (app.isLocked) "Unlock" else "Lock",
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = if (app.isLocked) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary
                    )
                }
            }
            SwipeToDismissBoxValue.EndToStart -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Configure",
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        painter = PixelGuardIcons.Filled.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            else -> {}
        }
    }
        }
    ) {
        SegmentedListItem(
            onClick = onOpenProfile,
            shapes = segmentedShapes,
            colors = segmentedColors,
            verticalAlignment = Alignment.CenterVertically,
            leadingContent = {
                if (app.iconBitmap != null) {
                    Image(
                        bitmap = app.iconBitmap.asImageBitmap(),
                        contentDescription = app.appName,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = PixelGuardIcons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            supportingContent = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = app.category.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.customTags.isNotEmpty()) {
                        app.customTags.take(2).forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(MaterialTheme.shapes.extraSmall)
                                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        if (app.customTags.size > 2) {
                            Text(
                                text = "+${app.customTags.size - 2}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = MaterialTheme.colorScheme.outline,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (app.isLocked) {
                        val graceBadge = when (appGraceSeconds) {
                            null -> "Default"
                            com.pixelguard.applock.domain.usecase.SessionManager.GRACE_UNTIL_SCREEN_OFF -> "Screen Off"
                            0 -> "0s"
                            30 -> "30s"
                            60 -> "1m"
                            300 -> "5m"
                            900 -> "15m"
                            else -> "${appGraceSeconds}s"
                        }

                        Box(
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.small)
                                .background(
                                    if (isPinOnly) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f)
                                    else if (appGraceSeconds != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                )
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val lockMethodBadge = if (lockType == LockType.PATTERN) "Pattern" else "PIN"
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isPinOnly) {
                                    Icon(
                                        painter = PixelGuardIcons.Filled.Key,
                                        contentDescription = if (lockType == LockType.PATTERN) "Pattern Only" else "PIN Only",
                                        modifier = Modifier.size(11.dp),
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                } else {
                                    Icon(
                                        painter = PixelGuardIcons.Filled.Timer,
                                        contentDescription = "Timeout",
                                        modifier = Modifier.size(11.dp),
                                        tint = if (appGraceSeconds != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                }
                                Text(
                                    text = if (isPinOnly && isPerAppGraceEnabled && appGraceSeconds != null) "$lockMethodBadge • $graceBadge ›"
                                        else if (isPinOnly) "$lockMethodBadge ›"
                                        else "$graceBadge ›",
                                    style = MaterialTheme.typography.labelSmallEmphasized,
                                    color = if (isPinOnly) MaterialTheme.colorScheme.tertiary
                                        else if (appGraceSeconds != null) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    IconButton(
                        onClick = onToggle,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            painter = if (app.isLocked) PixelGuardIcons.Filled.Lock else PixelGuardIcons.Outlined.LockOpen,
                            contentDescription = if (app.isLocked) "Locked" else "Unlocked",
                            tint = if (app.isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            modifier = if (isAnimationsEnabled) {
                                Modifier
                                    .offset { IntOffset(0, shackleOffset.roundToPx()) }
                                    .graphicsLayer {
                                        scaleX = lockScale
                                        scaleY = lockScale
                                        rotationZ = shackleRotation
                                    }
                            } else Modifier
                        )
                    }
                }
            }
        ) {
            Text(
                text = app.appName,
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
