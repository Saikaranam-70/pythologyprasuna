package com.kqm.jss.ui.screens.library

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kqm.jss.BuildConfig
import com.kqm.jss.R
import com.kqm.jss.data.local.AppThemeMode
import com.kqm.jss.data.local.BookmarkEntity
import com.kqm.jss.data.local.LibraryBookEntity
import com.kqm.jss.data.local.ReaderSettings
import com.kqm.jss.data.local.ReaderSurfaceMode
import com.kqm.jss.ui.screens.catalog.BookCoverArtwork
import com.kqm.jss.ui.theme.KqmDeepNavy
import com.kqm.jss.ui.theme.KqmDeepRed
import com.kqm.jss.ui.theme.KqmRichGold
import com.kqm.jss.ui.theme.KqmRoyalBlue
import com.kqm.jss.ui.viewmodel.AuthUiState

@Composable
fun MyLibraryScreen(
    books: List<LibraryBookEntity>,
    onRefresh: () -> Unit,
    onOpenReader: (LibraryBookEntity) -> Unit
) {
    var filter by remember { mutableStateOf("ALL") }
    var search by remember { mutableStateOf("") }

    val filtered = remember(books, filter, search) {
        books.filter { book ->
            val matchesText = search.isBlank() || book.title.contains(search, ignoreCase = true)
            val matchesTab = when (filter) {
                "RECENT" -> book.percentComplete > 0 && book.percentComplete < 100.0
                "COMPLETED" -> book.percentComplete >= 100.0
                else -> true
            }
            matchesText && matchesTab
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        .height(22.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
                )
                Text("My Library", style = MaterialTheme.typography.headlineMedium)
            }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, contentDescription = "Sync Library")
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Filter my books...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ALL" to "All", "RECENT" to "In Progress", "COMPLETED" to "Completed").forEach { (key, label) ->
                FilterChip(selected = filter == key, onClick = { filter = key }, label = { Text(label) })
            }
        }

        if (filtered.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Your purchased editions will appear here.",
                    modifier = Modifier.padding(18.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filtered, key = { it.bookId }) { book ->
                    Surface(
                        onClick = { onOpenReader(book) },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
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
                                authorName = book.authorName,
                                format = book.format,
                                coverUrl = book.coverUrl,
                                showBadgeOverlay = false,
                                modifier = Modifier
                                    .width(72.dp)
                                    .height(102.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    book.title,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    book.authorName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LinearProgressIndicator(
                                    progress = { (book.percentComplete / 100.0).toFloat().coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Page ${book.currentPage.coerceAtLeast(1)} of ${book.totalPages.coerceAtLeast(1)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "Read Book",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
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
fun ProfileScreen(
    authState: AuthUiState,
    booksCount: Int = 0,
    bookmarksCount: Int = 0,
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    onToggleTheme: (AppThemeMode) -> Unit = {},
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit = {}
) {
    val displayIdentity = authState.email.ifBlank { "7095835048" }
    val primaryHeading = authState.fullName.ifBlank { displayIdentity }
    val subtitleMeta = buildString {
        if (authState.fullName.isNotBlank()) append(displayIdentity)
        if (authState.institutionOrRole.isNotBlank()) {
            if (isNotEmpty()) append(" • ")
            append(authState.institutionOrRole)
        }
        if (isEmpty()) append("Knowledge of Quantum Medicine")
    }
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Premium Account Hero Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, KqmRichGold.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0E1F3B), Color(0xFF19325C))
                        )
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.kqm_logo),
                        contentDescription = "Knowledge of Quantum Medicine",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(2.dp, KqmRichGold, CircleShape)
                            .padding(3.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = primaryHeading,
                            color = Color.White,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitleMeta,
                            color = Color(0xFFD5E1F4),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = Color(0xFF16A34A).copy(alpha = 0.22f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, Color(0xFF4ADE80).copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = Color(0xFF86EFAC),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        "Verified Reader",
                                        color = Color(0xFFBBF7D0),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick Metrics Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ProfileStatItem(value = "$booksCount", label = "Books Owned")
                    ProfileStatItem(value = "$bookmarksCount", label = "Bookmarks")
                    ProfileStatItem(value = "1 / 1", label = "Active Device")
                }
            }
        }

        // Quick Dark Theme Toggle Bar
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFEDF3FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.DarkMode, contentDescription = null, tint = KqmRoyalBlue, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Dark Appearance", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("Switch light/dark app UI", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = themeMode == AppThemeMode.DARK,
                    onCheckedChange = { checked ->
                        onToggleTheme(if (checked) AppThemeMode.DARK else AppThemeMode.LIGHT)
                    }
                )
            }
        }

        // Section 1: Reading & Library Activity
        ProfileSectionGroup(
            title = "Reading & Library",
            items = listOf(
                ProfileRowItem("bookmarks", "Bookmarks", "Saved pages across books", Icons.Default.Bookmark, Color(0xFFEDF3FF), KqmRoyalBlue),
                ProfileRowItem("history", "Reading History", "Resume recent reading sessions", Icons.Default.History, Color(0xFFF3EEFF), Color(0xFF4338CA)),
                ProfileRowItem("notifications", "Notifications", "New releases, orders & alerts", Icons.Default.Notifications, Color(0xFFEAF6FF), Color(0xFF0369A1))
            ),
            onNavigate = onNavigate
        )

        // Section 2: Security & Reader Settings
        ProfileSectionGroup(
            title = "Preferences & Security",
            items = listOf(
                ProfileRowItem("settings", "Reader & App Settings", "Surface mode, font size, margins, cache", Icons.Default.Settings, Color(0xFFEDF3FF), KqmRoyalBlue),
                ProfileRowItem("devices", "Device Management", "1 active mobile device policy & history", Icons.Default.Smartphone, Color(0xFFECF8F2), Color(0xFF15803D))
            ),
            onNavigate = onNavigate
        )

        // Section 3: Publisher & Play Store Required Pages
        ProfileSectionGroup(
            title = "Publisher, Help & Legal",
            items = listOf(
                ProfileRowItem("about_publisher", "About Dr. Siva Kumar & KQM", "Verified educator credentials & mission", Icons.Default.Info, Color(0xFFFFF7ED), Color(0xFFB45309)),
                ProfileRowItem("support", "Help Center & FAQs", "Support email, billing & device transfer FAQs", Icons.AutoMirrored.Filled.HelpOutline, Color(0xFFEDF3FF), KqmRoyalBlue),
                ProfileRowItem("privacy_policy", "Privacy Policy", "Data usage, encryption & reader privacy", Icons.Default.PrivacyTip, Color(0xFFF3EEFF), Color(0xFF4338CA)),
                ProfileRowItem("terms", "Terms & Conditions", "Personal study license & device terms", Icons.Default.Gavel, Color(0xFFEAF6FF), Color(0xFF0369A1)),
                ProfileRowItem("refund_policy", "Refund & Cancellation Policy", "Digital content & duplicate charge resolution", Icons.Default.Policy, Color(0xFFECF8F2), Color(0xFF15803D)),
                ProfileRowItem("account_deletion", "Account & Data Deletion", "Request permanent account removal", Icons.Default.DeleteForever, Color(0xFFFEF2F2), KqmDeepRed)
            ),
            onNavigate = onNavigate
        )

        OutlinedButton(
            onClick = onLogout,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = KqmDeepRed),
            border = BorderStroke(1.dp, KqmDeepRed.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Sign Out from Device", fontWeight = FontWeight.SemiBold)
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "JSS v${BuildConfig.VERSION_NAME} • pathologyprasunna.com",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Knowledge of Quantum Medicine",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
private fun ProfileStatItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = KqmRichGold, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(label, color = Color(0xFFD5E1F4), fontSize = 11.sp)
    }
}

