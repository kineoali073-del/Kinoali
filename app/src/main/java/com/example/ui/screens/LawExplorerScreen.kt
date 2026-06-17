package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Law
import com.example.data.model.LawArticle
import com.example.data.model.UserNote
import com.example.ui.viewmodel.LawViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LawExplorerScreen(
    viewModel: LawViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    // Observe StateFlows
    val laws by viewModel.laws.collectAsStateWithLifecycle()
    val articles by viewModel.articlesForSelectedLaw.collectAsStateWithLifecycle()
    val bookmarkedArticles by viewModel.bookmarkedArticles.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val selectedLawId by viewModel.selectedLawId.collectAsStateWithLifecycle()
    val selectedArticle by viewModel.selectedArticle.collectAsStateWithLifecycle()
    val articleNotes by viewModel.currentArticleNotes.collectAsStateWithLifecycle()
    val exportStatus by viewModel.exportStatus.collectAsStateWithLifecycle()
    val aiReportText by viewModel.aiReportText.collectAsStateWithLifecycle()
    val aiLoading by viewModel.aiLoading.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()

    // UI Navigation State
    var activeTab by remember { mutableStateOf(0) } // 0: Laws, 1: Search, 2: Bookmarks, 3: CSV Export
    var showArticleDetail by remember { mutableStateOf(false) }
    var noteInputText by remember { mutableStateOf("") }

    // Selected law reference for titles
    val currentSelectedLaw = laws.find { it.id == selectedLawId }

    // Handle Toast for export status
    LaunchedEffect(exportStatus) {
        exportStatus?.let { status ->
            Toast.makeText(context, status, Toast.LENGTH_LONG).show()
            viewModel.clearExportStatus()
        }
    }

    // Wrap the entire app in Arabic RTL Layout Direction
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Balance,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "القانون القضائي اليمني",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("app_top_bar")
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .testTag("bottom_navigation_bar")
                ) {
                    NavigationBarItem(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        icon = { Icon(Icons.Outlined.Gavel, contentDescription = "القوانين") },
                        label = { Text("القوانين", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            unselectedTextColor = MaterialTheme.colorScheme.tertiary
                        ),
                        modifier = Modifier.testTag("tab_laws")
                    )
                    NavigationBarItem(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        icon = { Icon(Icons.Outlined.Search, contentDescription = "بحث سريع") },
                        label = { Text("بحث كامل", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            unselectedTextColor = MaterialTheme.colorScheme.tertiary
                        ),
                        modifier = Modifier.testTag("tab_search")
                    )
                    NavigationBarItem(
                        selected = activeTab == 2,
                        onClick = { activeTab = 2 },
                        icon = { Icon(Icons.Outlined.Bookmark, contentDescription = "المحفوظات") },
                        label = { Text("المحفوظة", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            unselectedTextColor = MaterialTheme.colorScheme.tertiary
                        ),
                        modifier = Modifier.testTag("tab_bookmarks")
                    )
                    NavigationBarItem(
                        selected = activeTab == 3,
                        onClick = { activeTab = 3 },
                        icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = "ذكاء ومستندات") },
                        label = { Text("التقرير بالذكاء", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            unselectedTextColor = MaterialTheme.colorScheme.tertiary
                        ),
                        modifier = Modifier.testTag("tab_ai_reports")
                    )
                }
            },
            containerColor = MaterialTheme.colorScheme.background,
            modifier = modifier.fillMaxSize()
        ) { innerPadding ->

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Main Content Switching based on selected tab
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        fadeIn() togetherWith fadeOut()
                    },
                    label = "tab_fade_transition"
                ) { tab ->
                    when (tab) {
                        0 -> {
                            // Tab 0: Laws Explorer
                            if (selectedLawId == null) {
                                LawsListSection(
                                    laws = laws,
                                    bookmarksCount = bookmarkedArticles.size,
                                    onLawClick = { viewModel.selectLaw(it.id) }
                                )
                            } else {
                                SelectedLawArticlesSection(
                                    law = currentSelectedLaw,
                                    articles = articles,
                                    onBackClick = { viewModel.selectLaw(null) },
                                    onArticleClick = { article ->
                                        viewModel.selectArticle(article)
                                        showArticleDetail = true
                                    },
                                    onBookmarkToggle = { viewModel.toggleBookmark(it) }
                                )
                            }
                        }
                        1 -> {
                            // Tab 1: Detailed Search Screen
                            SearchSection(
                                query = searchQuery,
                                results = searchResults,
                                onQueryChange = { viewModel.updateSearchQuery(it) },
                                onArticleClick = { article ->
                                    viewModel.selectArticle(article)
                                    showArticleDetail = true
                                },
                                onBookmarkToggle = { viewModel.toggleBookmark(it) }
                            )
                        }
                        2 -> {
                            // Tab 2: Saved Articles Section
                            BookmarksSection(
                                bookmarkedArticles = bookmarkedArticles,
                                onArticleClick = { article ->
                                    viewModel.selectArticle(article)
                                    showArticleDetail = true
                                },
                                onBookmarkToggle = { viewModel.toggleBookmark(it) }
                            )
                        }
                        3 -> {
                            // Tab 3: AI Legal Assistant & Doc Reports Hub
                            AiReportHubSection(
                                viewModel = viewModel,
                                laws = laws,
                                aiReportText = aiReportText,
                                aiLoading = aiLoading,
                                aiError = aiError,
                                onCsvExportClick = { law ->
                                    val lawArticles = when (law.id) {
                                        1 -> articlesOfLaw1()
                                        2 -> articlesOfLaw2()
                                        3 -> articlesOfLaw3()
                                        4 -> articlesOfLaw4()
                                        5 -> articlesOfLaw5()
                                        else -> emptyList()
                                    }
                                    viewModel.exportLawToCsv(context, law, lawArticles)
                                }
                            )
                        }
                    }
                }

                // --- ARTICLE DETAIL BOTTOM SHEET / DIALOG ---
                if (showArticleDetail && selectedArticle != null) {
                    val article = selectedArticle!!
                    ModalBottomSheet(
                        onDismissRequest = {
                            showArticleDetail = false
                            noteInputText = ""
                        },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                        containerColor = MaterialTheme.colorScheme.background,
                        modifier = Modifier.testTag("article_detail_sheet")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            // Header Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "المادة (${article.articleNumber})",
                                        fontWeight = FontWeight.ExtraBold,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = article.chapterTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }

                                Row {
                                    IconButton(
                                        onClick = { viewModel.toggleBookmark(article) },
                                        modifier = Modifier.testTag("detail_sheet_bookmark")
                                    ) {
                                        Icon(
                                            imageVector = if (article.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                            contentDescription = "حفظ المادة",
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString("المادة (${article.articleNumber}): ${article.text}"))
                                            Toast.makeText(context, "تم نسخ نص المادة بنجاح!", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.testTag("detail_sheet_copy")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "نسخ النص"
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "نص قانوني يمني")
                                                putExtra(Intent.EXTRA_TEXT, "المادة (${article.articleNumber}) من قانون القضائي اليمني:\n\n${article.text}\n\nتفسير المادة:\n${article.explanation}")
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "مشاركة النص للطباعة والتوثيق"))
                                        },
                                        modifier = Modifier.testTag("detail_sheet_share")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Share,
                                            contentDescription = "مشاركة المادة"
                                        )
                                    }
                                }
                            }

                            Divider(modifier = Modifier.padding(vertical = 12.dp))

                            // Article Main Text
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = article.text,
                                    fontSize = 17.sp,
                                    lineHeight = 28.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Justify,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }

                            // Article Legal Explanation
                            Text(
                                text = "التفسير والشرح القانوني:",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                            )
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                                )
                            ) {
                                Text(
                                    text = article.explanation,
                                    fontSize = 14.sp,
                                    lineHeight = 22.sp,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                                    textAlign = TextAlign.Justify,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }

                            // Personal Notes Section (دفتر المحامي)
                            Text(
                                text = "ملاحظات القاضي / المحامي (تخزين محلي):",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)
                            )

                            // Add Note Input field
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = noteInputText,
                                    onValueChange = { noteInputText = it },
                                    placeholder = { Text("أضف تعليقاً أو دراسة حالة لهذه المادة...", fontSize = 13.sp) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("note_input"),
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                                        unfocusedIndicatorColor = MaterialTheme.colorScheme.tertiary
                                    )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        if (noteInputText.trim().isNotEmpty()) {
                                            viewModel.addNote(article.id, noteInputText)
                                            noteInputText = ""
                                        }
                                    },
                                    modifier = Modifier.testTag("save_note_button")
                                ) {
                                    Text("حفظ")
                                }
                            }

                            // List of existing notes
                            if (articleNotes.isNotEmpty()) {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 150.dp)
                                        .padding(top = 6.dp)
                                ) {
                                    items(articleNotes, key = { it.id }) { note ->
                                        NoteItem(
                                            note = note,
                                            onDeleteClick = { viewModel.deleteNote(note.id) }
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "لا توجد ملاحظات مضافة لهذه المادة بعد.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }
            }
        }
    }
}

