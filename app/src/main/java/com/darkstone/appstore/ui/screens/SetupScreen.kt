package com.darkstone.appstore.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.darkstone.appstore.ui.components.BrandMark
import com.darkstone.appstore.ui.theme.DarkstoneColors
import com.darkstone.appstore.ui.theme.DarkstoneGradients

/**
 * İlk açılış kurulumu: bildirim izni, uygulama kurulum izni ve ilk katalog
 * senkronizasyonu. Son kullanıcıya sade bir dille yönlendirme yapar.
 */
@Composable
fun SetupScreen(
    storeVersion: String,
    notificationGranted: Boolean,
    canInstallPackages: Boolean,
    appCount: Int,
    isLoadingCatalog: Boolean,
    catalogError: String?,
    updatedAtLabel: String,
    onRequestNotifications: () -> Unit,
    onOpenInstallSettings: () -> Unit,
    onSyncCatalog: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val catalogDone = appCount > 0 && !isLoadingCatalog
    val catalogErrorVisible = catalogError != null && !isLoadingCatalog

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkstoneGradients.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BrandMark(size = 76)
                Text(
                    text = "DARKSTONE APP STORE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Hoş geldiniz",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Birkaç kısa adımda mağazayı hazırlayalım. İzinler ve uygulama listesi tamamlandığında Keşfet'e geçebilirsiniz.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (storeVersion.isNotBlank()) {
                    Text(
                        text = "Sürüm $storeVersion",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }

            SetupStep(
                index = 1,
                icon = Icons.Outlined.Notifications,
                title = "Bildirimler",
                description = "Yeni güncellemeler ve tamamlanan indirmeler için haber verelim. İstediğiniz zaman Ayarlar'dan kapatabilirsiniz.",
                done = notificationGranted,
                actionLabel = "İzin ver",
                onAction = onRequestNotifications
            )

            SetupStep(
                index = 2,
                icon = Icons.Outlined.Download,
                title = "Uygulama kurulumu",
                description = "Mağazadan indirdiğiniz uygulamaları kurabilmemiz için \"Bilinmeyen uygulamalara izin ver\" ayarını açın.",
                done = canInstallPackages,
                actionLabel = "Ayarları aç",
                onAction = onOpenInstallSettings
            )

            SetupStep(
                index = 3,
                icon = Icons.Outlined.Refresh,
                title = "Katalog",
                description = when {
                    isLoadingCatalog -> "Uygulama listesi güncelleniyor…"
                    catalogError != null -> catalogError
                    appCount > 0 -> "$appCount uygulama hazır · Katalog güncellemesi: $updatedAtLabel"
                    else -> "Henüz katalog alınmadı."
                },
                done = catalogDone,
                loading = isLoadingCatalog,
                isError = catalogErrorVisible,
                actionLabel = when {
                    isLoadingCatalog -> null
                    catalogErrorVisible || appCount == 0 -> "Tekrar dene"
                    else -> null
                },
                onAction = onSyncCatalog
            )

            Text(
                text = "İzinleri daha sonra Ayarlar bölümünden de değiştirebilirsiniz.",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
        ) {
            Button(
                onClick = onFinish,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = if (appCount > 0) "Mağazaya başla" else "Şimdilik devam et",
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }
}

@Composable
private fun SetupStep(
    index: Int,
    icon: ImageVector,
    title: String,
    description: String,
    done: Boolean,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
    loading: Boolean = false,
    isError: Boolean = false
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$index. ADIM",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                when {
                    loading -> CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )

                    done -> Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = "Tamamlandı",
                        tint = DarkstoneColors.Emerald
                    )

                    isError -> Icon(
                        imageVector = Icons.Outlined.Warning,
                        contentDescription = null,
                        tint = DarkstoneColors.Amber
                    )
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) {
                    DarkstoneColors.Amber
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )

            if (!done && !loading && actionLabel != null) {
                TextButton(
                    onClick = onAction,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
