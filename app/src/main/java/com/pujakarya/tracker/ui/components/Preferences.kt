package com.pujakarya.tracker.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.pujakarya.tracker.ui.I18n
import com.pujakarya.tracker.ui.t
import kotlin.math.abs

val TextScales = listOf(0.85f, 0.92f, 1f, 1.12f, 1.25f, 1.4f)
private val TextScaleLabels = listOf("Smallest", "Small", "Default", "Large", "Larger", "Largest")

/** English / Bahasa Indonesia switch. */
@Composable
fun LanguageToggle(onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val options = listOf("en" to "English", "id" to "Bahasa Indonesia")
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        options.forEachIndexed { i, (code, label) ->
            SegmentedButton(
                selected = I18n.lang == code,
                onClick = { onChange(code) },
                shape = SegmentedButtonDefaults.itemShape(i, options.size),
                label = { Text(label, style = MaterialTheme.typography.labelLarge) },
            )
        }
    }
}

/** A segmented choice between a few (value, English label) options. */
@Composable
fun OptionRow(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { i, (value, label) ->
            SegmentedButton(
                selected = selected == value,
                onClick = { onSelect(value) },
                shape = SegmentedButtonDefaults.itemShape(i, options.size),
                label = { Text(t(label), style = MaterialTheme.typography.labelLarge, maxLines = 1) },
            )
        }
    }
}

/** Six steps from Smallest to Largest, applied on top of the phone's own font size. */
@Composable
fun TextSizeControl(scale: Float, onChange: (Float) -> Unit) {
    val current = TextScales.indices.minBy { abs(TextScales[it] - scale) }
    var step by remember(current) { mutableIntStateOf(current) }
    Column {
        Row(Modifier.fillMaxWidth()) {
            Text(t(TextScaleLabels[step]), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text("${(TextScales[step] * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
        }
        Slider(
            value = step.toFloat(),
            onValueChange = { step = it.toInt() },
            onValueChangeFinished = { onChange(TextScales[step]) },
            valueRange = 0f..(TextScales.size - 1).toFloat(),
            steps = TextScales.size - 2,
        )
        Row(Modifier.fillMaxWidth()) {
            Text(t("Smallest"), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
            Text(t("Largest"), style = MaterialTheme.typography.labelSmall)
        }
        Text(
            t("The quick brown fox jumps over the lazy dog."),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

private fun isIgnoringBatteryOptimizations(context: Context): Boolean =
    context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)

/**
 * Chinese OEM skins and Samsung put background apps to sleep, which delays WorkManager reminders.
 * This asks Android to exempt PUJAKARYA, with a fallback to the app's own settings page.
 */
@SuppressLint("BatteryLife")
@Composable
fun BackgroundReminderCard() {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(isIgnoringBatteryOptimizations(context)) }
    LifecycleResumeEffect(Unit) {
        allowed = isIgnoringBatteryOptimizations(context)
        onPauseOrDispose { }
    }
    Column {
        if (allowed) {
            Text(t("Background reminders are allowed."), style = MaterialTheme.typography.bodyMedium)
        } else {
            Text(
                t("Some phones (Xiaomi, Oppo, Vivo, Realme, Samsung) stop apps in the background. Allow PUJAKARYA to run so reminders and approvals arrive on time."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = {
                    val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
                    runCatching { context.startActivity(direct) }.onFailure {
                        runCatching { context.startActivity(appDetails(context)) }
                    }
                },
                modifier = Modifier.padding(top = 6.dp),
            ) { Text(t("Allow background reminders")) }
        }
        TextButton(onClick = { runCatching { context.startActivity(appDetails(context)) } }) { Text(t("Battery settings")) }
    }
}

private fun appDetails(context: Context) =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))

