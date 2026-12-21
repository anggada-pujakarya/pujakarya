@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.pujakarya.tracker.ui.components

import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material3.AssistChip
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pujakarya.tracker.data.Records
import com.pujakarya.tracker.ui.I18n
import com.pujakarya.tracker.ui.t
import com.pujakarya.tracker.ui.theme.TitleGradientDark
import com.pujakarya.tracker.ui.theme.TitleGradientLight
import androidx.compose.ui.graphics.luminance
import com.pujakarya.tracker.ui.theme.Fraunces
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Large serif title with the logo's sky-to-slate fade. */
@Composable
fun GradientTitle(text: String, modifier: Modifier = Modifier, large: Boolean = true) {
    val style = if (large) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineSmall
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Text(t(text), modifier = modifier, style = style.copy(brush = if (dark) TitleGradientDark else TitleGradientLight))
}

@Composable
fun ScreenHeader(title: String, subtitle: String? = null, action: @Composable (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            GradientTitle(title)
            if (subtitle != null) {
                Text(t(subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        action?.invoke()
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        t(text).uppercase(I18n.locale),
        modifier = modifier.padding(top = 18.dp, bottom = 6.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.secondary,
    )
}

@Composable
fun RecordCard(
    title: String,
    meta: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    badge: String? = null,
    badge2: String? = null,
    icon: ImageVector? = null,
    leading: @Composable (() -> Unit)? = null,
    links: List<String> = emptyList(),
    footer: @Composable (() -> Unit)? = null,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Card(
        modifier = modifier.fillMaxWidth().then(
            if (onClick != null || onLongClick != null) Modifier.combinedClickable(onClick = { onClick?.invoke() }, onLongClick = onLongClick)
            else Modifier,
        ),
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(Modifier.padding(16.dp)) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(14.dp))
            } else if (icon != null) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp)) }
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title.ifBlank { t("Untitled") },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (badge2 != null) { Badge(badge2, MaterialTheme.colorScheme.tertiaryContainer); Spacer(Modifier.width(4.dp)) }
                    if (badge != null) Badge(badge)
                }
                Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!body.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(body, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                if (links.isNotEmpty()) { Spacer(Modifier.height(6.dp)); LinkChips(links) }
                footer?.let { Spacer(Modifier.height(8.dp)); it() }
            }
        }
    }
}

/**
 * Which client a record is for. Shows nothing until the Sheet's Clients tab has an active client,
 * so nothing changes for the team before clients are set up.
 */
@Composable
fun ClientPicker(clients: List<String>, selected: String, onSelect: (String) -> Unit) {
    val options = (clients + selected).filter { it.isNotBlank() }.distinct()
    if (options.isEmpty()) return
    SectionLabel("Client")
    ChoiceChips(options, selected, onSelect, allowNone = true)
    Spacer(Modifier.height(8.dp))
}

/** The small Edit action under a record the signed-in person may change. */
@Composable
fun EditAction(onEdit: () -> Unit) {
    TextButton(onClick = onEdit) { Text(t("Edit")) }
}

/** A short, readable name for a link: the platform, "Drive file", or the site's address. */
fun linkLabel(url: String): String {
    val host = runCatching { java.net.URI(url.trim()).host.orEmpty() }.getOrDefault("").lowercase().removePrefix("www.").removePrefix("m.")
    return when {
        host.endsWith("instagram.com") -> "Instagram"
        host.endsWith("tiktok.com") -> "TikTok"
        host.endsWith("youtube.com") || host == "youtu.be" -> "YouTube"
        host.endsWith("facebook.com") || host == "fb.watch" -> "Facebook"
        host == "x.com" || host.endsWith("twitter.com") -> "X"
        host.endsWith("linkedin.com") -> "LinkedIn"
        host.endsWith("threads.net") || host.endsWith("threads.com") -> "Threads"
        host == "drive.google.com" || host == "docs.google.com" -> t("Drive file")
        host.isNotBlank() -> host
        else -> t("Open link")
    }
}

