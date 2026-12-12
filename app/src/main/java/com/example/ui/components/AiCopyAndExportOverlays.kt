package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.export.ExportedSlideResult
import com.example.model.AiCarouselCopyResult
import com.example.model.CarouselProject
import com.example.viewmodel.AiCopyUiState
import com.example.viewmodel.ExportUiState

private val TonePresets = listOf(
    "Minimalist Editorial",
    "Poetic 35mm Film",
    "Educational Guide",
    "Founder Story",
    "Warm & Casual"
)

private val PlatformPresets = listOf(
    "Instagram Carousel",
    "LinkedIn Carousel",
    "Instagram Stories"
)

@Composable
fun AiCopyInspectorPanel(
    slideCount: Int,
    state: AiCopyUiState,
    onGenerate: (topic: String, tone: String, platform: String) -> Unit,
    onApplyToSlides: (AiCarouselCopyResult, String?) -> Unit,
    onCaptionCopied: (String) -> Unit
) {
    val context = LocalContext.current
    var topic by remember { mutableStateOf("") }
    var selectedTone by remember { mutableStateOf(TonePresets.first()) }
    var selectedPlatform by remember { mutableStateOf(PlatformPresets.first()) }
    var selectedHook by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = topic,
            onValueChange = { topic = it.take(200) },
            label = { Text("Carousel topic or story") },
            placeholder = { Text("e.g., 5 quiet design lessons from Kyoto cafes") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_topic_input")
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(TonePresets) { tone ->
                FilterChip(
                    selected = selectedTone == tone,
                    onClick = { selectedTone = tone },
                    label = { Text(tone) }
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(PlatformPresets) { platform ->
                FilterChip(
                    selected = selectedPlatform == platform,
                    onClick = { selectedPlatform = platform },
                    label = { Text(platform) }
                )
            }
        }

        Button(
            onClick = { onGenerate(topic, selectedTone, selectedPlatform) },
            enabled = state !is AiCopyUiState.Loading && topic.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("generate_ai_copy_button")
        ) {
            if (state is AiCopyUiState.Loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Writing $slideCount slides...")
            } else {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generate Hooks, Slides & Caption")
            }
        }

        when (state) {
            is AiCopyUiState.Idle -> {
                Text(
                    text = "Gemini drafts slide-by-slide headlines, scroll-stopping hooks, and a ready-to-paste caption tailored to your $slideCount slides.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            is AiCopyUiState.Loading -> {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            is AiCopyUiState.Error -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            is AiCopyUiState.Success -> {
                val result = state.result
                if (result.hooks.isNotEmpty()) {
                    Text("Opening Hook Options", style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        result.hooks.forEach { hook ->
                            val isChosen = selectedHook == hook
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isChosen) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (isChosen) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedHook = if (isChosen) null else hook }
                            ) {
                                Text(
                                    text = hook,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onApplyToSlides(result, selectedHook) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("apply_ai_copy_button")
                    ) {
                        Text("Apply to Slides")
                    }
                    OutlinedButton(
                        onClick = {
                            val fullCaption = buildString {
                                append(result.caption)
                                if (result.hashtags.isNotEmpty()) {
                                    append("\n\n")
                                    append(result.hashtags.joinToString(" "))
                                }
                            }
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Folio Caption", fullCaption))
                            onCaptionCopied("Caption & hashtags copied")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Caption")
                    }
                }

                if (result.slides.isNotEmpty()) {
                    Text("Slide Outline", style = MaterialTheme.typography.labelLarge)
                    result.slides.forEach { slide ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "SLIDE %02d · %s".format(slide.slideIndex + 1, slide.headline),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (slide.body.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = slide.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SwipePreviewDialog(
    project: CarouselProject,
    onDismiss: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { project.slideCount.coerceIn(2, 10) })

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Swipe Preview", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "${project.title} · ${project.aspectRatioEnum.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close preview")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Instagram-style feed card preview
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "F",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                                Text("folio.studio", style = MaterialTheme.typography.titleSmall)
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "${pagerState.currentPage + 1}/${project.slideCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val slidePreviewWidth = when (project.aspectRatioEnum) {
                            com.example.model.AspectRatioOption.STORY_9_16 -> 220.dp
                            else -> 290.dp
                        }

                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxWidth()
                        ) { page ->
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                PanoramicArtboard(
                                    project = project,
                                    slideWidthDp = slidePreviewWidth,
                                    singleSlideIndex = page,
                                    interactive = false,
                                    showSeamGuides = false,
                                    modifier = Modifier.clip(RoundedCornerShape(10.dp))
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Pagination dots
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(project.slideCount) { dotIdx ->
                                val active = dotIdx == pagerState.currentPage
                                Box(
                                    modifier = Modifier
                                        .size(if (active) 7.dp else 5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) MaterialTheme.colorScheme.secondary
                                            else MaterialTheme.colorScheme.outlineVariant
                                        )
                                )
                            }
                        }

                        if (!project.caption.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = project.caption,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Swipe horizontally to check cross-frame continuity.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ExportProgressDialog(
    state: ExportUiState,
    onDismiss: () -> Unit
) {
    if (state is ExportUiState.Idle) return
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = { if (state !is ExportUiState.Exporting) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            when (state) {
                is ExportUiState.Exporting -> Text("Slicing High-Res Slides", style = MaterialTheme.typography.headlineSmall)
                is ExportUiState.Success -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Text("Exported to Gallery", style = MaterialTheme.typography.headlineSmall)
                }
                is ExportUiState.Error -> Text("Export Failed", style = MaterialTheme.typography.headlineSmall)
                is ExportUiState.Idle -> Unit
            }
        },
        text = {
            when (state) {
                is ExportUiState.Exporting -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Rendering slide ${state.current} of ${state.total} at crisp social resolution...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        LinearProgressIndicator(
                            progress = { state.current.toFloat() / state.total.coerceAtLeast(1).toFloat() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                is ExportUiState.Success -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Saved ${state.slides.size} seamlessly sliced PNG frames to Pictures/Folio.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        state.slides.take(5).forEach { item: ExportedSlideResult ->
                            Text(
                                text = "• Slide %02d — %s".format(item.slideNumber, item.fileName),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                is ExportUiState.Error -> {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                is ExportUiState.Idle -> Unit
            }
        },
        confirmButton = {
            when (state) {
                is ExportUiState.Success -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val uris = ArrayList(state.slides.map { it.uri })
                                val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                                    type = "image/png"
                                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Carousel Slides"))
                            }
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share")
                        }
                        Button(onClick = onDismiss) { Text("Done") }
                    }
                }
                is ExportUiState.Error -> Button(onClick = onDismiss) { Text("Close") }
                else -> Unit
            }
        }
    )
}
