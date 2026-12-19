package com.darkstone.appstore.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.darkstone.appstore.data.model.AppItem
import com.darkstone.appstore.data.model.InstallState

private val ObsidianBg = Color(0xFF0D0E12)
private val AnthraciteSurface = Color(0xFF171921)
private val FieldSurface = Color(0xFF1E202A)
private val Hairline = Color(0xFF2A2D3A)
private val VioletAccent = Color(0xFF8B5CF6)
private val VioletSoft = Color(0xFFB69CFB)
private val VioletDeep = Color(0xFF2A1B5C)
private val TextPrimary = Color.White
private val TextSecondary = Color(0xFFB8BCC8)

private const val ALL = "Tümü"

@Composable
fun StoreScreen(
    apps: List<AppItem>,
    installStates: Map<String, InstallState>,
    onQueryChange: (String) -> Unit,
    query: String,
    selectedCategory: String,
    onCategorySelect: (String) -> Unit,
    onOpenDetail: (AppItem) -> Unit,
    onActionClick: (AppItem) -> Unit
) {
    val categories = remember(apps) { listOf(ALL) + apps.map { it.category }.distinct() }
    val filtered = remember(apps, query, selectedCategory) {
        apps.filter { app ->
            val matchCat = selectedCategory == ALL || app.category == selectedCategory
            val matchQ = query.isBlank() ||
                app.name.contains(query, ignoreCase = true) ||
                app.summary.contains(query, ignoreCase = true)
            matchCat && matchQ
        }
    }
    val isBrowsing = query.isBlank() && selectedCategory == ALL
    val featured = remember(apps) { apps.take(3) }

    Scaffold(containerColor = ObsidianBg) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(top = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = "Keşfet",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Darkstone App Store",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    placeholder = { Text("Uygulama ara") },
                    leadingIcon = {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = TextSecondary)
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = FieldSurface,
                        unfocusedContainerColor = FieldSurface,
                        focusedBorderColor = VioletAccent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedPlaceholderColor = TextSecondary,
                        unfocusedPlaceholderColor = TextSecondary
                    )
                )
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = cat == selectedCategory,
                            onClick = { onCategorySelect(cat) },
                            shape = RoundedCornerShape(999.dp),
                            label = { Text(cat) },
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = FieldSurface,
                                labelColor = TextSecondary,
                                selectedContainerColor = VioletAccent,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            if (featured.isNotEmpty() && isBrowsing) {
                item {
                    Text(
                        text = "Öne çıkan",
                        modifier = Modifier.padding(horizontal = 20.dp),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(featured, key = { it.id }) { app ->
                            FeaturedCard(
                                app = app,
                                state = installStates[app.id] ?: InstallState.NotInstalled,
                                onClick = { onOpenDetail(app) },
                                onAction = { onActionClick(app) }
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = if (isBrowsing) "Tüm uygulamalar" else "Sonuçlar",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "${filtered.size} uygulama",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Sonuç bulunamadı",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Aramayı değiştirin ya da farklı bir kategori seçin.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { app ->
                    AppRow(
                        app = app,
                        state = installStates[app.id] ?: InstallState.NotInstalled,
                        onClick = { onOpenDetail(app) },
                        onAction = { onActionClick(app) },
                        showDivider = app != filtered.last()
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedCard(
    app: AppItem,
    state: InstallState,
    onClick: () -> Unit,
    onAction: () -> Unit
) {
    val initial = app.name.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    Box(
        modifier = Modifier
            .width(300.dp)
            .height(210.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(VioletDeep, AnthraciteSurface)))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = initial,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 18.dp),
            fontSize = 150.sp,
            fontWeight = FontWeight.Black,
            color = VioletSoft.copy(alpha = 0.10f)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = app.category,
                    style = MaterialTheme.typography.labelMedium,
                    color = VioletSoft
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = app.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIcon(name = app.name, size = 44)
                StoreActionButton(state = state, onClick = onAction)
            }
        }
    }
}

@Composable
private fun AppRow(
    app: AppItem,
    state: InstallState,
    onClick: () -> Unit,
    onAction: () -> Unit,
    showDivider: Boolean
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AppIcon(name = app.name, size = 60)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = app.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${app.category} • v${app.latestRelease.versionName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = VioletSoft
                )
            }
            StoreActionButton(state = state, onClick = onAction)
        }
        if (showDivider) {
            Box(
                modifier = Modifier
                    .padding(start = 94.dp, end = 20.dp)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Hairline)
            )
        }
    }
}

