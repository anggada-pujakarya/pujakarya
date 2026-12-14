package com.pujakarya.tracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.pujakarya.tracker.data.Photos
import java.io.File

/** A round profile photo, or the person's initials on the brand colour when there is none. */
@Composable
fun Avatar(photo: String, name: String, modifier: Modifier = Modifier, size: Dp = 40.dp, background: Color? = null, contentColor: Color? = null) {
    val file by produceState<File?>(null, photo) { value = Photos.file(photo) }
    Box(
        modifier.size(size).clip(CircleShape).background(background ?: MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (file != null) {
            AsyncImage(model = file, contentDescription = name, contentScale = ContentScale.Crop, modifier = Modifier.size(size))
        } else {
            Text(
                initials(name),
                color = contentColor ?: MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                fontSize = (size.value * 0.38f).sp,
                maxLines = 1,
            )
        }
    }
}

fun initials(name: String): String {
    val parts = name.substringBefore('@').split(' ', '.', '_', '-').filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2)
        else -> "${parts[0].first()}${parts[1].first()}"
    }.uppercase()
}

/** The signed-in person's photo with Change / Remove buttons. [onPick] gets the picked image, or null to remove. */
@Composable
fun ProfilePhotoEditor(photo: String, name: String, busy: Boolean, onPick: (android.net.Uri?) -> Unit) {
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) onPick(uri) }
    val pick = {
        picker.launch(
            androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }
    androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
        Box(contentAlignment = Alignment.Center) {
            Avatar(photo, name, Modifier.then(if (busy) Modifier else Modifier.clickableNoRipple(pick)), size = 72.dp)
            if (busy) androidx.compose.material3.CircularProgressIndicator(Modifier.size(72.dp), strokeWidth = 3.dp)
        }
        androidx.compose.foundation.layout.Spacer(Modifier.size(16.dp))
        androidx.compose.foundation.layout.Column {
            androidx.compose.material3.OutlinedButton(onClick = pick, enabled = !busy) {
                Text(com.pujakarya.tracker.ui.t(if (photo.isBlank()) "Add Photo" else "Change Photo"))
            }
            if (photo.isNotBlank()) {
                androidx.compose.material3.TextButton(onClick = { onPick(null) }, enabled = !busy) {
                    Text(com.pujakarya.tracker.ui.t("Remove Photo"))
                }
            }
        }
    }
}

private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier = this.clickable(onClick = onClick)
