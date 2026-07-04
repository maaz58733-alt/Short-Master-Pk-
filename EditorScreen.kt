package com.shortsmaster.ai.ui.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.shortsmaster.ai.ui.theme.*
import com.shortsmaster.ai.viewmodel.EditorViewModel
import com.shortsmaster.ai.viewmodel.TimelineClip

@Composable
fun EditorScreen(
    onOpenCaptions: () -> Unit,
    onOpenBgRemove: () -> Unit,
    vm: EditorViewModel = viewModel()
) {
    val state by vm.uiState.collectAsState()
    val context = LocalContext.current

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? -> uri?.let { vm.setVideoUri(it) } }

    val player = remember { ExoPlayer.Builder(context).build() }

    LaunchedEffect(state.videoUri) {
        state.videoUri?.let {
            player.setMediaItem(MediaItem.fromUri(it))
            player.prepare()
        }
    }

    LaunchedEffect(state.isPlaying) {
        if (state.isPlaying) player.play() else player.pause()
    }

    DisposableEffect(Unit) {
        onDispose { player.release() }
    }

    // Export progress dialog
    if (state.isExporting) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = SurfaceContainer,
            title = { Text("Exporting 1080×1920…", color = OnSurface, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    LinearProgressIndicator(
                        progress = { state.exportProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = EmeraldGreen,
                        trackColor = SurfaceContainerHigh
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${(state.exportProgress * 100).toInt()}% • 30fps MP4",
                        color = EmeraldGreen,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {}
        )
    }

    if (state.exportDone) {
        AlertDialog(
            onDismissRequest = { vm.dismissExportDone() },
            containerColor = SurfaceContainer,
            title = { Text("Export Complete ✓", color = EmeraldGreen, fontWeight = FontWeight.Bold) },
            text = { Text("1080×1920 30fps MP4 saved to Gallery → Movies/ShortsMasterAI", color = OnSurface) },
            confirmButton = {
                TextButton(onClick = { vm.dismissExportDone() }) {
                    Text("OK", color = EmeraldGreen)
                }
            }
        )
    }

    state.errorMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { vm.dismissError() },
            containerColor = SurfaceContainerHigh,
            title = { Text("Error", color = Color(0xFFFFB4AB)) },
            text = { Text(msg, color = OnSurface) },
            confirmButton = {
                TextButton(onClick = { vm.dismissError() }) {
                    Text("Dismiss", color = EmeraldGreen)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // ── Top App Bar ─────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(Color(0xCC000000))
                .drawLineBottom(0.5.dp, White10),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {}) {
                    Icon(Icons.Default.ArrowBack, contentDescription = null, tint = EmeraldFaint)
                }
                Text(
                    "PROJECT ALPHA",
                    color = EmeraldFaint,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    letterSpacing = 2.sp
                )
            }
            Button(
                onClick = { vm.exportVideo() },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.padding(end = 12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text("Export", color = Color(0xFF003919), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        // ── Video Preview (55%) ─────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.55f)
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (state.videoUri != null) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            this.player = player
                            useController = false
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.VideoFile,
                        contentDescription = null,
                        tint = EmeraldGreen.copy(alpha = 0.4f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Import a video to start editing", color = OnSurfaceVariant, fontSize = 14.sp)
                }
            }

            // Timestamp overlay
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .background(Color(0x80000000))
                    .border(0.5.dp, White5)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                val totalSec = state.totalDurationMs / 1000
                val playSec = state.playheadMs / 1000
                Text(
                    "%02d:%02d / %02d:%02d".format(playSec / 60, playSec % 60, totalSec / 60, totalSec % 60),
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }

            // Playback controls
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
                    .background(Color(0x66000000))
                    .border(0.5.dp, White10, RoundedCornerShape(24.dp))
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { vm.setPlayhead(0L) }) {
                    Icon(Icons.Default.SkipPrevious, null, tint = Color.White)
                }
                IconButton(onClick = { vm.setPlaying(!state.isPlaying) }) {
                    Icon(
                        if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        null,
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
                IconButton(onClick = { vm.setPlayhead(state.totalDurationMs) }) {
                    Icon(Icons.Default.SkipNext, null, tint = Color.White)
                }
            }
        }

        // ── Tool Bar ────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(SurfaceContainerLow)
                .border(0.5.dp, White5),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tools = listOf(
                Triple("Captions", "captions", Icons.Default.ClosedCaption),
                Triple("Text", "text", Icons.Default.Title),
                Triple("BG Remove", "bgremove", Icons.Default.AutoFixHigh),
                Triple("Crop", "crop", Icons.Default.CropFree),
                Triple("Split", "split", Icons.Default.ContentCut),
                Triple("Intro", "intro", Icons.Default.Movie)
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                tools.forEach { (label, key, icon) ->
                    val isActive = state.activeTool == key
                    Column(
                        modifier = Modifier
                            .width(64.dp)
                            .fillMaxHeight()
                            .clickable {
                                vm.setActiveTool(key)
                                when (key) {
                                    "captions" -> onOpenCaptions()
                                    "bgremove" -> onOpenBgRemove()
                                    "split" -> vm.splitAtPlayhead()
                                }
                            }
                            .drawBehind {
                                if (isActive) {
                                    drawLine(
                                        color = EmeraldGreen,
                                        start = Offset(0f, size.height - 2),
                                        end = Offset(size.width, size.height - 2),
                                        strokeWidth = 2.dp.toPx()
                                    )
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            icon,
                            contentDescription = label,
                            tint = if (isActive) EmeraldGreen else Secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            label,
                            color = if (isActive) EmeraldGreen else Secondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { videoPicker.launch("video/*") },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(0.5.dp, White10),
                shape = RoundedCornerShape(0.dp),
                modifier = Modifier.padding(end = 8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Default.UploadFile, null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Import", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // ── Timeline ────────────────────────────────────────────────────────
        TimelineSection(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.45f),
            clips = state.clips,
            playheadMs = state.playheadMs,
            totalDurationMs = state.totalDurationMs,
            selectedClipId = state.selectedClipId,
            onPlayheadChange = { vm.setPlayhead(it) },
            onClipSelect = { vm.selectClip(it) }
        )
    }
}

@Composable
private fun TimelineSection(
    modifier: Modifier,
    clips: List<TimelineClip>,
    playheadMs: Long,
    totalDurationMs: Long,
    selectedClipId: Int?,
    onPlayheadChange: (Long) -> Unit,
    onClipSelect: (Int?) -> Unit
) {
    val timelineFullWidthDp = 800.dp
    val scrollState = rememberScrollState()
    var timelineWidthPx by remember { mutableFloatStateOf(1f) }

    Column(
        modifier = modifier
            .background(Color(0xB3141414))
            .drawLineTop(0.5.dp, White10)
    ) {
        // Ruler
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .background(Color(0x4D000000))
                .drawLineBottom(0.5.dp, White5)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            val markers = listOf("00:00", "00:15", "00:30", "00:45", "01:00", "01:15", "01:30", "01:45", "02:00", "02:15")
            markers.forEach { marker ->
                Text(
                    marker,
                    color = Color(0x66C6C6C6),
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.width(78.dp)
                )
            }
        }

        // Tracks area
        Box(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(scrollState)
                .onGloballyPositioned { coords ->
                    timelineWidthPx = coords.size.width.toFloat().coerceAtLeast(1f)
                }
                .pointerInput(totalDurationMs, timelineWidthPx) {
                    detectTapGestures { offset ->
                        val fraction = (offset.x / timelineWidthPx).coerceIn(0f, 1f)
                        onPlayheadChange((fraction * totalDurationMs).toLong())
                    }
                }
        ) {
            Column(
                modifier = Modifier
                    .width(timelineFullWidthDp)
                    .fillMaxHeight()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Video track row
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                ) {
                    if (clips.isEmpty()) {
                        // Empty track placeholder
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(0.5.dp, White5)
                                .background(SurfaceContainerLow),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "NO VIDEO — Import to start",
                                color = Secondary.copy(0.4f),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    } else {
                        clips.forEach { clip ->
                            val startFraction = clip.startMs.toFloat() / totalDurationMs
                            val widthFraction = (clip.endMs - clip.startMs).toFloat() / totalDurationMs
                            val isSelected = clip.id == selectedClipId

                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(widthFraction)
                                    .offset(x = (startFraction * timelineFullWidthDp.value).dp)
                                    .background(SurfaceContainerHigh)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) EmeraldGreen else White10
                                    )
                                    .clickable { onClipSelect(clip.id) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    EmeraldGreen.copy(0.06f),
                                                    EmeraldGreen.copy(0.12f),
                                                    EmeraldGreen.copy(0.06f)
                                                )
                                            )
                                        )
                                )
                                // Left trim handle
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .width(5.dp)
                                        .fillMaxHeight()
                                        .background(Color(0xFFCC2200))
                                )
                                // Right trim handle
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .width(5.dp)
                                        .fillMaxHeight()
                                        .background(Color(0xFFCC2200))
                                )
                            }
                        }
                    }
                }

                // Audio/waveform track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .background(EmeraldGreen.copy(alpha = 0.04f))
                        .border(0.5.dp, EmeraldGreen.copy(alpha = 0.2f))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawWaveform(this)
                    }
                }
            }

            // Playhead
            if (totalDurationMs > 0) {
                val fraction = playheadMs.toFloat() / totalDurationMs
                val xOffset = fraction * timelineFullWidthDp.value
                Box(
                    modifier = Modifier
                        .offset(x = (xOffset - 1).dp)
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(EmeraldGreen)
                        .drawBehind {
                            val path = androidx.compose.ui.graphics.Path().apply {
                                moveTo(-4f, 0f)
                                lineTo(6f, 0f)
                                lineTo(1f, 10f)
                                close()
                            }
                            drawPath(path, EmeraldGreen)
                        }
                )
            }
        }
    }
}

private fun drawWaveform(scope: DrawScope) {
    val w = scope.size.width
    val h = scope.size.height
    val steps = 60
    val step = w / steps
    for (i in 0 until steps) {
        val x = i * step + step / 2f
        val amp = 0.15f + 0.7f * ((i * 7 + 3) % 10) / 10f
        scope.drawLine(
            color = EmeraldGreen.copy(alpha = 0.45f),
            start = Offset(x, h / 2 - h * amp / 2),
            end = Offset(x, h / 2 + h * amp / 2),
            strokeWidth = 1.5f
        )
    }
}

private fun Modifier.drawLineTop(width: Dp, color: Color): Modifier = drawBehind {
    drawLine(color, Offset(0f, 0f), Offset(size.width, 0f), width.toPx())
}

private fun Modifier.drawLineBottom(width: Dp, color: Color): Modifier = drawBehind {
    drawLine(color, Offset(0f, size.height), Offset(size.width, size.height), width.toPx())
}