@Composable
private fun AppIcon(name: String, size: Int) {
    val initial = name.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    val shape = RoundedCornerShape((size * 0.24f).dp)
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(shape)
            .background(Brush.linearGradient(listOf(VioletAccent.copy(alpha = 0.6f), VioletDeep)))
            .border(1.dp, VioletSoft.copy(alpha = 0.25f), shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            fontSize = (size * 0.42f).sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

@Composable
private fun StoreActionButton(
    state: InstallState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pill = RoundedCornerShape(999.dp)
    val padding = PaddingValues(horizontal = 18.dp, vertical = 0.dp)
    val buttonModifier = modifier.height(34.dp)

    when (state) {
        InstallState.NotInstalled -> Button(
            onClick = onClick,
            modifier = buttonModifier,
            shape = pill,
            contentPadding = padding,
            colors = ButtonDefaults.buttonColors(containerColor = VioletAccent, contentColor = Color.White)
        ) { Text("Kur", fontWeight = FontWeight.SemiBold) }

        is InstallState.ReadyToInstall -> Button(
            onClick = onClick,
            modifier = buttonModifier,
            shape = pill,
            contentPadding = padding,
            colors = ButtonDefaults.buttonColors(containerColor = VioletAccent, contentColor = Color.White)
        ) { Text("Yükle", fontWeight = FontWeight.SemiBold) }

        InstallState.UpdateAvailable -> Button(
            onClick = onClick,
            modifier = buttonModifier,
            shape = pill,
            contentPadding = padding,
            colors = ButtonDefaults.buttonColors(
                containerColor = VioletAccent.copy(alpha = 0.22f),
                contentColor = VioletSoft
            )
        ) { Text("Güncelle", fontWeight = FontWeight.SemiBold) }

        InstallState.Installed -> OutlinedButton(
            onClick = onClick,
            modifier = buttonModifier,
            shape = pill,
            contentPadding = padding,
            border = BorderStroke(1.dp, VioletAccent.copy(alpha = 0.6f))
        ) { Text("Aç", color = VioletSoft, fontWeight = FontWeight.SemiBold) }

        is InstallState.Downloading -> ProgressPill(
            label = "${state.progressPercent}%",
            progress = state.progressPercent.toFloat() / 100f,
            modifier = buttonModifier
        )

        InstallState.Verifying -> ProgressPill(
            label = "Doğrulanıyor",
            progress = null,
            modifier = buttonModifier
        )

        InstallState.WaitingForWifi -> ProgressPill(
            label = "Wi-Fi bekleniyor",
            progress = null,
            modifier = buttonModifier
        )
    }
}

/** Devre dışı, ilerleme gösteren hap: indirme yüzdesi ya da belirsiz doğrulama. */
@Composable
private fun ProgressPill(label: String, progress: Float?, modifier: Modifier = Modifier) {
    val pill = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .clip(pill)
            .background(FieldSurface)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = VioletSoft
            )
            Spacer(Modifier.height(3.dp))
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .width(64.dp)
                        .height(3.dp)
                        .clip(pill),
                    color = VioletAccent,
                    trackColor = Hairline
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier
                        .width(64.dp)
                        .height(3.dp)
                        .clip(pill),
                    color = VioletAccent,
                    trackColor = Hairline
                )
            }
        }
    }
}
