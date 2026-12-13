package com.pujakarya.tracker.metrics

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await

/**
 * Reads insights screenshots on the phone with Google ML Kit (bundled model: free, offline, and it
 * works on phones without Google Play services). The images never leave the phone.
 */
object ScreenshotReader {
    /** Field → value from all the screenshots; the first screenshot that shows a field wins. */
    suspend fun read(context: Context, uris: List<Uri>): Map<String, String> {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val result = linkedMapOf<String, String>()
            for (uri in uris) {
                val text = recognizer.process(InputImage.fromFilePath(context, uri)).await()
                val lines = text.textBlocks.flatMap { it.lines }.mapNotNull { l ->
                    l.boundingBox?.let { b -> TextLine(l.text, b.left, b.top, b.right, b.bottom) }
                }
                MetricParser.parse(lines).forEach { (k, v) -> result.putIfAbsent(k, v) }
            }
            return result
        } finally {
            recognizer.close()
        }
    }
}