// ================= MODULE CO-COMPONENTS =================

@Composable
fun LawsListSection(
    laws: List<Law>,
    bookmarksCount: Int,
    onLawClick: (Law) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            // Dashboard Welcome Card with elegant Gold-Navy Gradient
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column {
                        Text(
                            text = "بوابة القوانين القضائية اليمنية",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "موسوعة إلكترونية مجانية تشتمل على أهم النصوص القانونية القضائية مع الشرح والتفسير للحقوق والواجبات وإجراءات التقاضي.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            lineHeight = 20.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "عدد القوانين",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = "${laws.size} مصادر أساسية",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Column {
                                Text(
                                    text = "المواد المحفوظة",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = "$bookmarksCount نصوص قضائية",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "الفهرس العام للقوانين القضائية:",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        items(laws, key = { it.id }) { law ->
            LawListItem(law = law, onClick = { onLawClick(law) })
        }

        item {
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun LawListItem(law: Law, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("law_card_${law.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Document Icon Box
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = law.title,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = law.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SuggestionChip(
                        onClick = {},
                        label = { Text(law.category, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
                            labelColor = MaterialTheme.colorScheme.primary
                        ),
                        border = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "• ${law.totalArticles} نصوص أساسية مبسطة",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Icon(
                imageVector = Icons.Filled.ChevronLeft, // Directional is mirrored by layout LTR/RTL correctly
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun SelectedLawArticlesSection(
    law: Law?,
    articles: List<LawArticle>,
    onBackClick: () -> Unit,
    onArticleClick: (LawArticle) -> Unit,
    onBookmarkToggle: (LawArticle) -> Unit
) {
    var filterQuery by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Top Back Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.testTag("back_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.ArrowRightAlt, // Mirrors back in RTL
                    contentDescription = "الرجوع للفهرس"
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "الرجوع للفهرس العام",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Law Title Card
        law?.let {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = it.title,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = it.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                        lineHeight = 18.sp
                    )
                }
            }
        }

        // Real-time search filter for this law's articles
        OutlinedTextField(
            value = filterQuery,
            onValueChange = { filterQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
                .testTag("law_articles_filter_input"),
            placeholder = { Text("ابحث برقم المادة أو بكلمة مفتاحية في هذا القانون...", fontSize = 13.sp) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = if (filterQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { filterQuery = "" }) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = "مسح",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else null,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)
            ),
            singleLine = true
        )

        // List of Articles of this Law
        if (articles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            val filteredArticles = remember(articles, filterQuery) {
                val q = filterQuery.trim()
                if (q.isEmpty()) {
                    articles
                } else {
                    articles.filter { article ->
                        article.articleNumber.toString() == q ||
                        article.articleNumber.toString().contains(q) ||
                        article.text.contains(q, ignoreCase = true) ||
                        article.chapterTitle.contains(q, ignoreCase = true) ||
                        article.explanation.contains(q, ignoreCase = true)
                    }
                }
            }

            if (filteredArticles.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "لا توجد مواد تطابق البحث!",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "تأكد من كتابة رقم مادة صحيح أو كلمة مفتاحية أخرى.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.tertiary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredArticles, key = { it.id }) { article ->
                        ArticleListItem(
                            article = article,
                            onClick = { onArticleClick(article) },
                            onBookmarkToggle = { onBookmarkToggle(article) }
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun ArticleListItem(
    article: LawArticle,
    onClick: () -> Unit,
    onBookmarkToggle: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("article_item_${article.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${article.articleNumber}",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "المادة (${article.articleNumber}) • ${article.chapterTitle}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(
                    onClick = onBookmarkToggle,
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("bookmark_button_${article.id}")
                ) {
                    Icon(
                        imageVector = if (article.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "حفظ المادة",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = article.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 22.sp,
                textAlign = TextAlign.Justify
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "انقر لقراءة التفسير وإضافة ملاحظة...",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

@Composable
fun SearchSection(
    query: String,
    results: List<LawArticle>,
    onQueryChange: (String) -> Unit,
    onArticleClick: (LawArticle) -> Unit,
    onBookmarkToggle: (LawArticle) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Info text
        Text(
            text = "البحث السريع الموحد في القوانين:",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
        )

        // Modern Outlined Search Bar with Search Icon
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .testTag("search_text_input"),
            placeholder = { Text("ابحث بكلمة مفتاحية (مثال: 'اعتقال' أو 'تفتيش')...", fontSize = 14.sp) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(imageVector = Icons.Filled.Clear, contentDescription = "مسح")
                    }
                }
            } else null,
            shape = RoundedCornerShape(12.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                unfocusedIndicatorColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
            )
        )

        // Search Fast Tags / Filters
        val fastTags = listOf("اعتقال", "أوراق رسمية", "تزوير", "شهادة", "دخول المساكن", "استئناف")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            fastTags.forEach { tag ->
                InputChip(
                    selected = query == tag,
                    onClick = { onQueryChange(tag) },
                    label = { Text(tag, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = InputChipDefaults.inputChipColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        labelColor = MaterialTheme.colorScheme.primary,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Search Results
        val trimmed = query.trim()
        val isValidSearch = trimmed.isNotEmpty() && (trimmed.length >= 2 || trimmed.any { it.isDigit() })
        if (!isValidSearch) {
            // Initial instructions
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.ManageSearch,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "البحث الفوري الذكي الموحد",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "اكتب كلمة مفتاحية، أو رقم المادة مباشرة (مثل: 5 أو 12) للبحث الفوري بمواد وفصول وتفاسير القوانين اليمنية.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                        lineHeight = 18.sp
                    )
                }
            }
        } else {
            // Results State
            if (results.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "عذراً، لم يتم العثور على نتائج!",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "جرب البحث بكلمة مفتاحية عامة أخرى مثل 'قتل' أو 'حق' أو 'نيابة'.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            } else {
                Text(
                    text = "نتائج البحث المستخرجة (${results.size} فقرة):",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(results, key = { it.id }) { article ->
                        ArticleListItem(
                            article = article,
                            onClick = { onArticleClick(article) },
                            onBookmarkToggle = { onBookmarkToggle(article) }
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun BookmarksSection(
    bookmarkedArticles: List<LawArticle>,
    onArticleClick: (LawArticle) -> Unit,
    onBookmarkToggle: (LawArticle) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = "المواد القانونية المحفوظة (مراجع سريعة):",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(vertical = 12.dp)
        )

        if (bookmarkedArticles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "لا توجد مواد محفوظة بعد!",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "عند تصفحك فصول القوانين القضائية، انقر على علامة الحفظ لحفظ المواد لسرعة الإثبات أو التحضير للمحاضر والمحاكمات.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 4.dp),
                        lineHeight = 18.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(bookmarkedArticles, key = { it.id }) { article ->
                    ArticleListItem(
                        article = article,
                        onClick = { onArticleClick(article) },
                        onBookmarkToggle = { onBookmarkToggle(article) }
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiReportHubSection(
    viewModel: LawViewModel,
    laws: List<Law>,
    aiReportText: String?,
    aiLoading: Boolean,
    aiError: String?,
    onCsvExportClick: (Law) -> Unit
) {
    val context = LocalContext.current
    var caseTitle by remember { mutableStateOf("") }
    var caseDetails by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            // Dashboard Welcome Card as AI Portal
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "مستشار الصياغة والقضايا بالذكاء الاصطناعي",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "اكتب سرد وقائع قضيتك (مثل نزاع تزوير، رهن، شروط طلاق، أو عقد بيع)، وسيقوم الذكاء الاصطناعي بالبحث الفوري ومطابقتها من أصول القوانين اليمنية وتوليد تقرير قضائي جاهز للتصدير كملف Word أو PDF للطباعة القانونية.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }

        if (aiReportText == null) {
            // Case input card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "صياغة قضية جديدة للدراسة والمطابقة الفورية:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        // Case Title Field
                        OutlinedTextField(
                            value = caseTitle,
                            onValueChange = { caseTitle = it },
                            placeholder = { Text("مثال: نزاع رهني على عقار أو دعوى تزوير سند", fontSize = 13.sp) },
                            label = { Text("عنوان موضوع النزاع", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            singleLine = true,
                            enabled = !aiLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_case_title"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                            )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Case Details Field
                        OutlinedTextField(
                            value = caseDetails,
                            onValueChange = { caseDetails = it },
                            placeholder = { Text("اكتب تفاصيل الواقعة بالكامل، التواريخ، ما حدث بوضوح شديد، ليقوم الذكاء الاصطناعي بمطابقتها قانونياً...", fontSize = 13.sp) },
                            label = { Text("سرد وقائع وتفاصيل القضية", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            minLines = 4,
                            maxLines = 8,
                            enabled = !aiLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_case_details"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                            )
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = { viewModel.generateAiReport(context, caseTitle, caseDetails) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("ai_generate_button"),
                            enabled = !aiLoading && caseTitle.isNotBlank() && caseDetails.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("توليد التقرير بالذكاء الاصطناعي مجاناً", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Loading State Layout
        if (aiLoading) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "جاري تفتيش ومطابقة وقائع القضية...",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "يقوم المستشار الآن بمسح نصوص ومواد القوانين القضائية الـ 27 ومطابقتها لإيجاد الحجج القانونية المتطابقة وصياغة التقرير...",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.tertiary,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        // Error State UI
        if (aiError != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "تنبيه التفعيل والمزامنة",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = aiError,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f),
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }

        // Show Generated Report paper preview
        if (aiReportText != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        // Legal Paper Header Simulation
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "التقرير القضائي المشروح",
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            SuggestionChip(
                                onClick = {},
                                label = { Text("جاهز للطباعة والتوثيق", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
                                    labelColor = MaterialTheme.colorScheme.primary
                                ),
                                border = null
                            )
                        }

                        Divider(modifier = Modifier.padding(vertical = 10.dp))

                        // Scrollable long text simulation with high-density and spacing
                        Text(
                            text = aiReportText,
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Justify,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        Divider(modifier = Modifier.padding(vertical = 8.dp))

                        // Printing and sharing export hub
                        Text(
                            text = "أدوات الطباعة وحفظ المستندات الرسمية:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.exportReportToPdf(context, caseTitle, aiReportText) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_report_pdf"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تصدير PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { viewModel.exportReportToWord(context, caseTitle, aiReportText) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_report_word"),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)) // Elegant green for word
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تصدير Word", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = { viewModel.clearAiReport() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("clear_report_btn")
                        ) {
                            Text("دراسة قضية جديدة وتوليد تقرير جديد", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Original CSV general database export gate (Maintained completely!)
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Divider(modifier = Modifier.padding(vertical = 4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.CloudDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "بوابة تصدير القوانين كقاعدة بيانات (CSV):",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "يتيح لك هذا القسم الفرعي تصدير ومشاركة جداول مواد كل قانون قضائي على حدة بصيغة CSV المتوافقة مع إكسل.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.tertiary,
                lineHeight = 16.sp,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        items(laws, key = { it.id }) { law ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("export_card_${law.id}"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f))
            ) {
                Row(
                    modifier = Modifier
                        .padding(12.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = law.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "يحتوي على ${law.totalArticles} مادة قانونية.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }

                    Button(
                        onClick = { onCsvExportClick(law) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("export_btn_${law.id}"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                    ) {
                        Text("مشاركة CSV", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

@Composable
fun NoteItem(
    note: UserNote,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier
                .padding(10.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = note.noteText,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier
                    .size(24.dp)
                    .testTag("delete_note_${note.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "حذف الملاحظة",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// Helper Lists representing seeded data matching seeder for compile safety
private fun articlesOfLaw1(): List<LawArticle> {
    return com.example.data.database.LawDatabaseSeeder.getPrepopulatedArticles().filter { it.lawId == 1 }
}
private fun articlesOfLaw2(): List<LawArticle> {
    return com.example.data.database.LawDatabaseSeeder.getPrepopulatedArticles().filter { it.lawId == 2 }
}
private fun articlesOfLaw3(): List<LawArticle> {
    return com.example.data.database.LawDatabaseSeeder.getPrepopulatedArticles().filter { it.lawId == 3 }
}
private fun articlesOfLaw4(): List<LawArticle> {
    return com.example.data.database.LawDatabaseSeeder.getPrepopulatedArticles().filter { it.lawId == 4 }
}
private fun articlesOfLaw5(): List<LawArticle> {
    return com.example.data.database.LawDatabaseSeeder.getPrepopulatedArticles().filter { it.lawId == 5 }
}
