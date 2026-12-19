package com.darkstone.appstore.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.darkstone.appstore.data.model.AppItem
import com.darkstone.appstore.data.model.InstallState
import com.darkstone.appstore.data.local.InstallSource
import com.darkstone.appstore.data.local.getInstallSource
import com.darkstone.appstore.ui.components.StoreActionPill
import com.darkstone.appstore.ui.components.StoreIcon
import com.darkstone.appstore.ui.theme.DarkstoneGradients
import java.util.Locale

private const val ALL = "Tümü"

private enum class CatalogSort(val label: String) {
    DEFAULT("Varsayılan"),
    NAME("İsim (A-Z)"),
    CATEGORY("Kategori")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    apps: List<AppItem>,
    installStates: Map<String, InstallState>,
    query: String,
    onQueryChange: (String) -> Unit,
    selectedCategory: String,
    onCategorySelect: (String) -> Unit,
    onOpenDetail: (AppItem) -> Unit,
    onActionClick: (AppItem) -> Unit = onOpenDetail,
    onCancelClick: (AppItem) -> Unit = {},
    onRefresh: () -> Unit = {},
    isRefreshing: Boolean = false,
    updatedAtLabel: String = "Güncel",
    errorMessage: String? = null,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState()
) {
    val categories = remember(apps) {
        listOf(ALL) + apps.mapNotNull { it.category.takeIf(String::isNotBlank) }.distinct()
    }
    val filteredApps = remember(apps, query, selectedCategory) {
        apps.filter { item ->
            val matchesCat = selectedCategory == ALL || item.category == selectedCategory
            val matchesQuery = query.isBlank() ||
                item.name.contains(query, ignoreCase = true) ||
                item.summary.contains(query, ignoreCase = true) ||
                item.packageName.contains(query, ignoreCase = true)
            item.platform.equals("android", ignoreCase = true) && matchesCat && matchesQuery
        }
    }
    val isBrowsing = query.isBlank() && selectedCategory == ALL
    val featuredApps = remember(apps) { apps.take(3) }
    val updatableApps = remember(apps, installStates) {
        apps.filter { installStates[it.id] == InstallState.UpdateAvailable }
    }

    val sortState = rememberSaveable { mutableStateOf(CatalogSort.DEFAULT.name) }
    val sort = CatalogSort.entries.firstOrNull { it.name == sortState.value } ?: CatalogSort.DEFAULT
    val sortMenuOpen = remember { mutableStateOf(false) }
    val listedApps = remember(filteredApps, sort) {
        when (sort) {
            CatalogSort.DEFAULT -> filteredApps
            CatalogSort.NAME -> filteredApps.sortedBy { it.name.lowercase() }
            CatalogSort.CATEGORY -> filteredApps.sortedWith(
                compareBy({ it.category }, { it.name.lowercase() })
            )
        }
    }
    val context = LocalContext.current
    val installSources = remember(apps, installStates) {
        apps.associate { it.packageName to getInstallSource(context, it.packageName) }
    }
    fun isExternal(item: AppItem): Boolean =
        installSources[item.packageName] == InstallSource.EXTERNAL_SOURCE

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(DarkstoneGradients.background),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
        item {
            DiscoverHeader(
                updatedAtLabel = updatedAtLabel,
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                sort = sort,
                sortMenuOpen = sortMenuOpen.value,
                onSortMenuOpenChange = { sortMenuOpen.value = it },
                onSortSelect = { sortState.value = it.name }
            )
        }

        item {
            SearchField(
                query = query,
                onQueryChange = onQueryChange,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { category ->
                    FilterChip(
                        selected = category == selectedCategory,
                        onClick = { onCategorySelect(category) },
                        shape = RoundedCornerShape(999.dp),
                        label = {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        border = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        }

        if (errorMessage != null) {
            item {
                ErrorCard(
                    message = errorMessage,
                    onRetry = onRefresh,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }
        }

        if (featuredApps.isNotEmpty() && isBrowsing) {
            item {
                HeroCarousel(
                    apps = featuredApps,
                    installStates = installStates,
                    onOpenDetail = onOpenDetail,
                    onActionClick = onActionClick,
                    onCancelClick = onCancelClick
                )
            }
        }

        if (updatableApps.isNotEmpty() && isBrowsing) {
            item {
                SectionTitle(
                    title = "Güncellemeler",
                    trailing = "${updatableApps.size} uygulama"
                )
            }
            items(updatableApps, key = { "update_${it.id}" }) { item ->
                AppListRow(
                    item = item,
                    state = installStates[item.id],
                    externalSource = isExternal(item),
                    onOpen = { onOpenDetail(item) },
                    onAction = { onActionClick(item) },
                    onCancel = { onCancelClick(item) }
                )
            }
        }

        item {
            SectionTitle(
                title = if (isBrowsing) "Tüm uygulamalar" else "Sonuçlar",
                trailing = if (isBrowsing) {
                    "${listedApps.size}"
                } else {
                    "Tümü"
                },
                onTrailingClick = if (isBrowsing) {
                    null
                } else {
                    {
                        onQueryChange("")
                        onCategorySelect(ALL)
                    }
                }
            )
        }

        if (apps.isEmpty() && isRefreshing) {
            item { LoadingSkeleton() }
        } else if (listedApps.isEmpty()) {
            item {
                EmptyResults(
                    hasFilters = query.isNotBlank() || selectedCategory != ALL,
                    onClearFilters = {
                        onQueryChange("")
                        onCategorySelect(ALL)
                    }
                )
            }
        } else {
            items(listedApps, key = { it.id }) { item ->
                AppListRow(
                    item = item,
                    state = installStates[item.id],
                    externalSource = isExternal(item),
                    onOpen = { onOpenDetail(item) },
                    onAction = { onActionClick(item) },
                    onCancel = { onCancelClick(item) }
                )
            }
        }
        }
    }
}

@Composable
private fun DiscoverHeader(
    updatedAtLabel: String,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    sort: CatalogSort,
    sortMenuOpen: Boolean,
    onSortMenuOpenChange: (Boolean) -> Unit,
    onSortSelect: (CatalogSort) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "DARKSTONE APP STORE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Keşfet",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    HeaderActionButton(
                        icon = Icons.Outlined.Sort,
                        contentDescription = "Sırala",
                        onClick = { onSortMenuOpenChange(true) }
                    )
                    DropdownMenu(
                        expanded = sortMenuOpen,
                        onDismissRequest = { onSortMenuOpenChange(false) }
                    ) {
                        CatalogSort.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                leadingIcon = {
                                    if (option == sort) {
                                        Icon(Icons.Outlined.Check, contentDescription = null)
                                    } else {
                                        Spacer(Modifier.size(24.dp))
                                    }
                                },
                                onClick = {
                                    onSortSelect(option)
                                    onSortMenuOpenChange(false)
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                HeaderActionButton(
                    icon = Icons.Outlined.Refresh,
                    contentDescription = "Kataloğu yenile",
                    enabled = !isRefreshing,
                    onClick = onRefresh
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Son senkron: $updatedAtLabel",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HeaderActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surface)
            .then(
                Modifier.clip(RoundedCornerShape(999.dp))
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        singleLine = true,
        shape = RoundedCornerShape(999.dp),
        textStyle = MaterialTheme.typography.bodyLarge,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        placeholder = {
            Text(
                text = "Uygulama veya paket ara",
                style = MaterialTheme.typography.bodyLarge
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Outlined.Clear,
                        contentDescription = "Aramayı temizle",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            null
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = Color.Transparent,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
            cursorColor = MaterialTheme.colorScheme.primary
        )
    )
}

@Composable
private fun HeroCarousel(
    apps: List<AppItem>,
    installStates: Map<String, InstallState>,
    onOpenDetail: (AppItem) -> Unit,
    onActionClick: (AppItem) -> Unit,
    onCancelClick: (AppItem) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { apps.size })
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp)
    ) {
        SectionTitle(title = "Öne çıkanlar", trailing = "Kaydır")
        Spacer(Modifier.height(10.dp))
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 20.dp),
            pageSpacing = 12.dp
        ) { page ->
            val item = apps[page]
            HeroCard(
                item = item,
                state = installStates[item.id],
                onOpen = { onOpenDetail(item) },
                onAction = { onActionClick(item) },
                onCancel = { onCancelClick(item) }
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            apps.indices.forEach { index ->
                val selected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .size(if (selected) 6.dp else 4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun HeroCard(
    item: AppItem,
    state: InstallState?,
    onOpen: () -> Unit,
    onAction: () -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val externalSource = remember(item.packageName, state) {
        getInstallSource(context, item.packageName) == InstallSource.EXTERNAL_SOURCE
    }
    val shape = RoundedCornerShape(22.dp)
    val hasArtwork = !item.featureGraphicUrl.isNullOrBlank()
    val initial = item.name.firstOrNull()?.uppercaseChar()?.toString() ?: "?"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(238.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .clickable(onClick = onOpen)
    ) {
        if (hasArtwork) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(item.featureGraphicUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.25f),
                            0.45f to Color.Black.copy(alpha = 0.30f),
                            1f to Color.Black.copy(alpha = 0.88f)
                        )
                    )
            )
        } else {
            Text(
                text = initial,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 16.dp),
                fontSize = 150.sp,
                fontWeight = FontWeight.Black,
                color = Color.White.copy(alpha = 0.06f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = item.category.uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.4.sp
            )

            Column {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StoreIcon(name = item.name, iconUrl = item.iconUrl, size = 40)
                    StoreActionPill(
                        state = state,
                        onClick = onAction,
                        onCancel = onCancel,
                        externalSource = externalSource,
                        available = item.latestRelease.isAvailable
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(
    title: String,
    trailing: String? = null,
    onTrailingClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (trailing != null) {
            Text(
                text = trailing,
                modifier = if (onTrailingClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onTrailingClick)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                } else {
                    Modifier
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun AppListRow(
    item: AppItem,
    state: InstallState?,
    externalSource: Boolean,
    onOpen: () -> Unit,
    onAction: () -> Unit,
    onCancel: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            StoreIcon(name = item.name, iconUrl = item.iconUrl, size = 56)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "v${item.latestRelease.versionName}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = " · ${item.category}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = item.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StoreActionPill(
                state = state,
                onClick = onAction,
                onCancel = onCancel,
                fixedWidth = true,
                externalSource = externalSource,
                available = item.latestRelease.isAvailable
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(start = 90.dp, end = 20.dp),
            color = MaterialTheme.colorScheme.outline
        )
    }
}

@Composable
private fun ErrorCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Warning,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.tertiary
            )
            Text(
                text = message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Tekrar dene",
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun EmptyResults(
    hasFilters: Boolean,
    onClearFilters: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = "Sonuç bulunamadı",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Aramayı değiştirin ya da farklı bir kategori seçin.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (hasFilters) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Filtreleri temizle",
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onClearFilters)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun LoadingSkeleton() {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton-alpha"
    )
    val blockColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        repeat(4) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(blockColor)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(blockColor)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(blockColor)
                    )
                }
                Box(
                    modifier = Modifier
                        .width(76.dp)
                        .height(32.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(blockColor)
                )
            }
        }
    }
}
