package com.darkstone.appstore.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Badge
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.darkstone.appstore.data.local.InstallSource
import com.darkstone.appstore.data.local.getInstallSource
import com.darkstone.appstore.data.model.AppItem
import com.darkstone.appstore.data.model.InstallState
import com.darkstone.appstore.ui.components.StoreActionPill
import com.darkstone.appstore.ui.components.BrandMark
import com.darkstone.appstore.ui.components.StoreIcon
import com.darkstone.appstore.ui.theme.DarkstoneColors
import com.darkstone.appstore.ui.theme.DarkstoneGradients

private enum class LibraryFilter(val label: String) {
    ALL("Tümü"),
    UPDATES("Güncellemeler"),
    INSTALLED("Kurulu")
}

private fun InstallState?.isTracked(): Boolean = when (this) {
    InstallState.Installed,
    InstallState.UpdateAvailable,
    is InstallState.ReadyToInstall,
    is InstallState.Downloading,
    InstallState.WaitingForWifi,
    InstallState.Verifying -> true
    InstallState.NotInstalled, null -> false
}

@Composable
fun LibraryScreen(
    apps: List<AppItem>,
    installStates: Map<String, InstallState>,
    onUpdateAll: () -> Unit,
    onOpenDetail: (AppItem) -> Unit,
    onActionClick: (AppItem) -> Unit,
    onCancelClick: (AppItem) -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState()
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val tracked = apps.filter { installStates[it.id].isTracked() }
    val updatable = tracked.filter { installStates[it.id] == InstallState.UpdateAvailable }
    val activeDownloads = tracked.count {
        val state = installStates[it.id]
        state is InstallState.Downloading ||
            state == InstallState.Verifying ||
            state == InstallState.WaitingForWifi
    }

    val searchState = rememberSaveable { mutableStateOf("") }
    val searchQuery = searchState.value
    val filterState = rememberSaveable { mutableStateOf(LibraryFilter.ALL.name) }
    val filter = LibraryFilter.entries.firstOrNull { it.name == filterState.value }
        ?: LibraryFilter.ALL
    val installSources = remember(tracked, installStates) {
        tracked.associate { it.packageName to getInstallSource(context, it.packageName) }
    }
    val visible = tracked.filter { item ->
        val state = installStates[item.id]
        val matchesSearch = searchQuery.isBlank() ||
            item.name.contains(searchQuery, ignoreCase = true) ||
            item.packageName.contains(searchQuery, ignoreCase = true)
        val matchesFilter = when (filter) {
            LibraryFilter.ALL -> true
            LibraryFilter.UPDATES -> state == InstallState.UpdateAvailable
            LibraryFilter.INSTALLED -> state == InstallState.Installed
        }
        matchesSearch && matchesFilter
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(DarkstoneGradients.background),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Kütüphane",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onOpenDownloads,
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(999.dp)
                                )
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = Icons.Outlined.Download,
                                    contentDescription = "İndirilenler",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (activeDownloads > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ) {
                                        Text(
                                            text = if (activeDownloads > 9) "9+" else "$activeDownloads",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    text = "Kurulu uygulamalar ve bekleyen güncellemeler",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (updatable.isNotEmpty()) {
                    Button(
                        onClick = onUpdateAll,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = "Tümünü güncelle (${updatable.size})",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchState.value = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                singleLine = true,
                shape = RoundedCornerShape(999.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                placeholder = {
                    Text(
                        text = "Kütüphanede ara",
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
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchState.value = "" }) {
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

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LibraryFilter.entries.forEach { option ->
                    FilterChip(
                        selected = option == filter,
                        onClick = { filterState.value = option.name },
                        shape = RoundedCornerShape(999.dp),
                        label = {
                            Text(
                                text = option.label,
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

        if (tracked.isEmpty()) {
            item {
                EmptyLibrary()
            }
        } else {
            item {
                Text(
                    text = "Yüklü uygulamalar",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            if (visible.isEmpty()) {
                item {
                    Text(
                        text = if (searchQuery.isNotBlank()) {
                            "Aramanla eşleşen uygulama yok."
                        } else {
                            "Bu filtrede uygulama yok."
                        },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(visible, key = { it.id }) { item ->
                    LibraryRow(
                        item = item,
                        state = installStates[item.id] ?: InstallState.NotInstalled,
                        installSource = installSources[item.packageName]
                            ?: InstallSource.NOT_INSTALLED,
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
private fun LibraryRow(
    item: AppItem,
    state: InstallState,
    installSource: InstallSource,
    onOpen: () -> Unit,
    onAction: () -> Unit,
    onCancel: () -> Unit
) {
    val stateLabel: String
    val stateColor: Color
    when (state) {
        InstallState.Installed -> {
            stateLabel = "Kurulu"
            stateColor = DarkstoneColors.Emerald
        }
        InstallState.UpdateAvailable -> {
            stateLabel = "Güncelleme var"
            stateColor = DarkstoneColors.Amber
        }
        is InstallState.ReadyToInstall -> {
            stateLabel = if (state.isUpdate) "Güncellemeye hazır" else "Yüklemeye hazır"
            stateColor = MaterialTheme.colorScheme.primary
        }
        is InstallState.Downloading -> {
            stateLabel = "İndiriliyor"
            stateColor = MaterialTheme.colorScheme.primary
        }
        InstallState.Verifying -> {
            stateLabel = "Doğrulanıyor"
            stateColor = MaterialTheme.colorScheme.primary
        }
        InstallState.WaitingForWifi -> {
            stateLabel = "Wi-Fi bekleniyor"
            stateColor = MaterialTheme.colorScheme.primary
        }
        InstallState.NotInstalled -> {
            stateLabel = "Kurulu değil"
            stateColor = MaterialTheme.colorScheme.onSurfaceVariant
        }
    }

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
                Text(
                    text = item.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = stateColor
                    )
                    if (installSource == InstallSource.EXTERNAL_SOURCE) {
                        Text(
                            text = " · Dış kaynak",
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkstoneColors.Amber
                        )
                    }
                }
            }
            StoreActionPill(
                state = state,
                onClick = onAction,
                onCancel = onCancel,
                fixedWidth = true,
                externalSource = installSource == InstallSource.EXTERNAL_SOURCE,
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
private fun EmptyLibrary() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BrandMark(size = 56)
        Text(
            text = "Kütüphane boş",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Kurduğun uygulamalar ve bekleyen güncellemeler burada görünecek.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "com.darkstone.appstore",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
    }
}
