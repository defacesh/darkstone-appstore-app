package com.darkstone.appstore.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.darkstone.appstore.data.local.InstallSource
import com.darkstone.appstore.data.model.AppItem
import com.darkstone.appstore.data.model.InstallState
import com.darkstone.appstore.data.readme.ReadmeDocument
import com.darkstone.appstore.data.readme.ReadmeRepository
import com.darkstone.appstore.ui.components.MarkdownBlockView
import com.darkstone.appstore.ui.components.BrandMark
import com.darkstone.appstore.ui.components.PermissionInfo
import com.darkstone.appstore.ui.components.PermissionKind
import com.darkstone.appstore.ui.components.PermissionMapper
import com.darkstone.appstore.ui.components.StoreIcon
import com.darkstone.appstore.ui.components.parseMarkdown
import com.darkstone.appstore.ui.theme.DarkstoneColors
import com.darkstone.appstore.ui.theme.DarkstoneGradients
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailScreen(
    app: AppItem,
    state: InstallState,
    onBack: () -> Unit,
    onActionClick: () -> Unit,
    installSource: InstallSource = InstallSource.NOT_INSTALLED,
    onUninstallClick: () -> Unit = {},
    onCancelClick: () -> Unit = {},
    onRedownloadClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    isUpdateIgnored: Boolean = false,
    onIgnoreUpdate: () -> Unit = {},
    onUnignoreUpdate: () -> Unit = {},
    readmeRepository: ReadmeRepository? = null
) {
    val rel = app.latestRelease
    val sizeMb = String.format(Locale.US, "%.2f MB", rel.sizeBytes / (1024.0 * 1024.0))
    val previewIndexState = rememberSaveable { mutableStateOf<Int?>(null) }
    var readmeRetry by rememberSaveable { mutableStateOf(0) }
    var showReadmeSheet by rememberSaveable { mutableStateOf(false) }
    var showPermissionsSheet by rememberSaveable { mutableStateOf(false) }
    var readmeState by remember(app.repo, app.readmeUrl) {
        mutableStateOf<ReadmeUiState>(ReadmeUiState.Loading)
    }

    LaunchedEffect(app.repo, app.readmeUrl, readmeRetry, readmeRepository) {
        if ((app.repo.isBlank() && app.readmeUrl.isNullOrBlank()) || readmeRepository == null) {
            readmeState = ReadmeUiState.Empty
            return@LaunchedEffect
        }
        readmeState = ReadmeUiState.Loading
        readmeRepository.loadReadme(app.repo, readmeUrl = app.readmeUrl).fold(
            onSuccess = { readmeState = ReadmeUiState.Loaded(it) },
            onFailure = { readmeState = ReadmeUiState.Empty }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { DetailTopBar(app = app, onBack = onBack, onShare = onShareClick) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkstoneGradients.background)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            HeroBlock(
                app = app,
                state = state,
                sizeMb = sizeMb,
                isUpdateIgnored = isUpdateIgnored,
                installSource = installSource,
                onActionClick = onActionClick,
                onCancelClick = onCancelClick,
                onRedownloadClick = onRedownloadClick,
                onIgnoreUpdate = onIgnoreUpdate,
                onUnignoreUpdate = onUnignoreUpdate
            )

            if (installSource != InstallSource.NOT_INSTALLED) {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    InstallSourceBanner(source = installSource)
                }
            }

            VersionStrip(versionName = rel.versionName, sizeLabel = sizeMb)

            if (app.permissions.isNotEmpty()) {
                PermissionsCard(
                    permissions = app.permissions,
                    onOpen = { showPermissionsSheet = true }
                )
            }

            AboutSection(app = app)

            if (app.repo.isNotBlank() || !app.readmeUrl.isNullOrBlank()) {
                ReadmeSection(
                    repo = app.repo,
                    state = readmeState,
                    onRetry = { readmeRetry++ },
                    onOpen = { showReadmeSheet = true }
                )
            }

            if (app.screenshots.isNotEmpty()) {
                ScreenshotsSection(
                    appName = app.name,
                    screenshots = app.screenshots,
                    onOpen = { index -> previewIndexState.value = index }
                )
            }

            WhatsNewSection(
                versionName = rel.versionName,
                versionCode = rel.versionCode,
                changelog = rel.changelog
            )

            if (state == InstallState.Installed || state == InstallState.UpdateAvailable) {
                UninstallAction(onClick = onUninstallClick)
            }
        }
    }

    previewIndexState.value?.let { startIndex ->
        ScreenshotGalleryDialog(
            appName = app.name,
            screenshots = app.screenshots,
            initialIndex = startIndex,
            onDismiss = { previewIndexState.value = null }
        )
    }

    val loadedReadme = readmeState
    if (showReadmeSheet && loadedReadme is ReadmeUiState.Loaded) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showReadmeSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            ReadmeSheet(
                document = loadedReadme.document,
                onClose = { showReadmeSheet = false }
            )
        }
    }

    if (showPermissionsSheet) {
        val permissionsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPermissionsSheet = false },
            sheetState = permissionsSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            PermissionsSheet(
                appName = app.name,
                versionName = rel.versionName,
                permissions = app.permissions,
                onClose = { showPermissionsSheet = false }
            )
        }
    }
}

