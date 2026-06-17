package com.example.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.Law
import com.example.data.model.LawArticle
import com.example.data.model.UserNote
import com.example.data.repository.LawRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File

class LawViewModel(private val repository: LawRepository) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.checkAndSeedDatabase()
        }
    }

    val laws: StateFlow<List<Law>> = repository.allLaws
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarkedArticles: StateFlow<List<LawArticle>> = repository.bookmarkedArticles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedLawId = MutableStateFlow<Int?>(null)
    val selectedLawId: StateFlow<Int?> = _selectedLawId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val articlesForSelectedLaw: StateFlow<List<LawArticle>> = _selectedLawId
        .flatMapLatest { id ->
            if (id != null) repository.getArticlesForLaw(id) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val searchResults: StateFlow<List<LawArticle>> = _searchQuery
        .debounce(300)
        .flatMapLatest { query ->
            val trimmed = query.trim()
            if (trimmed.isNotEmpty() && (trimmed.length >= 2 || trimmed.any { it.isDigit() })) {
                repository.searchArticles(trimmed)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedArticle = MutableStateFlow<LawArticle?>(null)
    val selectedArticle: StateFlow<LawArticle?> = _selectedArticle.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentArticleNotes: StateFlow<List<UserNote>> = _selectedArticle
        .flatMapLatest { article ->
            if (article != null) repository.getNotesForArticle(article.id) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _exportStatus = MutableStateFlow<String?>(null)
    val exportStatus: StateFlow<String?> = _exportStatus.asStateFlow()

    fun selectLaw(lawId: Int?) {
        _selectedLawId.value = lawId
    }

    fun selectArticle(article: LawArticle?) {
        _selectedArticle.value = article
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleBookmark(article: LawArticle) {
        viewModelScope.launch {
            val newPreference = !article.isBookmarked
            repository.toggleBookmark(article.id, newPreference)
            if (_selectedArticle.value?.id == article.id) {
                _selectedArticle.value = article.copy(isBookmarked = newPreference)
            }
        }
    }

    fun addNote(articleId: Int, noteText: String) {
        if (noteText.trim().isEmpty()) return
        viewModelScope.launch {
            repository.addNote(articleId, noteText)
        }
    }

    fun deleteNote(noteId: Int) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
        }
    }

    private val _aiReportText = MutableStateFlow<String?>(null)
    val aiReportText: StateFlow<String?> = _aiReportText.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    fun clearExportStatus() {
        _exportStatus.value = null
    }

    fun clearAiReport() {
        _aiReportText.value = null
        _aiError.value = null
    }

    // --- Gemini AI Legal Report Generation Grounded in Seeded Laws ---
    fun generateAiReport(context: Context, caseTitle: String, caseDetails: String) {
        if (caseTitle.trim().isEmpty() || caseDetails.trim().isEmpty()) {
            _aiError.value = "يرجى ملء عنوان القضية وتفاصيلها بشكل كامل."
            return
        }
        _aiLoading.value = true
        _aiError.value = null
        _aiReportText.value = null

        viewModelScope.launch {
            try {
                val apiKey = com.example.BuildConfig.GEMINI_API_KEY
                if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
                    _aiError.value = "مفتاح Gemini API غير مفعّل. يرجى إعداد المفتاح في لوحة البيئة (Secrets) لتشغيل ذكاء المساعد القضائي مجاناً."
                    _aiLoading.value = false
                    return@launch
                }

                // Gather all Yemeni legal articles seeded in DB for AI context grounding
                val allArticles = repository.getAllArticlesDirect()
                val lawsContext = StringBuilder()
                allArticles.forEach { art ->
                    lawsContext.append("- المادة رقم (${art.articleNumber}) لـ [${art.chapterTitle}]: ${art.text}\n")
                }

                val systemPrompt = "أنت مستشار وحكم قانوني يمني خبير ومحترف للغاية. تخصصك هو تحليل النزاعات والقضايا التي يطرحها المستخدمون ومطابقتها وتخريجها على نصوص القوانين القضائية اليمنية المتاحة بدقة شديدة ومجاناً."
                val userPrompt = """
                    تفاصيل وقائع القضية المطروحة للتحليل الفوري:
                    موضوع النزاع: $caseTitle
                    سرد وقائع القضية: $caseDetails

                    قائمة نصوص القوانين القضائية اليمنية المتاحة في قاعدة البيانات:
                    $lawsContext

                    يرجى إجراء تحليل نصوص قانوني شامل وصياغة تقرير قضائي متكامل وقوي باللغة العربية الفصحى يشتمل على:
                    1. ملخص وقائع القضية وتكييفها القانوني والشرعي السليم.
                    2. المواد الدستورية والقضائية المنطبقة عليها من القائمة السابقة بالتفصيل (اكتب اسم القانون ورقم المادة ونصها مع بيان صلتها المباشرة بوقائع القضية).
                    3. التوجيهات النهائية والتوصيات القانونية المناسبة والاستراتيجية المقترحة لمساعدة المحامي أو القاضي في السير في الدعوى.
                """.trimIndent()

                val request = com.example.data.api.GenerateContentRequest(
                    contents = listOf(com.example.data.api.Content(parts = listOf(com.example.data.api.Part(text = userPrompt)))),
                    systemInstruction = com.example.data.api.Content(parts = listOf(com.example.data.api.Part(text = systemPrompt))),
                    generationConfig = com.example.data.api.GenerationConfig(temperature = 0.5f)
                )

                val response = com.example.data.api.RetrofitClient.service.generateContent(apiKey, request)
                val generatedText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text

                if (generatedText != null) {
                    _aiReportText.value = generatedText
                } else {
                    _aiError.value = "تعذر الحصول على رد من الذكاء الاصطناعي، يرجى التحقق من الاتصال وإعادة المحاولة."
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _aiError.value = "خطأ في الاتصال بالذكاء الاصطناعي: ${e.message}"
            } finally {
                _aiLoading.value = false
            }
        }
    }

    // --- Dynamic Paginated PDF Generation using Android StaticLayout ---
    fun exportReportToPdf(context: Context, caseTitle: String, reportText: String) {
        viewModelScope.launch {
            try {
                val pdfDocument = android.graphics.pdf.PdfDocument()
                val textPaint = android.text.TextPaint().apply {
                    textSize = 12f
                    color = android.graphics.Color.BLACK
                    isAntiAlias = true
                }
                
                val titlePaint = android.text.TextPaint().apply {
                    textSize = 16f
                    color = android.graphics.Color.rgb(18, 53, 91)
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                
                val headerPaint = android.text.TextPaint().apply {
                    textSize = 9f
                    color = android.graphics.Color.GRAY
                    isAntiAlias = true
                }

                val pageWidth = 595
                val pageHeight = 842
                val marginX = 40
                val marginTop = 65
                val marginBottom = 65
                val printableWidth = pageWidth - (marginX * 2)
                val maxPageHeight = pageHeight - marginBottom

                var pageNumber = 1
                var pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                var page = pdfDocument.startPage(pageInfo)
                var canvas = page.canvas

                // Helper block for dynamic RTL Header layout
                fun drawHeader(cnv: android.graphics.Canvas, pNum: Int) {
                    cnv.drawText("التقرير القانوني الذكي - القوانين القضائية اليمنية", (pageWidth - marginX - 250).toFloat(), 35f, headerPaint)
                    cnv.drawText("صفحة $pNum", marginX.toFloat(), 35f, headerPaint)
                    val linePaint = android.graphics.Paint().apply {
                        color = android.graphics.Color.LTGRAY
                        strokeWidth = 1f
                    }
                    cnv.drawLine(marginX.toFloat(), 42f, (pageWidth - marginX).toFloat(), 42f, linePaint)
                }

                drawHeader(canvas, pageNumber)
                var currentY = marginTop.toFloat()

                // Draw Report Case Title
                val cleanTitle = "موضوع البحث والنزاع: $caseTitle"
                @Suppress("DEPRECATION")
                val titleLayout = android.text.StaticLayout(
                    cleanTitle,
                    titlePaint,
                    printableWidth,
                    android.text.Layout.Alignment.ALIGN_NORMAL,
                    1.1f,
                    0.0f,
                    false
                )
                
                canvas.save()
                canvas.translate(marginX.toFloat(), currentY)
                titleLayout.draw(canvas)
                canvas.restore()
                currentY += titleLayout.height + 25f

                // Paginate paragraph by paragraph
                val paragraphs = reportText.split("\n")
                for (para in paragraphs) {
                    val cleanPara = para.trim()
                    if (cleanPara.isEmpty()) continue
                    
                    @Suppress("DEPRECATION")
                    val layout = android.text.StaticLayout(
                        cleanPara,
                        textPaint,
                        printableWidth,
                        android.text.Layout.Alignment.ALIGN_NORMAL,
                        1.2f,
                        1.0f,
                        false
                    )
                    
                    if (currentY + layout.height > maxPageHeight) {
                        pdfDocument.finishPage(page)
                        pageNumber++
                        pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                        page = pdfDocument.startPage(pageInfo)
                        canvas = page.canvas
                        drawHeader(canvas, pageNumber)
                        currentY = marginTop.toFloat()
                    }
                    
                    canvas.save()
                    canvas.translate(marginX.toFloat(), currentY)
                    layout.draw(canvas)
                    canvas.restore()
                    currentY += layout.height + 12f
                }

                pdfDocument.finishPage(page)

                val filename = "تقرير_قضائي_${caseTitle.replace(" ", "_")}.pdf"
                val exportDir = File(context.cacheDir, "exports")
                if (!exportDir.exists()) exportDir.mkdirs()
                val file = File(exportDir, filename)
                file.outputStream().use {
                    pdfDocument.writeTo(it)
                }
                pdfDocument.close()

                shareReportFile(context, file, "application/pdf", "مشاركة التقرير القضائي PDF")
                _exportStatus.value = "تم تصدير مستند الـ PDF للتقرير القضائي ومشاركته بنجاح!"
            } catch (e: Exception) {
                e.printStackTrace()
                _exportStatus.value = "خطأ أثناء محاولة تصدير مستند PDF: ${e.message}"
            }
        }
    }

    // --- Compatible Word Doc Exporter using HTML XML wrapper representation ---
    fun exportReportToWord(context: Context, caseTitle: String, reportText: String) {
        viewModelScope.launch {
            try {
                val formattedDate = java.text.SimpleDateFormat("yyyy/MM/dd", java.util.Locale.getDefault()).format(java.util.Date())
                val htmlBuilder = StringBuilder()
                htmlBuilder.append("""
                <!DOCTYPE html>
                <html dir="rtl" lang="ar">
                <head>
                <meta charset="utf-8">
                <style>
                    body {
                        font-family: 'Arial', sans-serif;
                        line-height: 1.6;
                        margin: 40px;
                        color: #333333;
                        text-align: right;
                    }
                    h1 {
                        color: #12355B;
                        text-align: center;
                        border-bottom: 2px solid #12355B;
                        padding-bottom: 10px;
                        font-size: 24px;
                    }
                    h2 {
                        color: #1A5276;
                        font-size: 18px;
                        border-bottom: 1px solid #ddd;
                        padding-bottom: 5px;
                        margin-top: 30px;
                    }
                    p {
                        font-size: 14px;
                        text-align: justify;
                    }
                    .header-table {
                        width: 100%;
                        border-collapse: collapse;
                        margin-bottom: 30px;
                    }
                    .header-table td {
                        padding: 5px;
                        font-size: 12px;
                        color: #555;
                    }
                    .footer {
                        text-align: center;
                        margin-top: 50px;
                        font-size: 11px;
                        color: #777;
                        border-top: 1px solid #ddd;
                        padding-top: 10px;
                    }
                </style>
                </head>
                <body>
                    <table class="header-table">
                        <tr>
                            <td style="text-align: right;">الجمهورية اليمنية<br>المحكمة القضائية / الشؤون القانونية</td>
                            <td style="text-align: left;">التاريخ: $formattedDate</td>
                        </tr>
                    </table>
                    
                    <h1>تقرير القاضي والمستشار المساعد بالذكاء الاصطناعي</h1>
                    <h3 style="text-align: center; color: #555;">موضوع البحث والنزاع: $caseTitle</h3>
                    <hr>
                """)

                val cleanReport = reportText
                    .replace("\n\n", "</p><p>")
                    .replace("\n", "<br>")
                    .replace("**", "<b>")
                    .replace("<b><b>", "<b>")
                    .replace("</b></b>", "</b>")

                htmlBuilder.append("<p>$cleanReport</p>")
                htmlBuilder.append("""
                    <div class="footer">
                        تم استخراج هذا التقرير القضائي الاستشاري عبر تطبيق "القوانين القضائية اليمنية" المدعم بالذكاء الاصطناعي للمحامين والقضاة.
                    </div>
                </body>
                </html>
                """)

                val filename = "تقرير_قضائي_${caseTitle.replace(" ", "_")}.doc"
                val exportDir = File(context.cacheDir, "exports")
                if (!exportDir.exists()) exportDir.mkdirs()
                val file = File(exportDir, filename)
                file.writeText(htmlBuilder.toString(), Charsets.UTF_8)

                shareReportFile(context, file, "application/msword", "مشاركة التقرير القضائي Word")
                _exportStatus.value = "تم تصدير مستند القوانين بصيغة ملف Word ومشاركته بنجاح!"
            } catch (e: Exception) {
                e.printStackTrace()
                _exportStatus.value = "خطأ أثناء محاولة تصدير ملف Word: ${e.message}"
            }
        }
    }

    private fun shareReportFile(context: Context, file: File, mimeType: String, title: String) {
        val fileUri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_STREAM, fileUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(intent, title)
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    // --- CSV Export Logic ---
    fun exportLawToCsv(context: Context, law: Law, articles: List<LawArticle>) {
        viewModelScope.launch {
            try {
                val csvHeader = "ID,MadaNumber,Chapter,Text,Explanation\n"
                val csvContent = StringBuilder(csvHeader)
                articles.forEach { article ->
                    val cleanText = article.text.replace("\"", "\"\"").replace("\n", " ")
                    val cleanExpl = article.explanation.replace("\"", "\"\"").replace("\n", " ")
                    csvContent.append("${article.id},${article.articleNumber},\"${article.chapterTitle}\",\"$cleanText\",\"$cleanExpl\"\n")
                }

                val filename = "${law.title.replace(" ", "_")}.csv"
                val exportDir = File(context.cacheDir, "exports")
                if (!exportDir.exists()) exportDir.mkdirs()
                val file = File(exportDir, filename)
                file.writeText(csvContent.toString(), Charsets.UTF_8)

                val fileUri: Uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )

                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_SUBJECT, "تصدير قوانين: ${law.title}")
                    putExtra(Intent.EXTRA_STREAM, fileUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                val chooser = Intent.createChooser(intent, "تصدير قاعدة البيانات CSV")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)

                _exportStatus.value = "تم تصدير القانون بنجاح كملف CSV ومشاركته!"
            } catch (e: Exception) {
                e.printStackTrace()
                _exportStatus.value = "خطأ أثناء محاولة تصدير ملف CSV: ${e.message}"
            }
        }
    }

    class Factory(private val repository: LawRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(LawViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return LawViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
