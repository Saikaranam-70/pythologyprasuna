package com.kqm.jss.ui.screens.catalog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kqm.jss.BuildConfig
import com.kqm.jss.R
import com.kqm.jss.data.local.LibraryBookEntity
import com.kqm.jss.data.remote.dto.BookCategoryDto
import com.kqm.jss.data.remote.dto.BookDto
import com.kqm.jss.ui.theme.KqmBorderGrey
import com.kqm.jss.ui.theme.KqmDeepNavy
import com.kqm.jss.ui.theme.KqmDeepRed
import com.kqm.jss.ui.theme.KqmRichGold
import com.kqm.jss.ui.theme.KqmRoyalBlue
import com.kqm.jss.ui.viewmodel.CatalogUiState
import kotlin.math.abs

/**
 * Resolves Admin-uploaded cover URLs so relative paths or localhost links resolve seamlessly
 * against the active backend origin (e.g., 127.0.0.1:8080 over USB adb reverse in debug).
 */
fun resolveCoverUrl(rawUrl: String?): String? {
    val trimmed = rawUrl?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val origin = BuildConfig.API_BASE_URL.substringBefore("/api/").trimEnd('/')
    return when {
        trimmed.startsWith("http://localhost", ignoreCase = true) ->
            origin + trimmed.substringAfter("localhost").substringAfter(":").let { afterPort ->
                val slashIdx = afterPort.indexOf('/')
                if (slashIdx >= 0) afterPort.substring(slashIdx) else ""
            }
        trimmed.startsWith("http://10.0.2.2", ignoreCase = true) ->
            origin + trimmed.substringAfter("10.0.2.2").substringAfter(":").let { afterPort ->
                val slashIdx = afterPort.indexOf('/')
                if (slashIdx >= 0) afterPort.substring(slashIdx) else ""
            }
        trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
        trimmed.startsWith("/") -> "$origin$trimmed"
        else -> "$origin/$trimmed"
    }
}

private enum class DummyCoverTheme { HEMATOLOGY, HISTOLOGY, CELLULAR }

private fun pickDummyTheme(title: String): DummyCoverTheme {
    val lower = title.lowercase()
    return when {
        lower.contains("hemat") || lower.contains("marrow") || lower.contains("blood") ||
            lower.contains("sint") -> DummyCoverTheme.HEMATOLOGY
        lower.contains("histo") || lower.contains("injury") || lower.contains("general") ||
            lower.contains("adapt") || lower.contains("tissue") -> DummyCoverTheme.HISTOLOGY
        else -> if (abs(title.hashCode()) % 2 == 0) DummyCoverTheme.HEMATOLOGY else DummyCoverTheme.CELLULAR
    }
}

private data class CategoryVisualSpec(
    val icon: ImageVector,
    val bgTint: Color,
    val iconTint: Color
)

private fun categoryVisualSpec(name: String, slug: String, index: Int): CategoryVisualSpec {
    val key = "${name.lowercase()} ${slug.lowercase()}"
    val icon = when {
        key.contains("medical") || key.contains("education") -> Icons.Default.MedicalServices
        key.contains("cyto") || key.contains("histo") || key.contains("pathol") || key.contains("hemat") -> Icons.Default.Biotech
        key.contains("clinic") || key.contains("lab") || key.contains("diag") -> Icons.Default.Science
        key.contains("cardio") || key.contains("heart") -> Icons.Default.MonitorHeart
        key.contains("neuro") -> Icons.Default.Psychology
        key.contains("ref") || key.contains("book") || key.contains("general") -> Icons.AutoMirrored.Filled.LibraryBooks
        else -> Icons.Default.AutoStories
    }
    return when (index % 4) {
        0 -> CategoryVisualSpec(icon, Color(0xFFEDF3FF), KqmRoyalBlue)
        1 -> CategoryVisualSpec(icon, Color(0xFFF3EEFF), Color(0xFF4338CA))
        2 -> CategoryVisualSpec(icon, Color(0xFFEAF6FF), Color(0xFF0369A1))
        else -> CategoryVisualSpec(icon, Color(0xFFECF8F2), Color(0xFF15803D))
    }
}