private data class ProfileRowItem(
    val route: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconBg: Color,
    val iconTint: Color
)

@Composable
private fun ProfileSectionGroup(
    title: String,
    items: List<ProfileRowItem>,
    onNavigate: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(16.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
            )
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                items.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate(item.route) }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(item.iconBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(item.icon, contentDescription = null, tint = item.iconTint, modifier = Modifier.size(19.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (idx < items.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            modifier = Modifier.padding(start = 64.dp, end = 14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScreenTopHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Text(title, style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
fun BookmarksScreen(bookmarks: List<BookmarkEntity>, onBack: () -> Unit = {}) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenTopHeader("Bookmarks", onBack)
        if (bookmarks.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Saved reading bookmarks will appear here.", modifier = Modifier.padding(18.dp))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(bookmarks, key = { it.id }) { bm ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(bm.label, fontWeight = FontWeight.Bold)
                            Text("Location: ${bm.location}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReadingHistoryScreen(
    books: List<LibraryBookEntity>,
    onOpenReader: (LibraryBookEntity) -> Unit,
    onBack: () -> Unit = {}
) {
    val read = books.filter { it.currentPage > 0 }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenTopHeader("Reading History", onBack)
        if (read.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Your recently opened chapters and pages appear here.", modifier = Modifier.padding(18.dp))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(read, key = { it.bookId }) { book ->
                    Surface(
                        onClick = { onOpenReader(book) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(book.title, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                            Text("Last read page ${book.currentPage} (${book.percentComplete.toInt()}%)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(onBack: () -> Unit = {}) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenTopHeader("Notifications", onBack)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Publishing & Security Alerts", fontWeight = FontWeight.Bold)
                Text(
                    "New edition releases, purchase receipts, and device transfer approvals from Knowledge of Quantum Medicine appear here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun DeviceManagementScreen(
    authState: AuthUiState,
    onLoadHistory: () -> Unit,
    onBack: () -> Unit = {}
) {
    LaunchedEffect(Unit) { onLoadHistory() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenTopHeader("Device Management", onBack)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("One Active Mobile Device Policy", fontWeight = FontWeight.Bold)
                }
                Text("Integrity Status: ${authState.securityReport?.attestationLabel ?: "VERIFIED"}", style = MaterialTheme.typography.bodySmall)
                Text("Reinstalling the app preserves device limits. Use Device Replacement when switching hardware.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text("Replacement Requests", style = MaterialTheme.typography.titleLarge)
        if (authState.replacementHistory.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("No device replacement requests on record.", modifier = Modifier.padding(16.dp))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(authState.replacementHistory, key = { it.id }) { req ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("${req.requestedDeviceModel} — ${req.status}", fontWeight = FontWeight.Bold)
                            Text(req.reason, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SupportScreen(onBack: () -> Unit = {}) {
    val faqs = listOf(
        "How do I read my purchased books?" to "Open My Library, tap any unlocked book, and swipe bottom-to-top to flip pages in Day, Sepia, or Night mode.",
        "Why is only 1 active phone allowed?" to "Each account binds one active mobile device to protect copyrighted medical books by Dr. Siva Kumar.",
        "What if I switch or lose my phone?" to "Sign into JSS on your new phone and submit a Device Replacement Request. Once approved by an administrator, your new phone activates with your full library.",
        "How do I contact support for billing?" to "Email support@pathologyprasunna.com with your registered email/phone and order reference."
    )
    var openFaqIdx by remember { mutableStateOf<Int?>(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenTopHeader("Help Center & FAQs", onBack)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Knowledge of Quantum Medicine", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
                Text("Support Desk: support@pathologyprasunna.com", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                Text("Website: pathologyprasunna.com", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Text("Frequently Asked Questions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        faqs.forEachIndexed { idx, (q, a) ->
            val expanded = openFaqIdx == idx
            Surface(
                onClick = { openFaqIdx = if (expanded) null else idx },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(q, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), fontSize = 14.sp)
                        Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                    }
                    if (expanded) {
                        Text(a, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    themeMode: AppThemeMode,
    readerSettings: ReaderSettings,
    onToggleTheme: (AppThemeMode) -> Unit,
    onUpdateReader: (ReaderSettings) -> Unit,
    onOpenAccountDeletion: () -> Unit = {},
    onLogout: () -> Unit,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    var cacheNotice by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenTopHeader("Reader & App Settings", onBack)

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Dark Theme", fontWeight = FontWeight.Bold)
                    Text("Light theme is default for academic clarity", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = themeMode == AppThemeMode.DARK,
                    onCheckedChange = { checked ->
                        onToggleTheme(if (checked) AppThemeMode.DARK else AppThemeMode.LIGHT)
                    }
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Default Reader Surface", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReaderSurfaceMode.entries.forEach { mode ->
                        FilterChip(
                            selected = readerSettings.surfaceMode == mode,
                            onClick = { onUpdateReader(readerSettings.copy(surfaceMode = mode)) },
                            label = { Text(mode.name) }
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                Text("Reflowable Font Size: ${readerSettings.fontSizeSp}sp", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = readerSettings.fontSizeSp.toFloat(),
                    onValueChange = { onUpdateReader(readerSettings.copy(fontSizeSp = it.toInt())) },
                    valueRange = 14f..24f
                )

                Text("Line Spacing: ${"%.1f".format(readerSettings.lineSpacing)}x", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1.2f, 1.4f, 1.6f, 1.8f).forEach { sp ->
                        FilterChip(
                            selected = kotlin.math.abs(readerSettings.lineSpacing - sp) < 0.05f,
                            onClick = { onUpdateReader(readerSettings.copy(lineSpacing = sp)) },
                            label = { Text("${sp}x") }
                        )
                    }
                }

                Text("Page Margins", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(12 to "Compact", 18 to "Standard", 26 to "Wide").forEach { (dpVal, name) ->
                        FilterChip(
                            selected = readerSettings.marginDp == dpVal,
                            onClick = { onUpdateReader(readerSettings.copy(marginDp = dpVal)) },
                            label = { Text(name) }
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Storage & Cache", fontWeight = FontWeight.Bold)
                Text("Clear temporary rendered book page bitmaps without affecting purchased books or bookmarks.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(
                    onClick = {
                        val deleted = context.cacheDir.listFiles { f -> f.name.startsWith("render_") }?.count { it.delete() } ?: 0
                        cacheNotice = "Cleared $deleted temporary reader cache ${if (deleted == 1) "file" else "files"}."
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Clear Temporary Reader Cache")
                }
                if (cacheNotice != null) {
                    Text(cacheNotice!!, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        OutlinedButton(
            onClick = onOpenAccountDeletion,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("Account & Data Deletion")
        }

        Button(
            onClick = onLogout,
            colors = ButtonDefaults.buttonColors(containerColor = KqmDeepRed, contentColor = Color.White),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("Sign Out & Wipe Offline Keys", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun AboutPublisherScreen(onBack: () -> Unit = {}) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenTopHeader("About Publisher", onBack)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Image(
                        painter = painterResource(R.drawable.dr_siva_kumar),
                        contentDescription = "Dr. Siva Kumar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(84.dp).clip(RoundedCornerShape(16.dp))
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Dr. Siva Kumar", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("MBBS, MD (Pathology)", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Professor of Pathology", style = MaterialTheme.typography.bodySmall)
                        Text("14 Years of Teaching Experience", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                Text(
                    "Knowledge of Quantum Medicine (pathologyprasunna.com) is an educational digital publishing platform founded by Dr. Siva Kumar. The JSS mobile application enables verified readers to study medical and pathology textbooks cleanly across Day, Sepia, and Night reading modes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun LegalDocumentScreen(
    title: String,
    subtitle: String,
    sections: List<Pair<String, String>>,
    onBack: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenTopHeader(title, onBack)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        sections.forEach { (heading, body) ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(heading, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun AccountDeletionScreen(
    authState: AuthUiState,
    onSubmitDeletion: (String) -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit = {}
) {
    var reason by remember { mutableStateOf("") }
    var confirmed by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenTopHeader("Account & Data Deletion", onBack)

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("What Gets Deleted", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                Text(
                    "Submitting an account deletion request removes your JSS profile, active device registration, reading history, bookmarks, notes, and offline keys. Essential tax/payment invoice records may be retained strictly as required by statutory financial law.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        OutlinedTextField(
            value = reason,
            onValueChange = { reason = it },
            label = { Text("Reason (optional)") },
            placeholder = { Text("Optional feedback before account deletion...") },
            minLines = 3,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { confirmed = !confirmed }
        ) {
            Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
            Text(
                "I understand this submits a permanent account & data deletion request for ${authState.email.ifBlank { "this account" }}.",
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (authState.errorMessage != null) {
            Text(authState.errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        if (authState.deletionSubmittedMessage != null) {
            Surface(color = Color(0xFF16A34A).copy(alpha = 0.12f), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF15803D))
                        Text("Deletion Request Logged", fontWeight = FontWeight.Bold, color = Color(0xFF15803D))
                    }
                    Text(authState.deletionSubmittedMessage, style = MaterialTheme.typography.bodySmall, color = Color(0xFF15803D))
                    Button(onClick = onLogout, colors = ButtonDefaults.buttonColors(containerColor = KqmDeepRed)) {
                        Text("Sign Out & Clear Device Now")
                    }
                }
            }
        } else {
            Button(
                onClick = { onSubmitDeletion(reason) },
                enabled = confirmed && !authState.isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = KqmDeepRed, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                if (authState.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Submit Deletion Request", fontWeight = FontWeight.Bold)
            }
        }
    }
}
