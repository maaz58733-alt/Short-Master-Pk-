package com.shortsmaster.ai.ui.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shortsmaster.ai.ui.theme.*
import com.shortsmaster.ai.viewmodel.CaptionsViewModel
import com.shortsmaster.ai.viewmodel.Language
import com.shortsmaster.ai.viewmodel.SupportedLanguages

private val captionStyles = listOf(
    "NEON MASTER" to true,
    "MINIMAL BOLD" to false,
    "RETRO FUTURE" to false,
    "ZENITH" to false,
    "TECHNO" to false,
    "GHOST" to false
)

@Composable
fun CaptionsScreen(
    onBack: () -> Unit,
    vm: CaptionsViewModel = viewModel()
) {
    val state by vm.uiState.collectAsState()
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var showMoreLangs by remember { mutableStateOf(false) }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        videoUri = uri
    }

    if (state.generationDone) {
        LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(3000)
            vm.dismissDone()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(Color(0xE6131313))
                .border(0.5.dp, White10),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = OnSurface)
                }
                Text(
                    "Auto Captions • 30+ Languages",
                    color = OnSurface,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
            TextButton(onClick = { vm.selectLanguage(SupportedLanguages.first { it.code == "en" }) }) {
                Text(
                    "RESET",
                    color = EmeraldDim,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    letterSpacing = 1.5.sp
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Language selector
            item {
                Text(
                    "SELECT SOURCE LANGUAGE",
                    color = OnSurfaceVariant,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    letterSpacing = 2.sp
                )
                Spacer(Modifier.height(12.dp))

                val displayedLangs = if (showMoreLangs) SupportedLanguages else SupportedLanguages.take(7)

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.height(if (showMoreLangs) 500.dp else 220.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(displayedLangs) { lang ->
                        LangItem(
                            lang = lang,
                            isSelected = state.selectedLanguage.code == lang.code,
                            onClick = { if (lang.available) vm.selectLanguage(lang) }
                        )
                    }
                    item {
                        Box(
                            modifier = Modifier
                                .height(52.dp)
                                .fillMaxWidth()
                                .background(SurfaceContainerLow)
                                .border(0.5.dp, White5)
                                .clickable { showMoreLangs = !showMoreLangs },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Language, null, tint = EmeraldGreen, modifier = Modifier.size(20.dp))
                                Text(
                                    if (showMoreLangs) "Show Less" else "30+ More",
                                    color = OnSurface,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }

            // Video pick (if none selected)
            if (videoUri == null) {
                item {
                    OutlinedButton(
                        onClick = { videoPicker.launch("video/*") },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(0.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldGreen.copy(0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldGreen)
                    ) {
                        Icon(Icons.Default.VideoFile, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Select Video to Transcribe", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Generate button
            item {
                Column {
                    Button(
                        onClick = {
                            val uri = videoUri
                            if (uri != null) vm.generateCaptions(uri)
                            else {}
                        },
                        enabled = !state.isGenerating && !state.isDownloadingModel && videoUri != null,
                        modifier = Modifier.fillMaxWidth().height(64.dp),
                        shape = RoundedCornerShape(0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldGreen,
                            disabledContainerColor = EmeraldGreen.copy(alpha = 0.3f)
                        )
                    ) {
                        if (state.isDownloadingModel) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "DOWNLOADING MODEL ${(state.downloadProgress * 100).toInt()}%",
                                    color = Color(0xFF003919),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                LinearProgressIndicator(
                                    progress = { state.downloadProgress },
                                    color = Color(0xFF003919),
                                    trackColor = Color(0xFF003919).copy(alpha = 0.3f),
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                )
                            }
                        } else if (state.isGenerating) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    color = Color(0xFF003919),
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Text("PROCESSING AUDIO…", color = Color(0xFF003919), fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Icon(Icons.Default.AutoFixHigh, null, tint = Color(0xFF003919))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "GENERATE CAPTIONS",
                                color = Color(0xFF003919),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                        }
                    }
                    Text(
                        "Offline AI • No internet needed after model download",
                        color = OnSurfaceVariant.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }

            // Generated captions
            if (state.captions.isNotEmpty()) {
                item {
                    Text(
                        "GENERATED CAPTIONS",
                        color = OnSurfaceVariant,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        letterSpacing = 2.sp
                    )
                }
                items(state.captions) { cap ->
                    val startSec = cap.startMs / 1000
                    val endSec = cap.endMs / 1000
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceContainerLow)
                            .border(0.5.dp, White5)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "%02d:%02d".format(startSec / 60, startSec % 60),
                            color = EmeraldGreen,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                        Text(cap.text, color = OnSurface, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Text(
                            "%02d:%02d".format(endSec / 60, endSec % 60),
                            color = OnSurfaceVariant,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Caption style gallery
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "CAPTION STYLE GALLERY",
                        color = OnSurfaceVariant,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        letterSpacing = 2.sp
                    )
                    Text("24 Templates", color = OnSurfaceVariant, fontSize = 12.sp)
                }
            }

            item {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.height(240.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(captionStyles) { (name, featured) ->
                        CaptionStyleCard(name = name, featured = featured)
                    }
                }
            }
        }

        // Bottom nav
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(Color(0xB30E0E0E))
                .border(0.5.dp, White10),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                Triple("GENERATE", Icons.Default.AutoFixHigh, true),
                Triple("TEMPLATES", Icons.Default.Style, false),
                Triple("EDITOR", Icons.Default.TextFields, false),
                Triple("CONFIG", Icons.Default.Settings, false)
            ).forEach { (label, icon, active) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Icon(icon, null, tint = if (active) EmeraldGreen else Secondary, modifier = Modifier.size(22.dp))
                    Text(label, color = if (active) EmeraldGreen else Secondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace, letterSpacing = 0.5.sp)
                }
            }
        }

        state.errorMessage?.let { msg ->
            AlertDialog(
                onDismissRequest = { vm.dismissError() },
                containerColor = SurfaceContainerHigh,
                title = { Text("Error", color = Color(0xFFFFB4AB)) },
                text = { Text(msg, color = OnSurface) },
                confirmButton = { TextButton(onClick = { vm.dismissError() }) { Text("OK", color = EmeraldGreen) } }
            )
        }
    }
}

@Composable
private fun LangItem(lang: Language, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(52.dp)
            .fillMaxWidth()
            .background(if (isSelected) SurfaceContainer else SurfaceContainerLow)
            .border(
                width = if (isSelected) 1.dp else 0.5.dp,
                color = if (isSelected) EmeraldGreen else White5
            )
            .clickable(enabled = lang.available, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(lang.flag, fontSize = 20.sp)
        Text(
            lang.displayName,
            color = if (lang.available) OnSurface else OnSurface.copy(0.4f),
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )
        if (isSelected) {
            Icon(Icons.Default.CheckCircle, null, tint = EmeraldGreen, modifier = Modifier.size(18.dp))
        }
        if (!lang.available) {
            Text("Soon", color = OnSurfaceVariant.copy(0.5f), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun CaptionStyleCard(name: String, featured: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .background(SurfaceContainerLow)
            .border(
                width = if (featured) 2.dp else 0.5.dp,
                color = if (featured) EmeraldGreen else White10
            )
            .clickable {},
        contentAlignment = Alignment.Center
    ) {
        Text(
            name,
            color = if (featured) EmeraldGreen else OnSurface.copy(0.6f),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 1.sp
        )
        if (featured) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .background(EmeraldGreen)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Text("Featured", color = Color(0xFF003919), fontSize = 8.sp, fontFamily = FontFamily.Monospace)
            }
            // Pulsing dot
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .size(6.dp)
                    .background(EmeraldGreen, CircleShape)
            )
        }
    }
}
