package com.darkstone.appstore.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.darkstone.appstore.data.model.InstallState
import com.darkstone.appstore.ui.theme.DarkstoneColors

private enum class PillTone { ACCENT, POSITIVE, WARNING, NEUTRAL }

/**
 * Listelerde ve hero kartlarında kullanılan kompakt aksiyon hapı.
 * Renkler durum anlamını taşır: yeşil = kurulu/aç, amber = güncelleme,
 * mor = yeni kurulum, nötr = indirme/iptal.
 */
@Composable
fun StoreActionPill(
    state: InstallState?,
    onClick: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    fixedWidth: Boolean = false,
    externalSource: Boolean = false,
    available: Boolean = true
) {
    when (state) {
        InstallState.Installed -> ActionPill(
            text = "Aç",
            tone = if (externalSource) PillTone.NEUTRAL else PillTone.POSITIVE,
            onClick = onClick,
            modifier = modifier,
            fixedWidth = fixedWidth
        )

        InstallState.UpdateAvailable -> ActionPill(
            text = "Güncelle",
            tone = PillTone.WARNING,
            onClick = onClick,
            modifier = modifier,
            fixedWidth = fixedWidth
        )

        is InstallState.ReadyToInstall -> ActionPill(
            text = if (state.isUpdate) "Güncelle" else "Yükle",
            tone = if (state.isUpdate) PillTone.WARNING else PillTone.ACCENT,
            onClick = onClick,
            modifier = modifier,
            fixedWidth = fixedWidth
        )

        is InstallState.Downloading -> ActionPill(
            text = "İptal · ${state.progressPercent}%",
            tone = PillTone.NEUTRAL,
            onClick = onCancel,
            modifier = modifier,
            fixedWidth = fixedWidth
        )

        InstallState.Verifying -> ActionPill(
            text = "İptal",
            tone = PillTone.NEUTRAL,
            onClick = onCancel,
            modifier = modifier,
            fixedWidth = fixedWidth
        )

        InstallState.WaitingForWifi -> ActionPill(
            text = "Wi-Fi bekleniyor",
            tone = PillTone.NEUTRAL,
            onClick = onCancel,
            modifier = modifier,
            fixedWidth = fixedWidth
        )

        InstallState.NotInstalled, null -> ActionPill(
            text = if (available) "Kur" else "Yakında",
            tone = if (available) PillTone.ACCENT else PillTone.NEUTRAL,
            onClick = onClick,
            modifier = modifier,
            fixedWidth = fixedWidth,
            showPlus = available,
            enabled = available
        )
    }
}

@Composable
private fun ActionPill(
    text: String,
    tone: PillTone,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fixedWidth: Boolean = false,
    showPlus: Boolean = false,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(999.dp)
    val background = when (tone) {
        PillTone.ACCENT -> MaterialTheme.colorScheme.primary
        PillTone.POSITIVE -> DarkstoneColors.Emerald.copy(alpha = 0.14f)
        PillTone.WARNING -> DarkstoneColors.Amber.copy(alpha = 0.16f)
        PillTone.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant
    }
    val content = when (tone) {
        PillTone.ACCENT -> MaterialTheme.colorScheme.onPrimary
        PillTone.POSITIVE -> DarkstoneColors.Emerald
        PillTone.WARNING -> DarkstoneColors.Amber
        PillTone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier
            .height(32.dp)
            .then(if (fixedWidth) Modifier.width(104.dp) else Modifier.widthIn(min = 76.dp))
            .clip(shape)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = background,
        contentColor = content
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (showPlus) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
