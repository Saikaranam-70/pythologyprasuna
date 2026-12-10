package com.kqm.jss.ui.screens.reader

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.kqm.jss.R
import com.kqm.jss.data.local.BookmarkEntity
import com.kqm.jss.data.local.NoteEntity
import com.kqm.jss.data.local.ReaderSettings
import com.kqm.jss.data.local.ReaderSurfaceMode
import com.kqm.jss.ui.viewmodel.ReaderSessionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

private val TopHalfShape: Shape = GenericShape { size, _ ->
    val midY = size.height * 0.5f
    moveTo(0f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, midY)
    lineTo(0f, midY)
    close()
}

private val BottomHalfShape: Shape = GenericShape { size, _ ->
    val midY = size.height * 0.5f
    moveTo(0f, midY)
    lineTo(size.width, midY)
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
}

private val FlipPageAnimSpec = tween<Float>(durationMillis = 520, easing = FastOutSlowInEasing)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookReaderScreen(
    state: ReaderSessionState,
    settings: ReaderSettings,
    bookmarks: List<BookmarkEntity>,
    notes: List<NoteEntity>,
    onBack: () -> Unit,
    onPageChanged: (Int, Int) -> Unit,
    onUpdateSettings: (ReaderSettings) -> Unit,
    onToggleFullscreen: () -> Unit,
    onAddBookmark: (String) -> Unit,
    onAddNote: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    var showSettingsSheet by remember { mutableStateOf(false) }
    var showTocNotesSheet by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var noteDraft by remember { mutableStateOf("") }
    var hasFlippedOnce by remember(state.bookId) { mutableStateOf(false) }

    val pdfFile = remember(state.contentBytes, state.format) {
        if (state.format.equals("PDF", ignoreCase = true) && state.contentBytes != null) {
            File(context.cacheDir, "render_${state.bookId}.pdf").apply {
                writeBytes(state.contentBytes)
            }
        } else null
    }

    val pdfHolder = remember(pdfFile) {
        if (pdfFile != null) {
            runCatching {
                val fd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(fd)
                PdfSessionHolder(fd, renderer)
            }.getOrNull()
        } else null
    }

    DisposableEffect(pdfFile, pdfHolder) {
        onDispose {
            pdfHolder?.close()
            pdfFile?.delete()
        }
    }

    val isPdf = state.format.equals("PDF", ignoreCase = true)
    val contentReady = !state.isLoading && state.errorMessage == null && (!isPdf || pdfHolder != null)
    val totalPages = if (isPdf) {
        (pdfHolder?.pageCount ?: state.totalPages).coerceAtLeast(1)
    } else {
        state.epubPages.size.coerceAtLeast(1)
    }

    val pagerState = rememberPagerState(
        initialPage = state.currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0)),
        pageCount = { totalPages }
    )

    LaunchedEffect(pagerState.currentPageOffsetFraction, pagerState.currentPage) {
        if (pagerState.currentPage > 0 || abs(pagerState.currentPageOffsetFraction) > 0.08f) {
            hasFlippedOnce = true
        }
    }

    var isInitialPositionSettled by remember(state.bookId) { mutableStateOf(false) }

    // Restore saved reading page once PDF renderer pageCount is resolved before saving progress
    LaunchedEffect(contentReady, totalPages) {
        if (contentReady && !isInitialPositionSettled) {
            val target = state.currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
            if (pagerState.currentPage != target) {
                pagerState.scrollToPage(target)
            }
            isInitialPositionSettled = true
        }
    }

    LaunchedEffect(contentReady, isInitialPositionSettled, pagerState.settledPage, totalPages) {
        if (contentReady && isInitialPositionSettled) {
            onPageChanged(pagerState.settledPage, totalPages)
        }
    }

    // Pre-render adjacent PDF pages off the main thread so 3D page flips never stall
    LaunchedEffect(contentReady, pagerState.settledPage, settings.surfaceMode) {
        if (contentReady && isPdf && pdfHolder != null) {
            val cur = pagerState.settledPage
            launch(Dispatchers.IO) {
                if (cur + 1 < totalPages) pdfHolder.renderPage(cur + 1, settings.surfaceMode)
                if (cur - 1 >= 0) pdfHolder.renderPage(cur - 1, settings.surfaceMode)
            }
        }
    }

    val stageBgColor = when (settings.surfaceMode) {
        ReaderSurfaceMode.DAY -> Color(0xFFE6DFD3)
        ReaderSurfaceMode.SEPIA -> Color(0xFFD9C9AB)
        ReaderSurfaceMode.NIGHT -> Color(0xFF090D14)
    }
    val cardBgColor = when (settings.surfaceMode) {
        ReaderSurfaceMode.DAY -> Color(0xFFFAF7F2)
        ReaderSurfaceMode.SEPIA -> Color(0xFFF3E9D2)
        ReaderSurfaceMode.NIGHT -> Color(0xFF121823)
    }
    val fgColor = when (settings.surfaceMode) {
        ReaderSurfaceMode.DAY -> Color(0xFF18202C)
        ReaderSurfaceMode.SEPIA -> Color(0xFF3B2F23)
        ReaderSurfaceMode.NIGHT -> Color(0xFFDFD8CC)
    }
    val chromeBgColor = when (settings.surfaceMode) {
        ReaderSurfaceMode.DAY -> Color(0xFFF6F1E8)
        ReaderSurfaceMode.SEPIA -> Color(0xFFEFE2C6)
        ReaderSurfaceMode.NIGHT -> Color(0xFF0F141D)
    }
    val cardBorderColor = when (settings.surfaceMode) {
        ReaderSurfaceMode.DAY -> Color(0xFFDAD1C2)
        ReaderSurfaceMode.SEPIA -> Color(0xFFCBB894)
        ReaderSurfaceMode.NIGHT -> Color(0xFF232D3F)
    }

    fun flipToPage(target: Int) {
        val clamped = target.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
        if (clamped == pagerState.currentPage) return
        hasFlippedOnce = true
        scope.launch {
            pagerState.animateScrollToPage(page = clamped, animationSpec = FlipPageAnimSpec)
        }
    }

    Scaffold(
        containerColor = stageBgColor,
        topBar = {
            if (!state.isFullScreen) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = chromeBgColor,
                        titleContentColor = fgColor
                    ),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = fgColor)
                        }
                    },
                    title = {
                        Text(
                            state.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium
                        )
                    },
                    actions = {
                        if (!isPdf) {
                            IconButton(onClick = { showSearchDialog = true }) {
                                Icon(Icons.Default.Search, contentDescription = "Search", tint = fgColor)
                            }
                        }
                        IconButton(onClick = { onAddBookmark("Page ${pagerState.currentPage + 1}") }) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = "Bookmark", tint = fgColor)
                        }
                        IconButton(onClick = { showTocNotesSheet = true }) {
                            Icon(Icons.Default.MenuBook, contentDescription = "Notes", tint = fgColor)
                        }
                        IconButton(onClick = { showSettingsSheet = true }) {
                            Icon(Icons.Default.Tune, contentDescription = "Display", tint = fgColor)
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (!state.isFullScreen) {
                Surface(color = chromeBgColor, tonalElevation = 2.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { flipToPage(pagerState.currentPage - 1) },
                            enabled = pagerState.currentPage > 0
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Previous page", tint = fgColor)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "Page ${pagerState.currentPage + 1} of $totalPages",
                                color = fgColor,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                "Swipe up to flip • Tap center to read full",
                                color = fgColor.copy(alpha = 0.62f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Row {
                            IconButton(onClick = onToggleFullscreen) {
                                Icon(Icons.Default.Fullscreen, contentDescription = "Fullscreen", tint = fgColor)
                            }
                            IconButton(
                                onClick = { flipToPage(pagerState.currentPage + 1) },
                                enabled = pagerState.currentPage < totalPages - 1
                            ) {
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Next page", tint = fgColor)
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(stageBgColor)
                .padding(padding)
                .pointerInput(totalPages, pagerState.currentPage) {
                    detectTapGestures { offset ->
                        val w = size.width
                        val h = size.height
                        when {
                            (offset.x < w * 0.20f || offset.y < h * 0.16f) && pagerState.currentPage > 0 ->
                                flipToPage(pagerState.currentPage - 1)
                            (offset.x > w * 0.80f || offset.y > h * 0.84f) && pagerState.currentPage < totalPages - 1 ->
                                flipToPage(pagerState.currentPage + 1)
                            else -> onToggleFullscreen()
                        }
                    }
                }
        ) {
            when {
                state.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                state.errorMessage != null -> Text(
                    state.errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                )
                else -> {
                    val flingBehavior = PagerDefaults.flingBehavior(
                        state = pagerState,
                        snapPositionalThreshold = 0.24f,
                        snapAnimationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )

                    VerticalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        flingBehavior = flingBehavior,
                        modifier = Modifier.fillMaxSize()
                    ) { pageIdx ->
                        val pdfBitmap by produceState<Bitmap?>(
                            initialValue = null,
                            pdfHolder,
                            pageIdx,
                            settings.surfaceMode,
                            isPdf
                        ) {
                            value = if (isPdf && pdfHolder != null) {
                                pdfHolder.renderPage(pageIdx, settings.surfaceMode)
                            } else {
                                null
                            }
                        }

                        Way2NewsFlipPage(
                            pagerState = pagerState,
                            pageIdx = pageIdx,
                            pageCount = totalPages
                        ) {
                            ReaderPageSheet(
                                isPdf = isPdf,
                                pdfBitmap = pdfBitmap,
                                epubText = state.epubPages.getOrElse(pageIdx) { "" },
                                pageIdx = pageIdx,
                                totalPages = totalPages,
                                cardBgColor = cardBgColor,
                                fgColor = fgColor,
                                borderColor = cardBorderColor,
                                settings = settings
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = !hasFlippedOnce && pagerState.currentPage == 0 && totalPages > 1,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 18.dp)
                    ) {
                        FlipUpHintPill()
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        ModalBottomSheet(onDismissRequest = { showSettingsSheet = false }) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Reading Display", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReaderSurfaceMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.surfaceMode == mode,
                            onClick = { onUpdateSettings(settings.copy(surfaceMode = mode)) },
                            label = { Text(mode.name) }
                        )
                    }
                }
                if (!isPdf) {
                    Text("Font Size: ${settings.fontSizeSp}sp")
                    Slider(
                        value = settings.fontSizeSp.toFloat(),
                        onValueChange = { onUpdateSettings(settings.copy(fontSizeSp = it.toInt())) },
                        valueRange = 14f..26f
                    )
                    Text("Line Spacing: ${"%.1f".format(settings.lineSpacing)}x")
                    Slider(
                        value = settings.lineSpacing,
                        onValueChange = { onUpdateSettings(settings.copy(lineSpacing = it)) },
                        valueRange = 1.2f..1.8f
                    )
                }
            }
        }
    }

    if (showTocNotesSheet) {
        ModalBottomSheet(onDismissRequest = { showTocNotesSheet = false }) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Bookmarks (${bookmarks.size}) & Notes (${notes.size})", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    label = { Text("Note for Page ${pagerState.currentPage + 1}") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = {
                    onAddNote(noteDraft)
                    noteDraft = ""
                }) { Text("Save Note") }
                notes.take(5).forEach { n ->
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(n.location, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                            Text(n.noteText, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (showSearchDialog) {
        AlertDialog(
            onDismissRequest = { showSearchDialog = false },
            title = { Text("Search Inside Book") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = searchQuery, onValueChange = { searchQuery = it }, label = { Text("Keyword") })
                    val matchIdx = state.epubPages.indexOfFirst { searchQuery.isNotBlank() && it.contains(searchQuery, ignoreCase = true) }
                    if (searchQuery.isNotBlank()) {
                        Text(if (matchIdx >= 0) "Match on Page ${matchIdx + 1}" else "No match found")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val matchIdx = state.epubPages.indexOfFirst { searchQuery.isNotBlank() && it.contains(searchQuery, ignoreCase = true) }
                    if (matchIdx >= 0) flipToPage(matchIdx)
                    showSearchDialog = false
                }) { Text("Go") }
            }
        )
    }
}

/**
 * Splits each page cleanly at its horizontal center crease and rotates the active half around
 * the horizontal center axis (Way2News / Flipboard vertical 3D flip), keeping adjacent pages
 * stacked underneath with dynamic hinge & fold shadows.
 */
@Composable
private fun Way2NewsFlipPage(
    pagerState: PagerState,
    pageIdx: Int,
    pageCount: Int,
    content: @Composable () -> Unit
) {
    val currentPosition = pagerState.currentPage + pagerState.currentPageOffsetFraction
    val pageOffset = (pageIdx - currentPosition).coerceIn(-1.25f, 1.25f)

    if (abs(pageOffset) > 1.05f) {
        Box(modifier = Modifier.fillMaxSize())
        return
    }

    val absOffset = abs(pageOffset).coerceIn(0f, 1f)
    val zOrder = (1f - absOffset) + (if (absOffset < 0.5f) 0.01f else -0.01f)
    val isTransitioning = absOffset >= 0.002f
    val cameraDist = 20f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(zOrder)
            .graphicsLayer {
                translationY = -pageOffset * size.height
            }
    ) {
        if (!isTransitioning) {
            content()
        } else {
            val topVisible = pageOffset <= 0.5f
            val bottomVisible = pageOffset >= -0.5f

            val topRotationX = if (pageOffset > 0f && pageOffset <= 0.5f) {
                pageOffset * 180f
            } else {
                0f
            }
            val bottomRotationX = if (pageOffset < 0f && pageOffset >= -0.5f) {
                pageOffset * 180f
            } else {
                0f
            }

            // Dynamic crease lighting: tilting half darkens gently into depth; stationary half
            // beneath an unfolding/folding sheet receives a soft cast shadow from the hinge.
            val topShadowAlpha = when {
                pageOffset in 0f..0.5f -> (pageOffset / 0.5f) * 0.34f
                pageOffset in -1f..-0.5f -> (((-pageOffset) - 0.5f) / 0.5f) * 0.54f
                else -> 0f
            }.coerceIn(0f, 0.58f)

            val bottomShadowAlpha = when {
                pageOffset in -0.5f..0f -> ((-pageOffset) / 0.5f) * 0.34f
                pageOffset in 0.5f..1f -> ((pageOffset - 0.5f) / 0.5f) * 0.54f
                else -> 0f
            }.coerceIn(0f, 0.58f)

            if (topVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            clip = true
                            shape = TopHalfShape
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                            rotationX = topRotationX
                            cameraDistance = cameraDist
                        }
                ) {
                    content()
                    if (topShadowAlpha > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.5f)
                                .align(Alignment.TopCenter)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = topShadowAlpha * 0.45f),
                                            Color.Black.copy(alpha = topShadowAlpha)
                                        )
                                    )
                                )
                        )
                    }
                    // Subtle hinge crease along bottom of top half
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .align(Alignment.Center)
                            .background(Color.Black.copy(alpha = 0.14f))
                    )
                }
            }

            if (bottomVisible && pageIdx < pageCount) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            clip = true
                            shape = BottomHalfShape
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                            rotationX = bottomRotationX
                            cameraDistance = cameraDist
                        }
                ) {
                    content()
                    if (bottomShadowAlpha > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.5f)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = bottomShadowAlpha),
                                            Color.Black.copy(alpha = bottomShadowAlpha * 0.40f)
                                        )
                                    )
                                )
                        )
                    }
                    // Crisp highlight/crease along top of bottom half
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .align(Alignment.Center)
                            .background(Color.White.copy(alpha = 0.22f))
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderPageSheet(
    isPdf: Boolean,
    pdfBitmap: Bitmap?,
    epubText: String,
    pageIdx: Int,
    totalPages: Int,
    cardBgColor: Color,
    fgColor: Color,
    borderColor: Color,
    settings: ReaderSettings
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(14.dp),
            color = cardBgColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 4.dp
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (isPdf) {
                    if (pdfBitmap != null) {
                        Image(
                            bitmap = pdfBitmap.asImageBitmap(),
                            contentDescription = "Page ${pageIdx + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                        )
                    } else {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(R.drawable.kqm_logo),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(210.dp)
                                .align(Alignment.Center)
                                .alpha(0.055f)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = settings.marginDp.dp, vertical = 22.dp)
                        ) {
                            Text(
                                text = epubText,
                                color = fgColor,
                                fontFamily = FontFamily.Serif,
                                fontSize = settings.fontSizeSp.sp,
                                lineHeight = (settings.fontSizeSp * settings.lineSpacing).sp
                            )
                        }
                    }
                }

                // Subtle footer badge inside page sheet matching clean editorial reader styling
                Text(
                    text = "${pageIdx + 1} / $totalPages",
                    color = fgColor.copy(alpha = 0.45f),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun FlipUpHintPill() {
    val infiniteTransition = rememberInfiniteTransition(label = "flipHint")
    val arrowBounce by infiniteTransition.animateFloat(
        initialValue = 2f,
        targetValue = -4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "arrowOffset"
    )
    Surface(
        shape = RoundedCornerShape(50),
        color = Color(0xCC18202C),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.KeyboardArrowUp,
                contentDescription = null,
                tint = Color(0xFFF3C668),
                modifier = Modifier
                    .size(18.dp)
                    .offset(y = arrowBounce.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Swipe up to flip page",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

private class PdfSessionHolder(
    private val fd: ParcelFileDescriptor,
    private val renderer: PdfRenderer
) {
    val pageCount: Int = renderer.pageCount
    private val mutex = Mutex()
    private val cache = LruCache<String, Bitmap>(10)

    suspend fun renderPage(pageIndex: Int, mode: ReaderSurfaceMode): Bitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "${pageIndex}_${mode.name}"
        cache.get(cacheKey)?.let { return@withContext it }

        mutex.withLock {
            cache.get(cacheKey)?.let { return@withLock it }
            if (pageIndex < 0 || pageIndex >= pageCount) return@withLock null
            renderer.openPage(pageIndex).use { page ->
                val raw = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                val bgCanvas = Canvas(raw)
                bgCanvas.drawColor(
                    when (mode) {
                        ReaderSurfaceMode.DAY -> AndroidColor.WHITE
                        ReaderSurfaceMode.SEPIA -> AndroidColor.rgb(243, 233, 210)
                        ReaderSurfaceMode.NIGHT -> AndroidColor.WHITE
                    }
                )
                page.render(raw, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                val finalBitmap = if (mode == ReaderSurfaceMode.NIGHT) {
                    val inverted = Bitmap.createBitmap(raw.width, raw.height, Bitmap.Config.ARGB_8888)
                    val invCanvas = Canvas(inverted)
                    val paint = Paint().apply {
                        colorFilter = ColorMatrixColorFilter(
                            ColorMatrix(
                                floatArrayOf(
                                    -1f, 0f, 0f, 0f, 235f,
                                    0f, -1f, 0f, 0f, 235f,
                                    0f, 0f, -1f, 0f, 240f,
                                    0f, 0f, 0f, 1f, 0f
                                )
                            )
                        )
                    }
                    invCanvas.drawBitmap(raw, 0f, 0f, paint)
                    raw.recycle()
                    inverted
                } else {
                    raw
                }
                cache.put(cacheKey, finalBitmap)
                finalBitmap
            }
        }
    }

    fun close() {
        runCatching { renderer.close() }
        runCatching { fd.close() }
    }
}
