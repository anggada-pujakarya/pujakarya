package com.pujakarya.tracker.ui.components

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.pujakarya.tracker.ui.t

const val MB = 1024L * 1024L

fun fileSize(context: Context, uri: Uri): Long {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
        if (c.moveToFirst() && !c.isNull(0)) return c.getLong(0)
    }
    return -1L
}

fun isVideo(context: Context, uri: Uri) = context.contentResolver.getType(uri)?.startsWith("video/") == true

/**
 * Pick images and/or videos, preview them, and drop any file over [maxBytes] with a message.
 * [kind] is "Image", "Video" or anything else for both.
 */
@Composable
fun MediaPicker(
    media: List<Uri>,
    onChange: (List<Uri>) -> Unit,
    kind: String,
    enabled: Boolean,
    maxBytes: Long? = null,
) {
    val context = LocalContext.current
    var rejected by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val tooBig = if (maxBytes == null) emptyList() else uris.filter { fileSize(context, it) > maxBytes }
        rejected = if (tooBig.isEmpty()) null else t("{0} file(s) over {1} MB were left out.", tooBig.size, maxBytes!! / MB)
        onChange((media + (uris - tooBig.toSet())).distinct())
    }
    Column {
        OutlinedButton(
            onClick = {
                val type = when (kind) {
                    "Image" -> ActivityResultContracts.PickVisualMedia.ImageOnly
                    "Video" -> ActivityResultContracts.PickVisualMedia.VideoOnly
                    else -> ActivityResultContracts.PickVisualMedia.ImageAndVideo
                }
                picker.launch(PickVisualMediaRequest(type))
            },
            enabled = enabled,
        ) {
            Icon(Icons.Outlined.AddPhotoAlternate, null)
            Spacer(Modifier.width(8.dp))
            Text(
                t(when (kind) { "Image" -> "Choose images"; "Video" -> "Choose videos"; else -> "Attach images or videos" }) +
                    (maxBytes?.let { t(" (max {0} MB each)", it / MB) } ?: ""),
            )
        }
        rejected?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        if (media.isNotEmpty()) {
            LazyRow(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(media) { uri ->
                    Box(Modifier.size(96.dp).clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surfaceVariant)) {
                        if (isVideo(context, uri)) {
                            Icon(Icons.Outlined.Videocam, null, Modifier.align(Alignment.Center).size(36.dp), tint = MaterialTheme.colorScheme.primary)
                        } else {
                            AsyncImage(model = uri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                        IconButton(onClick = { onChange(media - uri) }, modifier = Modifier.align(Alignment.TopEnd).size(28.dp)) {
                            Icon(Icons.Outlined.Close, t("Remove"), tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
            Row { TextButton(onClick = { onChange(emptyList()) }) { Text(t("Clear {0} selected", media.size)) } }
        }
    }
}
