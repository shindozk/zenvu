package com.zenvu.app.shindozk.ui.sheets

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.zenvu.app.shindozk.data.Config
import com.zenvu.app.shindozk.export.ExportEstimator
import com.zenvu.app.shindozk.export.ExportProgressSnapshot
import com.zenvu.app.shindozk.export.ExportRunState
import com.zenvu.app.shindozk.ui.theme.LocalStudioStrings
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(
    config: Config,
    durationMs: Long,
    trimStartMs: Long,
    trimEndMs: Long,
    gpuLabel: String,
    previewSnapshot: Bitmap?,
    exportSnapshot: ExportProgressSnapshot,
    onUpdateExportConfig: (export1080p: Boolean, exportFps: Int) -> Unit,
    onStartExport: (durationCapMs: Long) -> Unit,
    onCancelExport: () -> Unit,
    onResetExportState: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val s = LocalStudioStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val spanMs = remember(durationMs, trimStartMs, trimEndMs) {
        val e = if (trimEndMs > trimStartMs + 500L) trimEndMs else durationMs
        max(4000L, e - trimStartMs)
    }

    var capMs by remember { mutableLongStateOf(0L) } // 0 = full selected span
    val effectiveMs = if (capMs > 0L) minOf(capMs, spanMs) else spanMs
    var tickElapsedMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(exportSnapshot.state, exportSnapshot.startedAtMs) {
        if (exportSnapshot.state == ExportRunState.RUNNING && exportSnapshot.startedAtMs > 0L) {
            while (true) {
                tickElapsedMs = (SystemClock.elapsedRealtime() - exportSnapshot.startedAtMs).coerceAtLeast(0L)
                delay(500L)
            }
        } else {
            tickElapsedMs = 0L
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        onStartExport(capMs)
    }

    fun triggerExport() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onStartExport(capMs)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
                            MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (exportSnapshot.state) {
                ExportRunState.RUNNING -> {
                    Text(
                        text = s.exportingTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = exportSnapshot.status.ifBlank { s.renderingStatus },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${exportSnapshot.percent}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (exportSnapshot.percent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            val elapsed = if (tickElapsedMs > 0L) {
                                tickElapsedMs
                            } else if (exportSnapshot.startedAtMs > 0L) {
                                SystemClock.elapsedRealtime() - exportSnapshot.startedAtMs
                            } else 0L
                            val etaText = if (exportSnapshot.percent in 6..98 && elapsed > 1200L) {
                                val rem = ((elapsed / exportSnapshot.percent.toFloat()) * (100 - exportSnapshot.percent)).roundToLong()
                                "${s.elapsedLabel}: ${ExportEstimator.formatDuration(elapsed)} · ${s.remainingLabel}: ~${ExportEstimator.formatDuration(rem)}"
                            } else {
                                "${s.elapsedLabel}: ${ExportEstimator.formatDuration(elapsed)} · OpenGL ES 3.0…"
                            }
                            Text(
                                text = etaText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onCancelExport,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_cancel_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.cancelExport)
                    }
                }

                ExportRunState.DONE -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = s.videoSavedGallery,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = exportSnapshot.displayPath.ifBlank { "Movies/Zenvu" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (exportSnapshot.uri != null) {
                            Button(
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "video/mp4"
                                        putExtra(Intent.EXTRA_STREAM, exportSnapshot.uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(share, s.shareChooserTitle))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_share_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(s.shareVideo)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                onResetExportState()
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_done_button")
                        ) {
                            Text(s.done)
                        }
                    }
                }

                ExportRunState.ERROR -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = s.exportFailed,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = exportSnapshot.status,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { triggerExport() },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(s.tryAgain)
                        }
                        OutlinedButton(
                            onClick = {
                                onResetExportState()
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(s.close)
                        }
                    }
                }

                ExportRunState.IDLE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (previewSnapshot != null && !previewSnapshot.isRecycled) {
                                Image(
                                    bitmap = previewSnapshot.asImageBitmap(),
                                    contentDescription = s.exportTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize()
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.MovieCreation,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.exportTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${config.getExportWidth()}×${config.getExportHeight()} · ${ExportEstimator.fpsOf(config)} fps · $gpuLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(s.resolution, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !config.export1080p,
                                onClick = { onUpdateExportConfig(false, config.exportFps) },
                                label = { Text("720p HD") }
                            )
                            FilterChip(
                                selected = config.export1080p,
                                onClick = { onUpdateExportConfig(true, config.exportFps) },
                                label = { Text("1080p Full HD") }
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(s.frameRate, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = config.exportFps != 60,
                                onClick = { onUpdateExportConfig(config.export1080p, 30) },
                                label = { Text("30 fps") }
                            )
                            FilterChip(
                                selected = config.exportFps == 60,
                                onClick = { onUpdateExportConfig(config.export1080p, 60) },
                                label = { Text(s.fluid60Fps) }
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(s.clipDuration, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = capMs == 0L,
                                onClick = { capMs = 0L },
                                label = { Text(s.fullDuration(ExportEstimator.formatDuration(spanMs))) }
                            )
                            FilterChip(
                                selected = capMs == 30_000L,
                                onClick = { capMs = 30_000L },
                                label = { Text("30 s") }
                            )
                            FilterChip(
                                selected = capMs == 60_000L,
                                onClick = { capMs = 60_000L },
                                label = { Text("60 s") }
                            )
                        }
                    }

                    val etaMs = remember(config.export1080p, config.exportFps, config.aspectRatio, effectiveMs) {
                        ExportEstimator.estimateMs(context, config, effectiveMs)
                    }
                    val estMb = remember(config.export1080p, config.exportFps, effectiveMs) {
                        val mbps = if (config.export1080p) (if (config.exportFps == 60) 14f else 10f) else (if (config.exportFps == 60) 8f else 5.5f)
                        max(1, ((effectiveMs / 1000f) * mbps / 8f).roundToInt())
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.estTime(ExportEstimator.formatDuration(etaMs)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "~$estMb MB · MP4 H.264",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Button(
                        onClick = { triggerExport() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("start_export_button")
                    ) {
                        Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.startMp4Export)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
