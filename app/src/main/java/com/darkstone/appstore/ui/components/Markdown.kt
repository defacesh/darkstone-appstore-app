package com.darkstone.appstore.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import java.net.URI

/** README gibi Markdown metinlerini hafif bloklara ayırır. */
sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class Bullet(val text: String) : MarkdownBlock
    data class Code(val code: String, val language: String?) : MarkdownBlock
    data object Divider : MarkdownBlock
}

private val BULLET_REGEX = Regex("^[-*+]\\s+.*")
private val NUMBERED_REGEX = Regex("^\\d+[.)]\\s+.*")
private val IMAGE_REGEX = Regex("!\\[[^\\]]*]\\([^)]*\\)")
private val EMPTY_LINK_REGEX = Regex("\\[]\\([^)]*\\)")
private val HTML_COMMENT_REGEX = Regex("(?s)<!--.*?-->")
private val TOKEN_REGEX = Regex(
    "(\\*\\*[^*]+\\*\\*|__[^_]+__|`[^`]+`|\\[[^\\]]+]\\([^)]+\\))"
)

private val CODE_FENCE_REGEX = Regex("```[\\s\\S]*?```")
private val HTML_ANCHOR_REGEX = Regex(
    "<a\\s+[^>]*href=[\"']([^\"']+)[\"'][^>]*>(.*?)</a>",
    setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
)
private val HTML_IMG_REGEX = Regex("<img[^>]*>", RegexOption.IGNORE_CASE)
private val HTML_BR_REGEX = Regex("<br\\s*/?>", RegexOption.IGNORE_CASE)
private val HTML_CLOSING_BLOCK_REGEX =
    Regex("</(p|div|li|tr|table|section|article|h[1-6])>", RegexOption.IGNORE_CASE)
private val HTML_LIST_ITEM_REGEX = Regex("<li[^>]*>", RegexOption.IGNORE_CASE)
private val HTML_HEADING_OPEN_REGEX = Regex("<h([1-6])[^>]*>", RegexOption.IGNORE_CASE)
private val HTML_TAG_REGEX = Regex("<[^>]+>")

/**
 * README'lerdeki ham HTML'i Markdown'a çevirir: bağlantı, başlık, liste ve
 * satır sonları korunur; geri kalan etiketler metne zarar vermeden atılır.
 * Kod bloklarının içeriği olduğu gibi bırakılır.
 */
private fun stripHtml(source: String): String {
    val out = StringBuilder()
    var lastIndex = 0
    CODE_FENCE_REGEX.findAll(source).forEach { match ->
        out.append(cleanHtml(source.substring(lastIndex, match.range.first)))
        out.append(match.value)
        lastIndex = match.range.last + 1
    }
    out.append(cleanHtml(source.substring(lastIndex)))
    return out.toString()
}

private fun cleanHtml(text: String): String {
    var out = text
    out = HTML_IMG_REGEX.replace(out, "")
    out = HTML_ANCHOR_REGEX.replace(out) { match ->
        val href = match.groupValues[1]
        val label = HTML_TAG_REGEX.replace(match.groupValues[2], "").trim()
        if (label.isBlank()) "" else "[$label]($href)"
    }
    out = HTML_BR_REGEX.replace(out, "\n")
    out = HTML_CLOSING_BLOCK_REGEX.replace(out, "\n")
    out = HTML_LIST_ITEM_REGEX.replace(out, "- ")
    out = HTML_HEADING_OPEN_REGEX.replace(out) { match ->
        "#".repeat(match.groupValues[1].toIntOrNull() ?: 1) + " "
    }
    out = out
        .replace(Regex("<(b|strong)[^>]*>", RegexOption.IGNORE_CASE), "**")
        .replace(Regex("</(b|strong)>", RegexOption.IGNORE_CASE), "**")
        .replace(Regex("<code[^>]*>", RegexOption.IGNORE_CASE), "`")
        .replace(Regex("</code>", RegexOption.IGNORE_CASE), "`")
    out = HTML_TAG_REGEX.replace(out, "")
    out = decodeHtmlEntities(out)
    return out.replace(Regex("\n{3,}"), "\n\n")
}

private fun decodeHtmlEntities(text: String): String {
    var out = text
        .replace("&nbsp;", " ")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&mdash;", "—")
        .replace("&ndash;", "–")
        .replace("&hellip;", "…")
        .replace("&amp;", "&")
    out = Regex("&#(\\d+);").replace(out) { match ->
        match.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: match.value
    }
    return out
}

