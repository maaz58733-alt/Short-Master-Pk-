package com.shortsmaster.ai.ui.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shortsmaster.ai.ui.theme.*
import com.shortsmaster.ai.viewmodel.BgRemoveViewModel

private val bgModes = listOf(
    Triple("AUTO", Icons.Default.CropFree, true),
    Triple("MANUAL", Icons.Default.Brush, false),
    Triple("CHROMA", Icons.Default.Layers, false),
    Triple("RESTORE", Icons.Default.SettingsBackupRestore, false)
)

@Composable
fun BgRemoveScreen(
    onBack: () -> Unit,
    vm: BgRemoveViewModel = viewModel()
) {
    val state by vm.uiState.collectAsState()

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { vm.setImage(it) }
    }

    state.errorMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { vm.dismissError() },
            containerColor = SurfaceContainerHigh,
            title = { Text("Error", color = Color(0xFFFFB4AB)) },
            text = { Text(msg, color = OnSurface) },
            confirmButton = {
                TextButton(onClick = { vm.dismissError() }) {
                    Text("OK", color = EmeraldGreen)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(Color(0xCC131313))
                .borderBottom(0.5.dp, White10),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = null, tint = EmeraldGreen)
                }
                Text(
                    "BG Remover",
                    color = EmeraldGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
            TextButton(onClick = {}) {
                Text("Export", color = OnSurface, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }
        }

        // Preview Zone with checkerboard transparency grid
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .drawCheckerboard(),
            contentAlignment = Alignment.Center
        ) {
            val displayBmp = state.resultBitmap ?: state.originalBitmap
            if (displayBmp != null) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight(0.8f)
                        .aspectRatio(9f / 16f)
                        .border(2.dp, EmeraldGreen.copy(alpha = 0.3f))
                ) {
                    Image(
                        bitmap = displayBmp.asImageBitmap(),
                        contentDescription = "Preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Progress bar at bottom
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(White10)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.33f)
                                .fillMaxHeight()
                                .background(EmeraldGreen)
                        )
                    }
                }
                // Corner brackets
                CornerBrackets(
                    modifier = Modifier
                        .fillMaxHeight(0.85f)
                        .aspectRatio(9f / 16f)
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Image,
                        contentDescription = null,
                        tint = EmeraldGreen.copy(0.4f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Import an image to remove background", color = OnSurfaceVariant, fontSize = 14.sp)
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = { imagePicker.launch("image/*") },
                        shape = RoundedCornerShape(0.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldGreen.copy(0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldGreen)
                    ) {
                        Icon(Icons.Default.UploadFile, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Select Image")
                    }
                }
            }
        }

        // Controls panel (glass bottom sheet style)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xB3131313))
                .borderTop(0.5.dp, White10)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Edge feathering row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "EDGE FEATHERING",
                            color = Secondary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp
                        )
                        Text(
                            "${state.edgeFeathering}px",
                            color = EmeraldGreen,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Slider(
                        value = state.edgeFeathering.toFloat(),
                        onValueChange = { vm.setEdgeFeathering(it.toInt()) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = EmeraldGreen,
                            activeTrackColor = EmeraldGreen,
                            inactiveTrackColor = SurfaceContainerHighest
                        )
                    )
                }
                Column(
                    modifier = Modifier
                        .background(Color(0x1A131313))
                        .border(0.5.dp, EmeraldGreen.copy(0.2f))
                        .padding(10.dp)
                        .clickable {},
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.AutoFixHigh, null, tint = EmeraldGreen, modifier = Modifier.size(22.dp))
                    Text("REFINE", color = EmeraldGreen, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                }
            }

            // Primary action button
            Button(
                onClick = {
                    if (state.originalBitmap != null) vm.removeBackground()
                    else imagePicker.launch("image/*")
                },
                enabled = !state.isProcessing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldGreen,
                    disabledContainerColor = EmeraldGreen.copy(0.3f)
                )
            ) {
                if (state.isProcessing) {
                    CircularProgressIndicator(
                        color = Color(0xFF003919),
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Text("PROCESSING…", color = Color(0xFF003919), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                } else {
                    Text(
                        if (state.originalBitmap == null) "IMPORT IMAGE" else "REMOVE BACKGROUND",
                        color = Color(0xFF003919),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 2.sp
                    )
                }
            }

            // Mode tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                bgModes.forEach { (label, icon, _) ->
                    val isActive = state.activeMode == label
                    Column(
                        modifier = Modifier
                            .clickable { vm.setMode(label) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            icon,
                            null,
                            tint = if (isActive) EmeraldGreen else Secondary.copy(0.5f),
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            label,
                            color = if (isActive) EmeraldGreen else Secondary.copy(0.5f),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CornerBrackets(modifier: Modifier) {
    Canvas(modifier = modifier) {
        val color = EmeraldGreen.copy(alpha = 0.5f)
        val stroke = 2.dp.toPx()
        val armLen = 24.dp.toPx()
        val w = size.width
        val h = size.height
        // top-left
        drawLine(color, Offset(0f, 0f), Offset(armLen, 0f), stroke)
        drawLine(color, Offset(0f, 0f), Offset(0f, armLen), stroke)
        // top-right
        drawLine(color, Offset(w, 0f), Offset(w - armLen, 0f), stroke)
        drawLine(color, Offset(w, 0f), Offset(w, armLen), stroke)
        // bottom-left
        drawLine(color, Offset(0f, h), Offset(armLen, h), stroke)
        drawLine(color, Offset(0f, h), Offset(0f, h - armLen), stroke)
        // bottom-right
        drawLine(color, Offset(w, h), Offset(w - armLen, h), stroke)
        drawLine(color, Offset(w, h), Offset(w, h - armLen), stroke)
    }
}

private fun Modifier.drawCheckerboard(): Modifier = this.then(
    Modifier.background(Color(0xFF0E0E0E))
).drawBehind {
    val cellSize = 20.dp.toPx()
    val cols = (size.width / cellSize).toInt() + 1
    val rows = (size.height / cellSize).toInt() + 1
    val lightColor = Color(0xFF131313)
    for (row in 0..rows) {
        for (col in 0..cols) {
            if ((row + col) % 2 != 0) {
                drawRect(
                    color = lightColor,
                    topLeft = Offset(col * cellSize, row * cellSize),
                    size = Size(cellSize, cellSize)
                )
            }
        }
    }
}

private fun Modifier.borderTop(width: Dp, color: Color): Modifier = this.drawBehind {
    drawLine(color, Offset(0f, 0f), Offset(size.width, 0f), width.toPx())
}

private fun Modifier.borderBottom(width: Dp, color: Color): Modifier = this.drawBehind {
    drawLine(color, Offset(0f, size.height), Offset(size.width, size.height), width.toPx())
}