/** Tappable chips that open each link (posts, references, Drive attachments) in its app or the browser. */
@Composable
fun LinkChips(links: List<String>, max: Int = 4) {
    val uri = LocalUriHandler.current
    val shown = links.map { it.trim() }.filter { it.startsWith("http://") || it.startsWith("https://") }.distinct()
    if (shown.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        shown.take(max).forEach { url ->
            AssistChip(
                onClick = { runCatching { uri.openUri(url) } },
                label = { Text(linkLabel(url), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, Modifier.size(16.dp)) },
            )
        }
        if (shown.size > max) {
            Text(t("+{0} more", shown.size - max), style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.CenterVertically))
        }
    }
}

@Composable
fun Badge(text: String, color: Color = MaterialTheme.colorScheme.secondaryContainer) {
    Surface(color = color, shape = RoundedCornerShape(50)) {
        Text(
            t(text),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@Composable
fun ChoiceChips(
    options: List<String>,
    selected: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    allowNone: Boolean = false,
) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { if (allowNone && option == selected) onSelect("") else onSelect(option) },
                label = { Text(t(option)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

@Composable
fun MultiChoiceChips(options: List<String>, selected: Set<String>, onChange: (Set<String>) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            val on = option in selected
            FilterChip(
                selected = on,
                onClick = { onChange(if (on) selected - option else selected + option) },
                label = { Text(t(option)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

@Composable
fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboard: KeyboardType = KeyboardType.Text,
    isError: Boolean = false,
    supporting: String? = null,
    password: Boolean = false,
) {
    OutlinedTextField(
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        value = value,
        onValueChange = onChange,
        label = { Text(t(label)) },
        placeholder = placeholder?.let { { Text(t(it)) } },
        singleLine = singleLine,
        minLines = minLines,
        isError = isError,
        supportingText = supporting?.let { { Text(t(it)) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        textStyle = MaterialTheme.typography.bodyLarge,
        shape = MaterialTheme.shapes.small,
        modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
    )
}

@Composable
fun DateField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(t(label)) },
            trailingIcon = { IconButton(onClick = { open = true }) { Icon(Icons.Outlined.CalendarMonth, t("Pick a date")) } },
            textStyle = MaterialTheme.typography.bodyLarge,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        )
        // Transparent layer so a tap anywhere on the field opens the picker.
        Box(Modifier.matchParentSize().padding(end = 48.dp).clickable { open = true })
    }
    if (open) {
        val initial = Records.parseDate(value)?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initial ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().format(Records.dateFmt))
                    }
                    open = false
                }) { Text(t("OK")) }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text(t("Cancel")) } },
        ) { DatePicker(state = state) }
    }
}

@Composable
fun SubmitButton(text: String, busy: Boolean, progress: String?, enabled: Boolean = true, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        Button(
            onClick = onClick,
            enabled = enabled && !busy,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = MaterialTheme.shapes.large,
        ) {
            if (busy) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(10.dp))
            }
            Text(t(if (busy) (progress ?: "Saving…") else text))
        }
    }
}

@Composable
fun EmptyState(title: String, message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(t(title), style = MaterialTheme.typography.titleLarge.copy(fontStyle = FontStyle.Italic, fontFamily = Fraunces))
        Spacer(Modifier.height(6.dp))
        Text(t(message), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = onAction) { Text(t(actionLabel)) }
        }
    }
}

@Composable
fun ErrorBanner(message: String, onRetry: (() -> Unit)? = null) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.CloudOff, null, tint = MaterialTheme.colorScheme.onErrorContainer)
            Spacer(Modifier.width(12.dp))
            Text(t(message), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
            if (onRetry != null) TextButton(onClick = onRetry) { Text(t("Retry")) }
        }
    }
}

fun todayLabel(): String = LocalDate.now().format(Records.dateFmt)