private sealed interface ReadmeUiState {
    data object Loading : ReadmeUiState
    data object Empty : ReadmeUiState
    data class Loaded(val document: ReadmeDocument) : ReadmeUiState
}

@Composable
private fun ReadmeSection(
    repo: String,
    state: ReadmeUiState,
    onRetry: () -> Unit,
    onOpen: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "README",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = repo,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            when (state) {
                ReadmeUiState.Loading -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "README yükleniyor…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                ReadmeUiState.Empty -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Bu uygulama için README bulunamadı.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = onRetry) {
                        Text("Tekrar dene")
                    }
                }

                is ReadmeUiState.Loaded -> {
                    val blocks = remember(state.document.markdown) {
                        parseMarkdown(state.document.markdown)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        blocks.take(PREVIEW_BLOCK_COUNT).forEach { block ->
                            MarkdownBlockView(
                                block = block,
                                compact = true,
                                baseUrl = state.document.baseUrl
                            )
                        }
                    }
                    if (blocks.isNotEmpty()) {
                        TextButton(
                            onClick = onOpen,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(
                                if (blocks.size > PREVIEW_BLOCK_COUNT) {
                                    "Devamını oku"
                                } else {
                                    "Tam ekran"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadmeSheet(
    document: ReadmeDocument,
    onClose: () -> Unit
) {
    val blocks = remember(document.markdown) { parseMarkdown(document.markdown) }
    val listState = rememberLazyListState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.94f)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "README",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${document.repo} · ${document.branch}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Kapat",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(blocks) { _, block ->
                MarkdownBlockView(
                    block = block,
                    baseUrl = document.baseUrl
                )
            }
        }
    }
}

@Composable
private fun PermissionsCard(
    permissions: List<String>,
    onOpen: () -> Unit
) {
    val summary = remember(permissions) { PermissionMapper.summarize(permissions) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "İzinler",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${permissions.size} izin",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                summary.take(5).forEach { info ->
                    PermissionChip(info = info)
                }
            }
        }
    }
}