fun parseMarkdown(source: String): List<MarkdownBlock> {
    val normalized = stripHtml(source)
        .replace("\r\n", "\n")
        .replace('\r', '\n')
        .replace(HTML_COMMENT_REGEX, "")
    val blocks = mutableListOf<MarkdownBlock>()
    val paragraph = StringBuilder()
    val code = StringBuilder()
    var codeLanguage: String? = null
    var inCode = false

    fun flushParagraph() {
        if (paragraph.isNotBlank()) {
            blocks += MarkdownBlock.Paragraph(paragraph.toString().trim())
        }
        paragraph.clear()
    }

    normalized.lines().forEach { line ->
        val trimmed = line.trim()

        if (trimmed.startsWith("```")) {
            if (inCode) {
                blocks += MarkdownBlock.Code(code.toString().trimEnd(), codeLanguage)
                code.clear()
                codeLanguage = null
                inCode = false
            } else {
                flushParagraph()
                inCode = true
                codeLanguage = trimmed.removePrefix("```").trim().ifBlank { null }
            }
            return@forEach
        }
        if (inCode) {
            code.appendLine(line)
            return@forEach
        }

        when {
            trimmed.isEmpty() -> flushParagraph()
            trimmed.startsWith("#") -> {
                flushParagraph()
                val level = trimmed.takeWhile { it == '#' }.length.coerceIn(1, 3)
                val text = trimmed.drop(level).trim().trimEnd('#').trim()
                if (text.isNotEmpty()) blocks += MarkdownBlock.Heading(level, text)
            }
            trimmed.startsWith(">") -> {
                flushParagraph()
                val text = trimmed.removePrefix(">").trim()
                if (text.isNotEmpty()) blocks += MarkdownBlock.Paragraph(text)
            }
            trimmed == "---" || trimmed == "***" || trimmed == "___" -> {
                flushParagraph()
                if (blocks.lastOrNull() != MarkdownBlock.Divider) blocks += MarkdownBlock.Divider
            }
            BULLET_REGEX.matches(trimmed) -> {
                flushParagraph()
                blocks += MarkdownBlock.Bullet(trimmed.drop(1).trim())
            }
            NUMBERED_REGEX.matches(trimmed) -> {
                flushParagraph()
                blocks += MarkdownBlock.Bullet(trimmed)
            }
            else -> {
                if (paragraph.isNotEmpty()) paragraph.append(' ')
                paragraph.append(trimmed)
            }
        }
    }

    if (inCode && code.isNotBlank()) {
        blocks += MarkdownBlock.Code(code.toString().trimEnd(), codeLanguage)
    }
    flushParagraph()
    return blocks
}

@Composable
fun MarkdownBlockView(
    block: MarkdownBlock,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    baseUrl: String? = null
) {
    when (block) {
        is MarkdownBlock.Heading -> InlineText(
            text = block.text,
            style = when (block.level) {
                1 -> MaterialTheme.typography.headlineSmall
                2 -> MaterialTheme.typography.titleLarge
                else -> MaterialTheme.typography.titleMedium
            },
            baseUrl = baseUrl,
            modifier = modifier
        )

        is MarkdownBlock.Paragraph -> InlineText(
            text = block.text,
            style = MaterialTheme.typography.bodyMedium,
            baseUrl = baseUrl,
            modifier = modifier
        )

        is MarkdownBlock.Bullet -> Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "•",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            InlineText(
                text = block.text,
                style = MaterialTheme.typography.bodyMedium,
                baseUrl = baseUrl,
                modifier = Modifier.weight(1f)
            )
        }

        is MarkdownBlock.Code -> CodeBlock(
            block = block,
            modifier = modifier,
            compact = compact
        )

        MarkdownBlock.Divider -> HorizontalDivider(
            modifier = modifier.padding(vertical = 6.dp),
            color = MaterialTheme.colorScheme.outline
        )
    }
}

@Composable
private fun InlineText(
    text: String,
    style: TextStyle,
    baseUrl: String?,
    modifier: Modifier = Modifier
) {
    val linkColor = MaterialTheme.colorScheme.primary
    val codeBackground = MaterialTheme.colorScheme.surfaceVariant
    val annotated = remember(text, baseUrl, linkColor, codeBackground) {
        buildInlineMarkdown(text, baseUrl, linkColor, codeBackground)
    }
    Text(
        text = annotated,
        style = style,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

@Composable
private fun CodeBlock(
    block: MarkdownBlock.Code,
    modifier: Modifier,
    compact: Boolean
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            block.language?.takeIf { it.isNotBlank() }?.let { language ->
                Text(
                    text = language.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = block.code,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (compact) 8 else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.horizontalScroll(rememberScrollState())
            )
        }
    }
}

private fun buildInlineMarkdown(
    text: String,
    baseUrl: String?,
    linkColor: Color,
    codeBackground: Color
): AnnotatedString = buildAnnotatedString {
    val cleaned = text
        .replace(IMAGE_REGEX, "")
        .replace(EMPTY_LINK_REGEX, "")
    var lastIndex = 0

    TOKEN_REGEX.findAll(cleaned).forEach { match ->
        append(cleaned.substring(lastIndex, match.range.first))
        val token = match.value
        when {
            token.startsWith("**") || token.startsWith("__") -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(token.substring(2, token.length - 2))
                }
            }

            token.startsWith("`") -> {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = codeBackground
                    )
                ) {
                    append(token.trim('`'))
                }
            }

            token.startsWith("[") -> {
                val label = token.substringAfter('[').substringBefore("](")
                val rawUrl = token.substringAfter("](").substringBeforeLast(')')
                val resolved = resolveReadmeUrl(rawUrl, baseUrl)
                if (resolved != null) {
                    withLink(
                        LinkAnnotation.Url(
                            url = resolved,
                            styles = TextLinkStyles(
                                style = SpanStyle(
                                    color = linkColor,
                                    textDecoration = TextDecoration.Underline
                                )
                            )
                        )
                    ) {
                        append(label)
                    }
                } else {
                    append(label)
                }
            }

            else -> append(token)
        }
        lastIndex = match.range.last + 1
    }
    append(cleaned.substring(lastIndex))
}

/**
 * Göreli yolu README'nin çekildiği raw.githubusercontent.com tabanına göre
 * çözer. Çözülemeyen (ör. #bölüm) bağlantılar için null döner.
 */
fun resolveReadmeUrl(raw: String, baseUrl: String?): String? {
    val url = raw.trim()
    if (url.isBlank() || url.startsWith("#")) return null
    if (url.startsWith("http://") || url.startsWith("https://")) return url
    if (url.startsWith("mailto:") || url.startsWith("tel:")) return url
    if (baseUrl == null) return null
    return runCatching { URI(baseUrl).resolve(url).toString() }.getOrNull()
}