@Composable
fun BookCoverArtwork(
    title: String,
    authorName: String,
    format: String?,
    coverUrl: String?,
    modifier: Modifier = Modifier,
    showBadgeOverlay: Boolean = true
) {
    val resolvedUrl = remember(coverUrl) { resolveCoverUrl(coverUrl) }
    val context = LocalContext.current
    val imageRequest = remember(resolvedUrl) {
        resolvedUrl?.let {
            ImageRequest.Builder(context)
                .data(it)
                .size(420, 560)
                .crossfade(180)
                .build()
        }
    }
    var imageLoadFailed by remember(resolvedUrl) { mutableStateOf(false) }

    Box(modifier = modifier) {
        if (imageRequest != null && !imageLoadFailed) {
            AsyncImage(
                model = imageRequest,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                onError = { imageLoadFailed = true },
                modifier = Modifier.fillMaxSize()
            )
            if (showBadgeOverlay) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent, Color.Black.copy(alpha = 0.25f))
                            )
                        )
                )
            }
        } else {
            MedicalDummyCoverBackdrop(title = title, modifier = Modifier.fillMaxSize())
            // Left crimson textbook spine accent
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(4.dp)
                    .background(Color(0xFFC81E1E))
                    .align(Alignment.CenterStart)
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 14.dp, end = 12.dp, top = if (showBadgeOverlay) 40.dp else 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "QUANTUM MEDICINE",
                    color = Color(0xFFD6E2F5),
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(2.5.dp)
                        .background(Color(0xFFD92D20), RoundedCornerShape(2.dp))
                )
            }
        }

        if (showBadgeOverlay && !format.isNullOrBlank()) {
            Surface(
                color = Color(0xFFC81E1E),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                val badgeLabel = when {
                    format.equals("PDF", ignoreCase = true) || format.equals("EPUB", ignoreCase = true) -> "BOOK"
                    else -> format.uppercase()
                }
                Text(
                    text = badgeLabel,
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun MedicalDummyCoverBackdrop(title: String, modifier: Modifier = Modifier) {
    val theme = remember(title) { pickDummyTheme(title) }
    val bgColors = remember(theme) {
        when (theme) {
            DummyCoverTheme.HEMATOLOGY -> listOf(Color(0xFF0B1C3D), Color(0xFF172B56), Color(0xFF3E1220))
            DummyCoverTheme.HISTOLOGY -> listOf(Color(0xFF28194A), Color(0xFF47256F), Color(0xFF1A1E3D))
            DummyCoverTheme.CELLULAR -> listOf(Color(0xFF0E2942), Color(0xFF123B63), Color(0xFF1B1F3B))
        }
    }

    Box(
        modifier = modifier.drawWithCache {
            val bgBrush = Brush.linearGradient(bgColors)
            val scrimBrush = Brush.horizontalGradient(
                listOf(
                    Color(0xFF0A1730).copy(alpha = 0.86f),
                    Color(0xFF0A1730).copy(alpha = 0.45f),
                    Color.Transparent
                )
            )
            onDrawBehind {
                drawRect(brush = bgBrush)
                when (theme) {
                    DummyCoverTheme.HEMATOLOGY -> {
                        val discs = listOf(
                            Triple(Offset(size.width * 0.80f, size.height * 0.25f), size.minDimension * 0.20f, Color(0xFFB91C1C)),
                            Triple(Offset(size.width * 0.88f, size.height * 0.52f), size.minDimension * 0.16f, Color(0xFFDC2626)),
                            Triple(Offset(size.width * 0.72f, size.height * 0.72f), size.minDimension * 0.18f, Color(0xFF991B1B)),
                            Triple(Offset(size.width * 0.92f, size.height * 0.82f), size.minDimension * 0.12f, Color(0xFFEF4444))
                        )
                        discs.forEach { (center, radius, color) ->
                            drawCircle(color = color.copy(alpha = 0.55f), radius = radius, center = center)
                            drawCircle(color = Color(0xFF450A0A).copy(alpha = 0.55f), radius = radius * 0.45f, center = center)
                        }
                    }
                    DummyCoverTheme.HISTOLOGY -> {
                        val cells = listOf(
                            Offset(size.width * 0.68f, size.height * 0.20f),
                            Offset(size.width * 0.86f, size.height * 0.34f),
                            Offset(size.width * 0.74f, size.height * 0.56f),
                            Offset(size.width * 0.90f, size.height * 0.74f)
                        )
                        val r = size.minDimension * 0.19f
                        cells.forEach { center ->
                            drawCircle(color = Color(0xFFE879F9).copy(alpha = 0.28f), radius = r, center = center)
                            drawCircle(color = Color(0xFFF0ABFC).copy(alpha = 0.38f), radius = r, center = center, style = Stroke(width = 2f))
                            drawCircle(color = Color(0xFF7E22CE).copy(alpha = 0.55f), radius = r * 0.36f, center = center)
                        }
                    }
                    DummyCoverTheme.CELLULAR -> {
                        val center = Offset(size.width * 0.80f, size.height * 0.34f)
                        listOf(0.18f, 0.30f, 0.42f).forEach { factor ->
                            drawCircle(
                                color = Color(0xFF38BDF8).copy(alpha = 0.28f),
                                radius = size.minDimension * factor,
                                center = center,
                                style = Stroke(width = 2.2f)
                            )
                        }
                        drawCircle(color = Color(0xFF60A5FA).copy(alpha = 0.35f), radius = size.minDimension * 0.10f, center = center)
                    }
                }
                drawRect(brush = scrimBrush)
            }
        }
    )
}

@Composable
fun HomeScreen(
    catalog: CatalogUiState,
    library: List<LibraryBookEntity>,
    onOpenSearch: () -> Unit,
    onOpenBook: (String) -> Unit,
    onOpenReader: (LibraryBookEntity) -> Unit,
    onOpenCategories: () -> Unit,
    onToggleWishlist: (String) -> Unit,
    onOpenNotifications: () -> Unit = {},
    unreadNotificationCount: Int = 0,
    onSelectCategory: (String) -> Unit = { _ -> onOpenCategories() }
) {
    val isLight = MaterialTheme.colorScheme.background == Color(0xFFF5F8FD)
    val featuredList = catalog.featuredBooks.ifEmpty { catalog.allBooks }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Subtle top-right royal blue radial glow matching reference screenshot
        Canvas(modifier = Modifier.fillMaxWidth().height(210.dp)) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFBFD7FF).copy(alpha = if (isLight) 0.45f else 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.92f, 0f),
                    radius = size.width * 0.7f
                ),
                center = Offset(size.width * 0.92f, 0f),
                radius = size.width * 0.7f
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Official Brand Crest Header + Notifications Bell
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.kqm_logo),
                            contentDescription = "Knowledge of Quantum Medicine",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(1.5.dp, KqmRichGold.copy(alpha = 0.65f), CircleShape)
                                .padding(2.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Knowledge of",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Quantum Medicine",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Learn  •  Heal  •  Transform",
                                style = MaterialTheme.typography.labelSmall,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Box {
                        Surface(
                            onClick = onOpenNotifications,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 3.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (unreadNotificationCount > 0) Icons.Default.Notifications else Icons.Default.NotificationsNone,
                                    contentDescription = "Notifications",
                                    tint = if (unreadNotificationCount > 0) KqmDeepRed else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        if (unreadNotificationCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(KqmDeepRed)
                                    .border(1.5.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (unreadNotificationCount > 9) "9+" else unreadNotificationCount.toString(),
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 2. Pill Search + Filter Bar
            item {
                Surface(
                    onClick = onOpenSearch,
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Search books, pathology topics, ISBN...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            modifier = Modifier.height(22.dp).padding(horizontal = 4.dp),
                            color = MaterialTheme.colorScheme.outline
                        )
                        IconButton(onClick = onOpenCategories, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Default.Tune,
                                contentDescription = "Filter Categories",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            // 3. Dr. Siva Kumar Credential Banner
            item {
                val bannerBrush = if (isLight) {
                    Brush.horizontalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE7F0FF)))
                } else {
                    Brush.horizontalGradient(listOf(Color(0xFF13223A), Color(0xFF1B3156)))
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, if (isLight) Color(0xFFD5E3FA) else Color(0xFF28416C)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .background(bannerBrush)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.dr_siva_kumar),
                            contentDescription = "Dr. Siva Kumar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(76.dp)
                                .height(86.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(2.dp, Color.White, RoundedCornerShape(14.dp))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Dr. Siva Kumar",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "MBBS, MD (Pathology)",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Professor of Pathology • 14 Years Experience",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 16.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.School,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Better\nLearning.",
                                    textAlign = TextAlign.Center,
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // 4. Continue Reading Strip
            if (library.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = "Continue Reading",
                            actionLabel = "View All",
                            onAction = { onOpenReader(library.first()) }
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(library, key = { it.bookId }) { item ->
                                Surface(
                                    onClick = { onOpenReader(item) },
                                    shape = RoundedCornerShape(18.dp),
                                    shadowElevation = 0.dp,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .width(236.dp)
                                        .height(136.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        BookCoverArtwork(
                                            title = item.title,
                                            authorName = item.authorName,
                                            format = item.format,
                                            coverUrl = item.coverUrl,
                                            showBadgeOverlay = false,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        // Rich dark scrim so title & progress stay razor clear
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(
                                                            Color(0xFF0A1730).copy(alpha = 0.88f),
                                                            Color(0xFF0A1730).copy(alpha = 0.45f)
                                                        )
                                                    )
                                                )
                                        )
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(14.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Surface(
                                                color = Color.White.copy(alpha = 0.90f),
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Text(
                                                    text = "Page ${item.currentPage.coerceAtLeast(1)} of ${item.totalPages.coerceAtLeast(1)}",
                                                    color = KqmDeepNavy,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                )
                                            }
                                            Text(
                                                text = item.title,
                                                color = Color.White,
                                                fontFamily = FontFamily.Serif,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                lineHeight = 20.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                val progress = (item.percentComplete / 100.0)
                                                    .toFloat()
                                                    .coerceIn(0.12f, 1f)
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(6.dp)
                                                        .clip(RoundedCornerShape(50))
                                                        .background(Color.White.copy(alpha = 0.25f))
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxHeight()
                                                            .fillMaxWidth(progress)
                                                            .clip(RoundedCornerShape(50))
                                                            .background(Color(0xFF60A5FA))
                                                    )
                                                }
                                                Surface(
                                                    color = Color.White,
                                                    shape = CircleShape,
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                            contentDescription = "Resume",
                                                            tint = KqmDeepNavy,
                                                            modifier = Modifier.size(18.dp)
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
                }
            }

            // 5. Categories Icon Cards (Related icon per category name)
            if (catalog.categories.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = "Categories",
                            actionLabel = "See All",
                            onAction = onOpenCategories
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(catalog.categories.size) { idx ->
                                val cat = catalog.categories[idx]
                                val spec = categoryVisualSpec(cat.name, cat.slug, idx)
                                Surface(
                                    onClick = { onSelectCategory(cat.slug) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isLight) spec.bgTint else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .width(96.dp)
                                        .height(92.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 8.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            spec.icon,
                                            contentDescription = cat.name,
                                            tint = if (isLight) spec.iconTint else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Spacer(Modifier.height(7.dp))
                                        Text(
                                            text = "${cat.name} (${cat.publishedBookCount})",
                                            fontSize = 11.sp,
                                            lineHeight = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Featured Books 2-up Shelf
            if (featuredList.isNotEmpty()) {
                item {
                    BookShelfSection(
                        title = "Featured Books",
                        books = featuredList,
                        wishlistIds = catalog.wishlistBookIds,
                        onOpenBook = onOpenBook,
                        onToggleWishlist = onToggleWishlist,
                        onSeeAll = onOpenSearch
                    )
                }
            }

            // 7. All Publications Shelf (if extra titles exist)
            if (catalog.allBooks.size > 2) {
                item {
                    BookShelfSection(
                        title = "All Publications",
                        books = catalog.allBooks,
                        wishlistIds = catalog.wishlistBookIds,
                        onOpenBook = onOpenBook,
                        onToggleWishlist = onToggleWishlist,
                        onSeeAll = onOpenSearch
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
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
                    .width(3.5.dp)
                    .height(20.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        if (onAction != null && actionLabel != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = actionLabel,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun BookShelfSection(
    title: String,
    books: List<BookDto>,
    wishlistIds: Set<String>,
    onOpenBook: (String) -> Unit,
    onToggleWishlist: (String) -> Unit,
    onSeeAll: (() -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            title = title,
            actionLabel = if (onSeeAll != null) "See All" else null,
            onAction = onSeeAll
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(books, key = { it.id }) { book ->
                BookCardCompact(
                    book = book,
                    wishlisted = book.id in wishlistIds,
                    onOpenBook = onOpenBook,
                    onToggleWishlist = onToggleWishlist,
                    modifier = Modifier.fillParentMaxWidth(0.482f)
                )
            }
        }
    }
}

@Composable
fun BookCardCompact(
    book: BookDto,
    wishlisted: Boolean,
    onOpenBook: (String) -> Unit,
    onToggleWishlist: (String) -> Unit,
    modifier: Modifier = Modifier.width(172.dp)
) {
    val author = book.authors.joinToString { it.name }.ifBlank { "Dr. Siva Kumar" }
        Surface(
            onClick = { onOpenBook(book.slug) },
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 0.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)),
            modifier = modifier
        ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(178.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            ) {
                BookCoverArtwork(
                    title = book.title,
                    authorName = author,
                    format = book.format,
                    coverUrl = book.coverUrl,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    onClick = { onToggleWishlist(book.id) },
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.28f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(9.dp)
                        .size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (wishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Wishlist",
                            tint = if (wishlisted) Color(0xFFFF4D6D) else Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = book.title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = author,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        text = "₹${(book.discountPriceMinor ?: book.priceMinor) / 100}",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (book.discountPriceMinor != null && book.discountPriceMinor < book.priceMinor) {
                        Text(
                            text = "₹${book.priceMinor / 100}",
                            style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (book.reviewCount > 0) {
                        Spacer(Modifier.weight(1f))
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = KqmRichGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = String.format("%.1f", book.ratingAvg),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExploreScreen(
    catalog: CatalogUiState,
    onOpenBook: (String) -> Unit,
    onToggleWishlist: (String) -> Unit
) {
    var selectedCategorySlug by remember { mutableStateOf("") }
    val filteredBooks = remember(catalog.allBooks, selectedCategorySlug) {
        if (selectedCategorySlug.isBlank()) catalog.allBooks
        else catalog.allBooks.filter { b -> b.categories.any { it.slug == selectedCategorySlug } }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(title = "Explore Books")
        }

        if (catalog.categories.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategorySlug.isBlank(),
                            onClick = { selectedCategorySlug = "" },
                            label = { Text("All (${catalog.allBooks.size})") }
                        )
                    }
                    items(catalog.categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedCategorySlug == cat.slug,
                            onClick = {
                                selectedCategorySlug = if (selectedCategorySlug == cat.slug) "" else cat.slug
                            },
                            label = { Text(cat.name) }
                        )
                    }
                }
            }
        }

        if (catalog.featuredBooks.isNotEmpty() && selectedCategorySlug.isBlank()) {
            item {
                BookShelfSection(
                    title = "Featured Editions",
                    books = catalog.featuredBooks,
                    wishlistIds = catalog.wishlistBookIds,
                    onOpenBook = onOpenBook,
                    onToggleWishlist = onToggleWishlist,
                    onSeeAll = null
                )
            }
        }

        if (filteredBooks.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "No published books match this category yet.",
                        modifier = Modifier.padding(18.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredBooks, key = { it.id }) { book ->
                val author = book.authors.joinToString { it.name }.ifBlank { "Dr. Siva Kumar" }
                Surface(
                    onClick = { onOpenBook(book.slug) },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 0.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BookCoverArtwork(
                            title = book.title,
                            authorName = author,
                            format = book.format,
                            coverUrl = book.coverUrl,
                            modifier = Modifier
                                .width(78.dp)
                                .height(108.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                book.title,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                author,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                book.synopsis,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "₹${(book.discountPriceMinor ?: book.priceMinor) / 100}",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "• Digital Book",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { onToggleWishlist(book.id) }) {
                            Icon(
                                if (book.id in catalog.wishlistBookIds) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Wishlist",
                                tint = if (book.id in catalog.wishlistBookIds) Color(0xFFFF4D6D) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchScreen(
    catalog: CatalogUiState,
    onSearch: (String) -> Unit,
    onOpenBook: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeader(title = "Search Catalog")
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                onSearch(it)
            },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text("Search title, pathology topic, ISBN...") },
            singleLine = true,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier.fillMaxWidth()
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(catalog.searchResults, key = { it.id }) { book ->
                val author = book.authors.joinToString { it.name }.ifBlank { "Dr. Siva Kumar" }
                Surface(
                    onClick = { onOpenBook(book.slug) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BookCoverArtwork(
                            title = book.title,
                            authorName = author,
                            format = book.format,
                            coverUrl = book.coverUrl,
                            showBadgeOverlay = false,
                            modifier = Modifier
                                .width(56.dp)
                                .height(76.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                book.title,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "$author • ₹${(book.discountPriceMinor ?: book.priceMinor) / 100}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CategoriesScreen(
    catalog: CatalogUiState,
    onSelectCategory: (String) -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background == Color(0xFFF5F8FD)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeader(title = "Categories")
        if (catalog.categories.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("No active categories.", modifier = Modifier.padding(16.dp))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(catalog.categories.size) { idx ->
                    val cat = catalog.categories[idx]
                    val spec = categoryVisualSpec(cat.name, cat.slug, idx)
                    Surface(
                        onClick = { onSelectCategory(cat.slug) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 2.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isLight) spec.bgTint else MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    spec.icon,
                                    contentDescription = cat.name,
                                    tint = if (isLight) spec.iconTint else MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cat.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(
                                    "${cat.publishedBookCount} published ${if (cat.publishedBookCount == 1L) "book" else "books"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookDetailsScreen(
    book: BookDto?,
    ownedLibraryBook: LibraryBookEntity?,
    wishlisted: Boolean,
    catalogState: CatalogUiState,
    onToggleWishlist: (String) -> Unit,
    onApplyCoupon: (String, String) -> Unit,
    onStartGatewayOrder: (String, String?) -> Unit,
    onCompleteTestPayment: (String, String, String) -> Unit,
    onDismissGateway: () -> Unit,
    onReadNow: (LibraryBookEntity) -> Unit,
    onSubmitReview: (bookId: String, rating: Int, title: String, body: String) -> Unit = { _, _, _, _ -> }
) {
    if (book == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Book details unavailable.")
        }
        return
    }

    var showCheckoutSheet by remember { mutableStateOf(false) }
    var couponCode by remember { mutableStateOf("") }
    var selectedMethod by remember { mutableStateOf("UPI") }
    val author = book.authors.joinToString { it.name }.ifBlank { "Dr. Siva Kumar" }
    val baseInr = (book.discountPriceMinor ?: book.priceMinor) / 100
    val payableMinor = catalogState.activeQuote?.grandTotalMinor ?: (book.discountPriceMinor ?: book.priceMinor)
    val payableInr = payableMinor / 100

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 3.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                BookCoverArtwork(
                    title = book.title,
                    authorName = author,
                    format = book.format,
                    coverUrl = book.coverUrl,
                    modifier = Modifier
                        .width(120.dp)
                        .height(172.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        book.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        author,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "₹$baseInr",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (book.discountPriceMinor != null && book.discountPriceMinor < book.priceMinor) {
                            Text(
                                "₹${book.priceMinor / 100}",
                                style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.LineThrough),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            "Digital Book • ${book.pageCount ?: 1} pages • ${book.language ?: "English"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (book.reviewCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                tint = KqmRichGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                String.format("%.1f", book.ratingAvg),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                "(${book.reviewCount} ${if (book.reviewCount == 1) "review" else "reviews"})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (ownedLibraryBook != null) {
            Surface(color = Color(0xFF16A34A).copy(alpha = 0.12f), shape = RoundedCornerShape(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF15803D))
                    Column {
                        Text(
                            if (catalogState.gatewayOutcome?.unlocked == true) {
                                "Payment Captured • Order ${catalogState.gatewayOutcome.orderNumber}"
                            } else {
                                "In your JSS Library"
                            },
                            color = Color(0xFF15803D),
                            fontWeight = FontWeight.SemiBold
                        )
                        catalogState.gatewayOutcome?.paymentId?.let { pid ->
                            Text("Receipt ID: $pid", style = MaterialTheme.typography.labelSmall, color = Color(0xFF15803D))
                        }
                    }
                }
            }
        }

        if (catalogState.purchaseError != null) {
            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
                Text(
                    catalogState.purchaseError,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth().padding(12.dp)
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (ownedLibraryBook != null) {
                Button(
                    onClick = { onReadNow(ownedLibraryBook) },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Read Book", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = { showCheckoutSheet = true },
                    enabled = !catalogState.isPurchasing,
                    colors = ButtonDefaults.buttonColors(containerColor = KqmDeepRed, contentColor = Color.White),
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.ShoppingBag, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (catalogState.isPurchasing) "Processing..." else "Buy Book • ₹$payableInr", fontWeight = FontWeight.Bold)
                }
            }
            OutlinedButton(
                onClick = { onToggleWishlist(book.id) },
                modifier = Modifier.height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    if (wishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Wishlist",
                    tint = if (wishlisted) Color(0xFFFF4D6D) else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Synopsis", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(book.synopsis, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        val cleanBookContent = remember(book.descriptionHtml) {
            book.descriptionHtml
                ?.replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
                ?.replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n\n")
                ?.replace(Regex("<li[^>]*>", RegexOption.IGNORE_CASE), "• ")
                ?.replace(Regex("</li>", RegexOption.IGNORE_CASE), "\n")
                ?.replace(Regex("<[^>]+>"), "")
                ?.trim()
                ?: ""
        }
        if (cleanBookContent.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Inside This Book", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(cleanBookContent, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        if (book.highlights.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Key Highlights", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    book.highlights.forEach { item ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 2.dp).size(16.dp)
                            )
                            Text(
                                item,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Edition Info", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                HorizontalDivider(color = KqmBorderGrey.copy(alpha = 0.5f))
                if (!book.publisher.isNullOrBlank()) Text("Publisher: ${book.publisher}", style = MaterialTheme.typography.bodySmall)
                if (!book.isbn.isNullOrBlank()) Text("ISBN: ${book.isbn}", style = MaterialTheme.typography.bodySmall)
                if (book.categories.isNotEmpty()) {
                    Text(
                        "Categories: ${book.categories.joinToString { it.name }}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text("Edition Type: Digital Book", style = MaterialTheme.typography.bodySmall)
            }
        }

        // Only allow rating & review after BOTH purchase AND opening/reading in JSS
        val hasPurchased = ownedLibraryBook != null
        val hasUsedBook = ownedLibraryBook != null && (ownedLibraryBook.currentPage >= 1 || ownedLibraryBook.percentComplete > 0.0)

        if (hasPurchased && hasUsedBook) {
            var reviewRating by remember(book.id) { mutableStateOf(5) }
            var reviewTitle by remember(book.id) { mutableStateOf("") }
            var reviewBody by remember(book.id) { mutableStateOf("") }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, KqmRichGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Rate & Review This Book",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Verified owner review — share your study feedback with fellow readers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (star in 1..5) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = "Rate $star stars",
                                tint = if (star <= reviewRating) KqmRichGold else MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clickable { reviewRating = star }
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "$reviewRating / 5",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedTextField(
                        value = reviewTitle,
                        onValueChange = { reviewTitle = it },
                        label = { Text("Review Headline") },
                        placeholder = { Text("e.g. Crystal-clear pathology correlations") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = reviewBody,
                        onValueChange = { reviewBody = it },
                        label = { Text("Your Review") },
                        placeholder = { Text("What did you find most helpful in this book?") },
                        minLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (catalogState.reviewSubmitError != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                catalogState.reviewSubmitError,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.fillMaxWidth().padding(10.dp)
                            )
                        }
                    }

                    if (catalogState.reviewSubmitMessage != null) {
                        Surface(
                            color = Color(0xFF16A34A).copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                catalogState.reviewSubmitMessage,
                                color = Color(0xFF15803D),
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.fillMaxWidth().padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { onSubmitReview(book.id, reviewRating, reviewTitle, reviewBody) },
                        enabled = !catalogState.isSubmittingReview,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (catalogState.isSubmittingReview) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            if (catalogState.isSubmittingReview) "Submitting Review..." else "Submit Verified Review",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else if (hasPurchased && ownedLibraryBook != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, KqmRichGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Open & Read to Unlock Review",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "You own this digital book. Start reading at least one page in JSS before posting your rating and review.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { onReadNow(ownedLibraryBook) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open Book Now", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Verified Buyer Reviews Only: Purchase and open this book in your JSS Library to rate and write a review.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Reader Reviews List
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Reader Reviews",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            "${catalogState.bookReviews.size} Reviews",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                if (catalogState.isLoadingReviews && catalogState.bookReviews.isEmpty()) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                } else if (catalogState.bookReviews.isEmpty()) {
                    Text(
                        "No reviews yet. Be the first reader to rate this edition above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    catalogState.bookReviews.forEach { rev ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        for (star in 1..5) {
                                            Icon(
                                                Icons.Default.Star,
                                                contentDescription = null,
                                                tint = if (star <= rev.rating) KqmRichGold else MaterialTheme.colorScheme.outlineVariant,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                    if (rev.verifiedPurchase) {
                                        Surface(
                                            color = Color(0xFF16A34A).copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                "Verified Buyer",
                                                color = Color(0xFF15803D),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(rev.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                Text(rev.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "— ${rev.reviewerName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCheckoutSheet) {
        ModalBottomSheet(onDismissRequest = {
            showCheckoutSheet = false
            onDismissGateway()
        }) {
            val pending = catalogState.pendingOrder
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (pending == null) {
                    Text("Order Summary", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(book.title, fontWeight = FontWeight.SemiBold)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = couponCode,
                            onValueChange = { couponCode = it.uppercase() },
                            label = { Text("Coupon Code") },
                            placeholder = { Text("QUANTUM10") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = { onApplyCoupon(book.id, couponCode) }) {
                            Text("Apply")
                        }
                    }
                    AssistChip(
                        onClick = {
                            couponCode = "QUANTUM10"
                            onApplyCoupon(book.id, "QUANTUM10")
                        },
                        label = { Text("Apply Test Coupon: QUANTUM10 (10% Off)") }
                    )
                    if (catalogState.couponMessage != null) {
                        Text(catalogState.couponMessage, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Payable Total", fontWeight = FontWeight.Medium)
                        Text("₹$payableInr INR", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
                    }
                    Button(
                        onClick = { onStartGatewayOrder(book.id, couponCode) },
                        enabled = !catalogState.isPurchasing,
                        colors = ButtonDefaults.buttonColors(containerColor = KqmDeepRed, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (catalogState.isPurchasing) "Opening Gateway..." else "Proceed to Test Payment Gateway")
                    }
                } else {
                    Surface(color = Color(0xFF0E1F3B), shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("TEST PAYMENT GATEWAY • SANDBOX", color = KqmRichGold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text("Order ${pending.orderNumber}", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("Amount: ₹${pending.amountMinor / 100} ${pending.currency}", color = Color(0xFFD5DCE8), style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Text("Select Test Payment Method", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("UPI", "CARD", "NETBANKING").forEach { method ->
                            FilterChip(
                                selected = selectedMethod == method,
                                onClick = { selectedMethod = method },
                                label = { Text(method) }
                            )
                        }
                    }
                    Text(
                        when (selectedMethod) {
                            "UPI" -> "UPI ID: demo@okaxis (Instant Test Capture)"
                            "CARD" -> "Test Visa •••• 4242 | Exp 12/29 | CVV 123"
                            else -> "NetBanking: KQM Sandbox Bank"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (catalogState.purchaseError != null) {
                        Text(catalogState.purchaseError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    Button(
                        onClick = {
                            onCompleteTestPayment(pending.orderId, selectedMethod, "SUCCESS")
                            showCheckoutSheet = false
                        },
                        enabled = !catalogState.isPurchasing,
                        colors = ButtonDefaults.buttonColors(containerColor = KqmDeepRed, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (catalogState.isPurchasing) "Authorizing..." else "Pay ₹${pending.amountMinor / 100} (Test Success)")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                onCompleteTestPayment(pending.orderId, selectedMethod, "FAILED")
                                showCheckoutSheet = false
                            },
                            enabled = !catalogState.isPurchasing,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Simulate Failed")
                        }
                        OutlinedButton(
                            onClick = {
                                onCompleteTestPayment(pending.orderId, selectedMethod, "CANCELLED")
                                showCheckoutSheet = false
                            },
                            enabled = !catalogState.isPurchasing,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
fun WishlistScreen(
    catalog: CatalogUiState,
    onOpenBook: (String) -> Unit,
    onToggleWishlist: (String) -> Unit,
    onExploreBooks: () -> Unit = {}
) {
    val wished = catalog.allBooks.filter { it.id in catalog.wishlistBookIds }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(title = "Saved Wishlist")
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    "${wished.size} ${if (wished.size == 1) "Book" else "Books"}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }

        if (wished.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = CircleShape
                    ) {
                        Icon(
                            Icons.Default.FavoriteBorder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(16.dp).size(32.dp)
                        )
                    }
                    Text(
                        "Your Wishlist is Empty",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Tap the heart icon on any Knowledge of Quantum Medicine book to save it for later reading or purchase.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onExploreBooks,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Explore Books", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(wished, key = { it.id }) { book ->
                    val author = book.authors.joinToString { it.name }.ifBlank { "Dr. Siva Kumar" }
                    val categoryName = book.categories.firstOrNull()?.name ?: "Medical Education"
                    val effectiveMinor = book.discountPriceMinor ?: book.priceMinor
                    Surface(
                        onClick = { onOpenBook(book.slug) },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 2.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BookCoverArtwork(
                                title = book.title,
                                authorName = author,
                                format = book.format,
                                coverUrl = book.coverUrl,
                                showBadgeOverlay = false,
                                modifier = Modifier
                                    .width(68.dp)
                                    .height(94.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    categoryName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KqmDeepRed,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                )
                                Text(
                                    book.title,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    author,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "₹${effectiveMinor / 100}",
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    if (book.discountPriceMinor != null && book.discountPriceMinor < book.priceMinor) {
                                        Text(
                                            "₹${book.priceMinor / 100}",
                                            style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        "Open Book →",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            IconButton(onClick = { onToggleWishlist(book.id) }) {
                                Icon(Icons.Default.Favorite, contentDescription = "Remove from Wishlist", tint = Color(0xFFFF4D6D))
                            }
                        }
                    }
                }
            }
        }
    }
}
