package com.darkstone.appstore.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.darkstone.appstore.R

/** Darkstone mağaza markası: katalog logosu, squircle çerçeve içinde. */
@Composable
fun BrandMark(size: Int = 32, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape((size * 0.24f).dp)
    Image(
        painter = painterResource(R.drawable.store_logo),
        contentDescription = "Darkstone App Store",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size.dp)
            .clip(shape)
            .border(1.dp, Color.White.copy(alpha = 0.12f), shape)
    )
}
