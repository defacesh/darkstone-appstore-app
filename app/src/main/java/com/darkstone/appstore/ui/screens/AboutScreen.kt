package com.darkstone.appstore.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.darkstone.appstore.data.model.AppItem
import com.darkstone.appstore.ui.components.BrandMark
import com.darkstone.appstore.ui.components.StoreIcon
import com.darkstone.appstore.ui.theme.DarkstoneGradients

private const val ISSUES_URL = "https://github.com/defacesh/darkstone-appstore/issues"

private data class AboutFeature(val title: String, val description: String)

private data class AboutApp(
    val id: String,
    val name: String,
    val category: String,
    val description: String
)

private data class Faq(val question: String, val answer: String)

private val ABOUT_FEATURES = listOf(
    AboutFeature(
        "Sade ve hızlı deneyim",
        "Göz yormayan koyu tema ve kolay gezinme ile aradığınız uygulamayı saniyeler içinde bulun."
    ),
    AboutFeature(
        "Güvenli indirme",
        "Tüm uygulamalar kurulumdan önce otomatik olarak doğrulanır; sahte veya bozuk dosyalar engellenir."
    ),
    AboutFeature(
        "Otomatik güncelleme takibi",
        "Kurulu uygulamalarınız için yeni bir sürüm çıktığında anında görün ve tek dokunuşla güncelleyin."
    ),
    AboutFeature(
        "Akıllı bildirimler",
        "Sadece yeni bir güncelleme hazır olduğunda veya bir işlem tamamlandığında bildirim alırsınız; gereksiz mesaj kirliliği yoktur."
    ),
    AboutFeature(
        "Veri dostu",
        "İsterseniz indirmeleri yalnızca Wi-Fi bağlantısı ile sınırlandırabilir, biriken önbelleği tek tuşla temizleyebilirsiniz."
    ),
    AboutFeature(
        "Uygulama içi detaylar",
        "Ekran görüntülerini büyütüp inceleyebilir, sürüm notlarını ve uygulama kılavuzlarını doğrudan mağaza içinden okuyabilirsiniz."
    )
)

private val ABOUT_APPS = listOf(
    AboutApp(
        id = "hilal",
        name = "Hilal",
        category = "Yaşam",
        description = "Çevrimdışı Türkiye konumları, vakit bildirimleri, Zikirmatik ve tema desteği."
    ),
    AboutApp(
        id = "darkstone-downloader",
        name = "Darkstone Downloader",
        category = "Araçlar",
        description = "Yerel odaklı, hızlı Android dosya indirici."
    )
)

private val ABOUT_STEPS = listOf(
    "En güncel Darkstone App Store APK dosyasını Releases sayfasından indirin.",
    "İndirilen dosyaya dokunarak kurulumu başlatın (cihazınız ilk kez dış kaynaktan uygulama yüklüyorsa \"Bilinmeyen uygulamalara izin ver\" seçeneğini onaylamanızı isteyebilir).",
    "Uygulamayı açın ve Keşfet sekmesinden dilediğiniz uygulamayı kurun."
)

private val ABOUT_FAQS = listOf(
    Faq(
        question = "Uygulamalar ücretli mi veya reklam var mı?",
        answer = "Hayır. Darkstone App Store tamamen ücretsizdir, reklam içermez ve kullanıcı verisi toplamaz."
    ),
    Faq(
        question = "\"Başka kaynaktan yüklendi\" uyarısı ne anlama geliyor?",
        answer = "İlgili uygulama telefonunuza daha önce farklı bir kaynaktan kurulmuş demektir. Güncelleme sırasında çakışma olmaması için uygulamayı kaldırıp mağaza üzerinden yeniden kurabilirsiniz."
    ),
    Faq(
        question = "İndirmeler mobil verimi harcar mı?",
        answer = "Ayarlar → Yalnızca Wi-Fi seçeneğini açarak indirmelerin sadece kablosuz ağlarda yapılmasını sağlayabilirsiniz."
    )
)

@Composable
fun AboutScreen(
    storeVersion: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    apps: List<AppItem> = emptyList(),
    onOpenApp: (AppItem) -> Unit = {}
) {
    val uriHandler = LocalUriHandler.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(DarkstoneGradients.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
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
                Text(
                    text = "Hakkında",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BrandMark(size = 76)
                Text(
                    text = "Darkstone App Store",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AboutTag(
                        text = if (storeVersion.isBlank()) "Sürüm bilinmiyor" else "Sürüm $storeVersion"
                    )
                    AboutTag(text = "Android")
                }
                Text(
                    text = "Darkstone uygulamalarını tek yerden keşfetmenizi, güvenle indirmenizi ve her zaman güncel tutmanızı sağlayan hafif ve reklamsız Android uygulama mağazası.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        item {
            AboutSection(title = "Neler sunuyor?") {
                ABOUT_FEATURES.forEachIndexed { index, feature ->
                    if (index > 0) InsetDivider()
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = feature.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = feature.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            AboutSection(title = "Mağazadaki uygulamalar") {
                ABOUT_APPS.forEachIndexed { index, aboutApp ->
                    if (index > 0) InsetDivider()
                    val catalogApp = apps.firstOrNull { it.id == aboutApp.id }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (catalogApp != null) {
                                    Modifier.clickable { onOpenApp(catalogApp) }
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StoreIcon(
                            name = aboutApp.name,
                            iconUrl = catalogApp?.iconUrl,
                            size = 48
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = aboutApp.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "(${aboutApp.category})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = aboutApp.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            AboutSection(title = "Nasıl kurulur?") {
                ABOUT_STEPS.forEachIndexed { index, step ->
                    if (index > 0) InsetDivider()
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(999.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = step,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            AboutSection(title = "Sık sorulan sorular") {
                ABOUT_FAQS.forEachIndexed { index, faq ->
                    if (index > 0) InsetDivider()
                    FaqRow(faq = faq)
                }
            }
        }

        item {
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
                    Text(
                        text = "Destek ve iletişim",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Bir sorunla karşılaşırsanız veya öneriniz varsa GitHub üzerinden Issues bölümüyle iletişime geçebilirsiniz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { uriHandler.openUri(ISSUES_URL) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("GitHub Issues")
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Darkstone App Store",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
                Text(
                    text = "© 2026 Darkstone",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
private fun AboutTag(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AboutSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            modifier = Modifier.padding(start = 36.dp),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun FaqRow(faq: Faq) {
    var expanded by rememberSaveable(faq.question) { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "faq-chevron"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = faq.question,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = if (expanded) "Kapat" else "Aç",
                modifier = Modifier.rotate(rotation),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        AnimatedVisibility(visible = expanded) {
            Text(
                text = faq.answer,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun InsetDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 16.dp),
        color = Color.White.copy(alpha = 0.08f)
    )
}