@Composable
private fun PermissionChip(info: PermissionInfo) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = permissionIcon(info.kind),
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = if (info.critical) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Text(
                text = info.label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun PermissionsSheet(
    appName: String,
    versionName: String,
    permissions: List<String>,
    onClose: () -> Unit
) {
    val summary = remember(permissions) { PermissionMapper.summarize(permissions) }
    val unknown = remember(permissions) { PermissionMapper.unknown(permissions) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.9f)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "İzinler",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$appName · v$versionName",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Kapat",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            itemsIndexed(summary, key = { _, info -> info.kind.name }) { _, info ->
                PermissionRow(info = info)
            }
            if (unknown.isNotEmpty()) {
                item {
                    Text(
                        text = "Diğer teknik izinler",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                itemsIndexed(unknown) { _, raw ->
                    Text(
                        text = raw,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(info: PermissionInfo) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = permissionIcon(info.kind),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = info.label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = info.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = info.permissions.joinToString(", "),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}

private fun permissionIcon(kind: PermissionKind): ImageVector = when (kind) {
    PermissionKind.LOCATION -> Icons.Outlined.LocationOn
    PermissionKind.CAMERA -> Icons.Outlined.CameraAlt
    PermissionKind.MICROPHONE -> Icons.Outlined.Mic
    PermissionKind.STORAGE -> Icons.Outlined.Folder
    PermissionKind.NOTIFICATIONS -> Icons.Outlined.Notifications
    PermissionKind.PACKAGE_INSTALL -> Icons.Outlined.Download
    PermissionKind.INTERNET -> Icons.Outlined.Public
    PermissionKind.BACKGROUND -> Icons.Outlined.Schedule
    PermissionKind.OTHER -> Icons.Outlined.Info
}

private const val PREVIEW_BLOCK_COUNT = 5

@Composable
private fun DetailTopBar(
    app: AppItem,
    onBack: () -> Unit,
    onShare: () -> Unit
) {
    Column(modifier = Modifier.statusBarsPadding()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Mağazaya dön",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                BrandMark(size = 24)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Mağaza",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                NeutralTag(text = app.category)
                IconButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Uygulamayı paylaş",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
    }
}

@Composable
private fun HeroBlock(
    app: AppItem,
    state: InstallState,
    sizeMb: String,
    isUpdateIgnored: Boolean,
    installSource: InstallSource,
    onActionClick: () -> Unit,
    onCancelClick: () -> Unit,
    onRedownloadClick: () -> Unit,
    onIgnoreUpdate: () -> Unit,
    onUnignoreUpdate: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = shape,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column {
            app.featureGraphicUrl?.takeIf { it.isNotBlank() }?.let { bannerUrl ->
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(bannerUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = "${app.name} afiş",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(184.dp),
                        placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceVariant),
                        error = ColorPainter(MaterialTheme.colorScheme.surfaceVariant)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.55f to Color.Black.copy(alpha = 0.20f),
                                    1f to MaterialTheme.colorScheme.surface
                                )
                            )
                    )
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    StoreIcon(name = app.name, iconUrl = app.iconUrl, size = 64)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = app.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        NeutralTag(
                            text = app.platform.replaceFirstChar { it.uppercase() }
                        )
                    }
                }

                DetailActionButton(
                    state = state,
                    versionName = app.latestRelease.versionName,
                    sizeLabel = sizeMb,
                    onClick = onActionClick,
                    onCancel = onCancelClick,
                    externalSource = installSource == InstallSource.EXTERNAL_SOURCE,
                    available = app.latestRelease.isAvailable
                )

                if (state is InstallState.ReadyToInstall) {
                    RowAction(
                        text = "APK'yı yeniden indir",
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        onClick = onRedownloadClick
                    )
                }

                if (state == InstallState.UpdateAvailable) {
                    RowAction(
                        text = "Bu sürümü yoksay",
                        onClick = onIgnoreUpdate
                    )
                }

                if (isUpdateIgnored) {
                    IgnoredUpdateRow(onUnignore = onUnignoreUpdate)
                }
            }
        }
    }
}

@Composable
private fun NeutralTag(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RowAction(
    text: String,
    onClick: () -> Unit,
    icon: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        TextButton(onClick = onClick) {
            icon?.invoke()
            if (icon != null) Spacer(Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun IgnoredUpdateRow(onUnignore: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Bu sürümün güncellemesi yoksayıldı",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onUnignore) {
                Text("Geri al")
            }
        }
    }
}

@Composable
private fun InstallSourceBanner(source: InstallSource) {
    val isExternal = source == InstallSource.EXTERNAL_SOURCE
    val accent = if (isExternal) DarkstoneColors.Amber else DarkstoneColors.Emerald
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.10f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isExternal) Icons.Outlined.Warning else Icons.Outlined.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = accent
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isExternal) "Başka kaynaktan yüklendi" else "Bu mağazadan yüklendi",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )
                if (isExternal) {
                    Text(
                        text = "Güncellemeler imza çakışması nedeniyle başarısız olabilir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun VersionStrip(versionName: String, sizeLabel: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetaCell(
                label = "Sürüm",
                value = "v$versionName",
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(30.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            )
            MetaCell(
                label = "Boyut",
                value = sizeLabel,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MetaCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AboutSection(app: AppItem) {
    val expandedState = rememberSaveable { mutableStateOf(false) }
    val expanded = expandedState.value
    val uriHandler = LocalUriHandler.current
    val summary = app.summary.ifBlank { "Açıklama belirtilmemiş." }
    val isLong = summary.length > 220

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Hakkında",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded || !isLong) Int.MAX_VALUE else 4,
                overflow = TextOverflow.Ellipsis
            )
            if (isLong) {
                TextButton(
                    onClick = { expandedState.value = !expanded },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(if (expanded) "Daha az göster" else "Devamını oku")
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            MetaRow(label = "Paket", value = app.packageName)
            if (app.repo.isNotBlank()) {
                MetaRow(
                    label = "Kaynak",
                    value = app.repo,
                    onClick = { uriHandler.openUri("https://github.com/${app.repo}") }
                )
            }
        }
    }
}

@Composable
private fun MetaRow(
    label: String,
    value: String,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = value,
            modifier = if (onClick != null) {
                Modifier
                    .clickable(onClick = onClick)
                    .padding(vertical = 2.dp)
            } else {
                Modifier
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (onClick != null) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ScreenshotsSection(
    appName: String,
    screenshots: List<String>,
    onOpen: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Ekran görüntüleri",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "${screenshots.size} görsel · dokunarak büyüt",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(screenshots, key = { _, url -> url }) { index, url ->
                ScreenshotTile(
                    appName = appName,
                    url = url,
                    index = index,
                    onClick = { onOpen(index) }
                )
            }
        }
    }
}

@Composable
private fun ScreenshotTile(
    appName: String,
    url: String,
    index: Int,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(url)
            .crossfade(true)
            .build(),
        contentDescription = "$appName ekran görüntüsü ${index + 1}",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .width(160.dp)
            .aspectRatio(9f / 16f)
            .clip(shape)
            .clickable(onClick = onClick),
        placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceVariant),
        error = ColorPainter(MaterialTheme.colorScheme.surfaceVariant)
    )
}

