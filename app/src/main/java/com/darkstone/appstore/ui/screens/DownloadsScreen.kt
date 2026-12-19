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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.darkstone.appstore.data.model.AppItem
import com.darkstone.appstore.data.model.InstallState
import com.darkstone.appstore.ui.components.BrandMark
import com.darkstone.appstore.ui.components.StoreActionPill
import com.darkstone.appstore.ui.components.StoreIcon
import com.darkstone.appstore.ui.theme.DarkstoneGradients

private enum class DownloadFilter(val label: String) {
    ALL("Tümü"),
    ACTIVE("Devam eden"),
    READY("Hazır")
}

private fun InstallState?.isActiveDownload(): Boolean =
    this is InstallState.Downloading ||
        this == InstallState.Verifying ||
        this == InstallState.WaitingForWifi

@Composable
fun DownloadsScreen(
    apps: List<AppItem>,
    installStates: Map<String, InstallState>,
    onBack: () -> Unit,
    onOpenDetail: (AppItem) -> Unit,
    onActionClick: (AppItem) -> Unit,
    onCancelClick: (AppItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val active = apps.filter { installStates[it.id].isActiveDownload() }
    val ready = apps.filter { installStates[it.id] is InstallState.ReadyToInstall }
    val queue = active + ready

    val filterState = rememberSaveable { mutableStateOf(DownloadFilter.ALL.name) }
    val filter = DownloadFilter.entries.firstOrNull { it.name == filterState.value }
        ?: DownloadFilter.ALL
    val visible = when (filter) {
        DownloadFilter.ALL -> queue
        DownloadFilter.ACTIVE -> active
        DownloadFilter.READY -> ready
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(DarkstoneGradients.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Geri",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "İndirilenler",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "İndirme ve kurulum kuyruğu",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DownloadFilter.entries.forEach { option ->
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

        if (visible.isEmpty()) {
            item {
                EmptyDownloads()
            }
        } else {
            items(visible, key = { it.id }) { item ->
                val state = installStates[item.id] ?: InstallState.NotInstalled
                Column(modifier = Modifier.animateItem()) {
                    if (state.isActiveDownload()) {
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                    onCancelClick(item)
                                    true
                                } else {
                                    false
                                }
                            }
                        )
                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromStartToEnd = false,
                            backgroundContent = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                                        )
                                        .padding(horizontal = 24.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "İndirmeyi iptal et",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        ) {
                            DownloadRow(
                                item = item,
                                state = state,
                                onOpen = { onOpenDetail(item) },
                                onAction = { onActionClick(item) },
                                onCancel = { onCancelClick(item) }
                            )
                        }
                    } else {
                        DownloadRow(
                            item = item,
                            state = state,
                            onOpen = { onOpenDetail(item) },
                            onAction = { onActionClick(item) },
                            onCancel = { onCancelClick(item) }
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 82.dp, end = 20.dp),
                        color = Color.White.copy(alpha = 0.08f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadRow(
    item: AppItem,
    state: InstallState,
    onOpen: () -> Unit,
    onAction: () -> Unit,
    onCancel: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        StoreIcon(name = item.name, iconUrl = item.iconUrl, size = 48)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "v${item.latestRelease.versionName} · ${stateLabel(state)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            when (state) {
                is InstallState.Downloading -> {
                    Spacer(Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { state.progressPercent.coerceIn(0, 100) / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outline
                    )
                }

                InstallState.Verifying -> {
                    Spacer(Modifier.height(3.dp))
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outline
                    )
                }

                else -> Unit
            }
        }
        StoreActionPill(
            state = state,
            onClick = onAction,
            onCancel = onCancel
        )
    }
}

private fun stateLabel(state: InstallState): String = when (state) {
    is InstallState.Downloading -> "İndiriliyor"
    InstallState.Verifying -> "Doğrulanıyor"
    InstallState.WaitingForWifi -> "Wi-Fi bekleniyor"
    is InstallState.ReadyToInstall -> "Kuruluma hazır"
    InstallState.Installed -> "Kurulu"
    InstallState.UpdateAvailable -> "Güncelleme var"
    InstallState.NotInstalled -> "Kurulu değil"
}

@Composable
private fun EmptyDownloads() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 44.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BrandMark(size = 56)
        Text(
            text = "Aktif indirme yok",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Bir uygulama indirmeye başladığında ilerlemesini buradan takip edebilirsin.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
