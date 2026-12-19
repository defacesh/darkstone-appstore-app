package com.darkstone.appstore.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.darkstone.appstore.data.local.AppSettings
import com.darkstone.appstore.ui.components.BrandMark
import com.darkstone.appstore.ui.components.StoreIcon
import com.darkstone.appstore.ui.theme.DarkstoneColors
import com.darkstone.appstore.ui.theme.DarkstoneGradients

@Composable
fun SettingsScreen(
    settings: AppSettings,
    cacheSizeLabel: String,
    onWifiOnlyChange: (Boolean) -> Unit,
    onShowUpdateBadgeChange: (Boolean) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onUpdateNotificationsChange: (Boolean) -> Unit,
    onDownloadNotificationsChange: (Boolean) -> Unit,
    onAlertNotificationsChange: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onCheckSelfUpdate: () -> Unit,
    onResetStoreData: () -> Unit,
    notificationGranted: Boolean,
    canInstallPackages: Boolean,
    onRequestNotifications: () -> Unit,
    onOpenInstallSettings: () -> Unit,
    modifier: Modifier = Modifier,
    storeVersion: String = "",
    proxyUrl: String = "",
    onOpenAbout: () -> Unit = {}
) {
    val pillShape = RoundedCornerShape(999.dp)
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkstoneGradients.background)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BrandMark(size = 46)
            Column {
                Text(
                    text = "Ayarlar",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Bakım ve uygulama bilgisi",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SettingsGroup(title = "İndirmeler") {
            SettingsSwitchRow(
                title = "Yalnızca Wi-Fi",
                description = "İndirmeleri Wi-Fi ile sınırla.",
                checked = settings.wifiOnlyDownloads,
                onCheckedChange = onWifiOnlyChange
            )
        }

        SettingsGroup(title = "Görünüm") {
            SettingsSwitchRow(
                title = "Güncelleme rozeti",
                description = "Alt çubukta bekleyen güncelleme sayısını göster.",
                checked = settings.showUpdateBadge,
                onCheckedChange = onShowUpdateBadgeChange
            )
        }

        SettingsGroup(title = "Bildirimler") {
            SettingsSwitchRow(
                title = "Bildirimler",
                description = "Tüm bildirimleri aç veya kapat.",
                checked = settings.notificationsEnabled,
                onCheckedChange = onNotificationsChange
            )
            InsetDivider()
            SettingsSwitchRow(
                title = "Güncellemeler",
                description = "Yeni uygulama ve mağaza sürümleri.",
                checked = settings.updateNotifications,
                onCheckedChange = onUpdateNotificationsChange,
                enabled = settings.notificationsEnabled
            )
            InsetDivider()
            SettingsSwitchRow(
                title = "İndirmeler",
                description = "APK indirilip doğrulandığında.",
                checked = settings.downloadNotifications,
                onCheckedChange = onDownloadNotificationsChange,
                enabled = settings.notificationsEnabled
            )
            InsetDivider()
            SettingsSwitchRow(
                title = "Hatalar",
                description = "İndirme ve kurulum sorunları.",
                checked = settings.alertNotifications,
                onCheckedChange = onAlertNotificationsChange,
                enabled = settings.notificationsEnabled
            )
        }

        SettingsGroup(title = "İzinler") {
            PermissionRow(
                title = "Bildirimler",
                description = "Güncelleme ve indirme bildirimleri gönderebilmek için.",
                granted = notificationGranted,
                actionLabel = if (notificationGranted) null else "İzin ver",
                onAction = onRequestNotifications
            )
            InsetDivider()
            PermissionRow(
                title = "Uygulama kurulumu",
                description = "İndirilen APK'ları kurabilmek için bilinmeyen uygulamalara izin verilmeli.",
                granted = canInstallPackages,
                actionLabel = if (canInstallPackages) null else "Ayarları aç",
                onAction = onOpenInstallSettings
            )
            InsetDivider()
            PermissionRow(
                title = "İnternet",
                description = "Katalog ve indirmeler için gerekli; Android tarafından otomatik verilir.",
                granted = true,
                actionLabel = null,
                onAction = {}
            )
        }

        SettingsGroup(title = "Bakım") {
            SettingsActionRow(
                title = "Önbelleği temizle",
                description = "İndirilen APK ve katalog önbelleği · " +
                    cacheSizeLabel.replace(" ", "\u00A0"),
                action = {
                    NeutralPill(text = "Temizle", onClick = onClearCache)
                }
            )
            InsetDivider()
            SettingsActionRow(
                title = "Mağaza güncellemesi",
                description = "Yeni bir Darkstone App Store sürümü var mı?",
                action = {
                    AccentPill(text = "Kontrol et", onClick = onCheckSelfUpdate)
                }
            )
            InsetDivider()
            SettingsActionRow(
                title = "Mağaza verilerini sıfırla",
                description = "Katalog, önbellek ve tercihleri silip kurulumu yeniden başlatır.",
                action = {
                    DangerPill(text = "Sıfırla", onClick = { showResetDialog = true })
                }
            )
        }

        SettingsGroup(title = "Hakkında") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAbout)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StoreIcon(name = "Darkstone", iconUrl = null, size = 52)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Darkstone App Store",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (storeVersion.isBlank()) {
                            "Sürüm bilinmiyor"
                        } else {
                            "Sürüm $storeVersion"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Darkstone ekosistemi için hafif uygulama mağazası.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "Darkstone App Store · Sürüm ${storeVersion.ifBlank { "-" }}",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            textAlign = TextAlign.Center
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Mağaza verileri sıfırlansın mı?") },
            text = {
                Text(
                    "Katalog, indirilen dosyalar, önbellek ve tercihler silinir; kurulum ekranı yeniden açılır. Bu işlem geri alınamaz."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetStoreData()
                    }
                ) {
                    Text("Sıfırla", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Vazgeç")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            modifier = Modifier.padding(start = 36.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.scale(0.85f),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline
            )
        )
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    description: String,
    action: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        action()
    }
}

@Composable
private fun PermissionRow(
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String?,
    onAction: () -> Unit
) {
    val statusColor = if (granted) {
        DarkstoneColors.Emerald
    } else {
        DarkstoneColors.Amber
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (granted) {
                        Icons.Outlined.CheckCircle
                    } else {
                        Icons.Outlined.Warning
                    },
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = statusColor
                )
                Text(
                    text = if (granted) "İzin verildi" else "İzin verilmedi",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor
                )
            }
        }
        if (!granted && actionLabel != null) {
            NeutralPill(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
private fun NeutralPill(text: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    Surface(
        modifier = Modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}

@Composable
private fun DangerPill(text: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    Surface(
        modifier = Modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.error,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}

@Composable
private fun AccentPill(text: String, onClick: () -> Unit) {    val shape = RoundedCornerShape(999.dp)
    Surface(
        modifier = Modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}

@Composable
private fun InsetDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 16.dp),
        color = Color.White.copy(alpha = 0.08f)
    )
}
