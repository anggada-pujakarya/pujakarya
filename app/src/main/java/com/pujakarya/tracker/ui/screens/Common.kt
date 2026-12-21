@file:OptIn(ExperimentalMaterial3Api::class)

package com.pujakarya.tracker.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pujakarya.tracker.data.SheetRow
import com.pujakarya.tracker.ui.components.GradientTitle
import com.pujakarya.tracker.ui.t

/** Scrollable form page with a back arrow and a serif gradient title. */
@Composable
fun FormPage(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { GradientTitle(title, large = false) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, t("Back")) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp)
                // Comfortable reading width on tablets and unfolded foldables.
                .wrapContentWidth().widthIn(max = 680.dp),
        ) { content() }
    }
}

/**
 * A list that is one column on phones (including the folded cover screen) and two or three columns
 * on an unfolded foldable or tablet. Use [fullItem] for headers and messages that span the width.
 */
@Composable
fun AdaptiveList(modifier: Modifier = Modifier, state: LazyGridState = rememberLazyGridState(), content: LazyGridScope.() -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 340.dp),
        state = state,
        contentPadding = PaddingValues(bottom = 96.dp),
        modifier = modifier.fillMaxSize(),
        content = content,
    )
}

/**
 * Lazy grid cells lay their children on top of each other, so a header made of several pieces
 * (title, progress bar, chips, search) is wrapped in a Column to stack them in order.
 */
fun LazyGridScope.fullItem(key: Any? = null, content: @Composable LazyGridItemScope.() -> Unit) =
    item(key = key, span = { GridItemSpan(maxLineSpan) }) {
        val scope = this
        Column(Modifier.fillMaxWidth()) { scope.content() }
    }

@Composable
fun Hint(text: String) {
    Text(t(text), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** "Edited by … on …" under a record someone changed after adding it. */
@Composable
fun EditedLine(row: SheetRow) {
    if (row["Last Edited At"].isBlank()) return
    Text(
        t("Edited by {0} on {1}", row["Last Edited By"], row["Last Edited At"]),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

fun openUrl(context: Context, url: String) {
    val clean = url.trim().let { if (it.startsWith("http")) it else "https://$it" }
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(clean)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private val urlRegex = Regex("https?://\\S+")
fun firstUrl(text: String?): String? = text?.let { urlRegex.find(it)?.value?.trimEnd(')', ']', '.', ',') }

fun compact(n: Long?): String = when {
    n == null -> "–"
    n >= 1_000_000 -> String.format(java.util.Locale.US, "%.1fM", n / 1_000_000.0)
    n >= 10_000 -> "${n / 1000}K"
    n >= 1_000 -> String.format(java.util.Locale.US, "%.1fK", n / 1000.0)
    else -> n.toString()
}

/** The privacy rule (UU 27/2022), shown on forms that capture what people post. */
@Composable
fun PrivacyHint() {
    androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 4.dp))
    Hint("Write what people say, not who said it: no names, handles or phone numbers of members of the public.")
}

/**
 * When [link] is a YouTube or TikTok link, asks its platform for the title and thumbnail (free oEmbed, no key)
 * a moment after typing stops, and hands them to [onResult]. Other links are left alone.
 */
@Composable
fun LinkPreviewEffect(link: String, onPreview: (String, (com.pujakarya.tracker.data.LinkPreview) -> Unit) -> Unit, onResult: (com.pujakarya.tracker.data.LinkPreview) -> Unit) {
    androidx.compose.runtime.LaunchedEffect(link) {
        val url = firstUrl(link) ?: return@LaunchedEffect
        if (com.pujakarya.tracker.data.LinkPreviews.endpoint(url) == null) return@LaunchedEffect
        kotlinx.coroutines.delay(700)
        onPreview(url, onResult)
    }
}

/** The link's thumbnail, once its platform has sent one. Only shown on the form; the Sheet keeps the link. */
@Composable
fun LinkThumbnail(url: String) {
    if (url.isBlank()) return
    coil.compose.AsyncImage(
        model = url, contentDescription = null,
        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).height(160.dp).clip(MaterialTheme.shapes.medium),
    )
}