@Composable
private fun WhatsNewSection(
    versionName: String,
    versionCode: Long,
    changelog: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Yenilikler",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "v$versionName",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            Text(
                text = "Sürüm kodu $versionCode",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = changelog.ifBlank { "Sürüm notu belirtilmemiş." },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun UninstallAction(onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Uygulamayı kaldır",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun DetailActionButton(
    state: InstallState,
    versionName: String,
    sizeLabel: String,
    onClick: () -> Unit,
    onCancel: () -> Unit,
    externalSource: Boolean = false,
    available: Boolean = true
) {
    val pill = RoundedCornerShape(999.dp)
    val base = Modifier
        .fillMaxWidth()
        .height(52.dp)

    when (state) {
        InstallState.NotInstalled -> if (!available) {
            Button(
                onClick = {},
                enabled = false,
                modifier = base,
                shape = pill,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text("Yakında", style = MaterialTheme.typography.titleSmall)
            }
        } else {
            Button(
                onClick = onClick,
                modifier = base,
                shape = pill,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = "Kur ($sizeLabel)",
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }

        is InstallState.ReadyToInstall -> Button(
            onClick = onClick,
            modifier = base,
            shape = pill,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (state.isUpdate) {
                    DarkstoneColors.Amber
                } else {
                    MaterialTheme.colorScheme.primary
                },
                contentColor = if (state.isUpdate) {
                    Color(0xFF1A1200)
                } else {
                    MaterialTheme.colorScheme.onPrimary
                }
            )
        ) {
            Text(
                text = if (state.isUpdate) "Güncelle v$versionName" else "Şimdi yükle",
                style = MaterialTheme.typography.titleSmall
            )
        }

        InstallState.UpdateAvailable -> Button(
            onClick = onClick,
            modifier = base,
            shape = pill,
            colors = ButtonDefaults.buttonColors(
                containerColor = DarkstoneColors.Amber.copy(alpha = 0.16f),
                contentColor = DarkstoneColors.Amber
            )
        ) {
            Text(
                text = "Güncelle v$versionName",
                style = MaterialTheme.typography.titleSmall
            )
        }

        InstallState.Installed -> Button(
            onClick = onClick,
            modifier = base,
            shape = pill,
            colors = if (externalSource) {
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                ButtonDefaults.buttonColors(
                    containerColor = DarkstoneColors.Emerald.copy(alpha = 0.14f),
                    contentColor = DarkstoneColors.Emerald
                )
            }
        ) {
            if (externalSource) {
                Icon(
                    imageVector = Icons.Outlined.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = "Aç",
                style = MaterialTheme.typography.titleSmall
            )
        }

        is InstallState.Downloading -> ProgressBlock(
            label = "İndiriliyor",
            progress = state.progressPercent.toFloat() / 100f,
            hint = sizeLabel,
            onCancel = onCancel
        )

        InstallState.WaitingForWifi -> WaitingForWifiBlock(onCancel = onCancel)

        InstallState.Verifying -> ProgressBlock(
            label = "SHA-256 doğrulanıyor",
            progress = null,
            hint = "Dosya bütünlüğü kontrol ediliyor",
            onCancel = onCancel
        )
    }
}

/** Wi-Fi bağlantısı beklenirken aksiyonun yerini alan blok. */
@Composable
private fun WaitingForWifiBlock(onCancel: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Wifi,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Wi-Fi bekleniyor",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "Bağlantı kurulduğunda indirme otomatik olarak başlayacak.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(
                onClick = onCancel,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("İptal", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/** İndirme ve doğrulama sırasında aksiyonun yerini alan ilerleme bloğu. */
@Composable
private fun ProgressBlock(
    label: String,
    progress: Float?,
    hint: String,
    onCancel: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 300),
        label = "download-progress"
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (progress != null) {
                        CircularProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.outline
                        )
                    } else {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.outline
                        )
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (progress != null) {
                    Text(
                        text = "${(progress * 100).roundToInt()}%",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (progress != null) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outline
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outline
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onCancel) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("İptal", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
