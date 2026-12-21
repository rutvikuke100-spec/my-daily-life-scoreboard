package com.example.export

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.AppLanguage
import com.example.data.DateUtils
import com.example.data.PLEDGE_TEXT
import com.example.data.PLEDGE_TITLE
import com.example.data.SectionId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder

object ScorecardExporter {

    fun buildReportText(
        userName: String,
        dateKey: String,
        sectionScores: Map<SectionId, Int>,
        sectionMaxes: Map<SectionId, Int>,
        grandTotal: Int,
        maxPossible: Int,
        streakDays: Int,
        language: AppLanguage,
        customSectionTitles: Map<SectionId, String> = emptyMap()
    ): String {
        val displayName = userName.trim().ifEmpty {
            if (language == AppLanguage.MR) "साधक" else "Friend"
        }
        val displayDate =
            "${DateUtils.formatDisplay(dateKey, language)} (${DateUtils.formatDayOfWeek(dateKey, language)})"

        return buildString {
            if (language == AppLanguage.MR) {
                appendLine("🌟 दैनिक जीवनसंकल्प स्कोअरकार्ड 🌟")
                appendLine("नाव: $displayName")
                appendLine("दिनांक: $displayDate")
                if (streakDays > 0) appendLine("🔥 स्ट्रीक: $streakDays दिवस (५०+ गुण)")
                appendLine("━━━━━━━━━━━━━━━━━━")
                SectionId.entries.forEach { section ->
                    val score = sectionScores[section] ?: 0
                    val max = sectionMaxes[section] ?: section.defaultMax
                    appendLine("${section.localizedTitle(language, customSectionTitles)}: $score / $max गुण")
                }
                appendLine("━━━━━━━━━━━━━━━━━━")
                appendLine("एकूण स्कोअर: $grandTotal / $maxPossible गुण")
            } else {
                appendLine("🌟 JeevanSankalp Daily Scorecard 🌟")
                appendLine("Name: $displayName")
                appendLine("Date: $displayDate")
                if (streakDays > 0) appendLine("🔥 Streak: $streakDays days (50+ pts)")
                appendLine("━━━━━━━━━━━━━━━━━━")
                SectionId.entries.forEach { section ->
                    val score = sectionScores[section] ?: 0
                    val max = sectionMaxes[section] ?: section.defaultMax
                    appendLine("${section.localizedTitle(language, customSectionTitles)}: $score / $max pts")
                }
                appendLine("━━━━━━━━━━━━━━━━━━")
                appendLine("Total Score: $grandTotal / $maxPossible pts")
            }
            appendLine()
            appendLine(PLEDGE_TITLE)
            append(PLEDGE_TEXT)
        }
    }

    fun copyToClipboard(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Jivansankalp Scorecard", text))
    }

    fun shareOnWhatsApp(context: Context, text: String) {
        val encoded = URLEncoder.encode(text, "UTF-8")
        val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=$encoded")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val canHandleWa = waIntent.resolveActivity(context.packageManager) != null
        if (canHandleWa) {
            runCatching { context.startActivity(waIntent) }
        } else {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(sendIntent, "Share Scorecard").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(chooser) }
        }
    }

    sealed class ImageExportResult {
        data object SavedToGallery : ImageExportResult()
        data object OpenedShareSheet : ImageExportResult()
        data object Failed : ImageExportResult()
    }

    suspend fun shareSummaryCardImage(
        context: Context,
        userName: String,
        dateKey: String,
        sectionScores: Map<SectionId, Int>,
        sectionMaxes: Map<SectionId, Int>,
        grandScore: Int,
        maxPossible: Int,
        streakDays: Int,
        language: AppLanguage,
        captionText: String,
        customSectionTitles: Map<SectionId, String> = emptyMap()
    ): ImageExportResult = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderScorecardBitmap(
                context = context,
                userName = userName,
                dateKey = dateKey,
                sectionScores = sectionScores,
                sectionMaxes = sectionMaxes,
                grandScore = grandScore,
                maxPossible = maxPossible,
                streakDays = streakDays,
                language = language,
                customSectionTitles = customSectionTitles
            )
            val dir = File(context.cacheDir, "scorecards").apply { mkdirs() }
            val file = File(dir, "Jivansankalp_${dateKey}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bitmap.recycle()
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            withContext(Dispatchers.Main) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, captionText)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val title = if (language == AppLanguage.MR) "आजचे कार्ड शेअर करा" else "Share Today's Card"
                val chooser = Intent.createChooser(shareIntent, title).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            }
            ImageExportResult.OpenedShareSheet
        }.getOrElse { ImageExportResult.Failed }
    }

    suspend fun exportSummaryImage(
        context: Context,
        userName: String,
        dateKey: String,
        sectionScores: Map<SectionId, Int>,
        sectionMaxes: Map<SectionId, Int>,
        grandScore: Int,
        maxPossible: Int,
        streakDays: Int,
        language: AppLanguage,
        customSectionTitles: Map<SectionId, String> = emptyMap()
    ): ImageExportResult = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderScorecardBitmap(
                context = context,
                userName = userName,
                dateKey = dateKey,
                sectionScores = sectionScores,
                sectionMaxes = sectionMaxes,
                grandScore = grandScore,
                maxPossible = maxPossible,
                streakDays = streakDays,
                language = language,
                customSectionTitles = customSectionTitles
            )

            val fileName = "Jivansankalp_${dateKey}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Jivansankalp")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext ImageExportResult.Failed
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                bitmap.recycle()
                ImageExportResult.SavedToGallery
            } else {
                val dir = File(context.cacheDir, "scorecards").apply { mkdirs() }
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                bitmap.recycle()
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                withContext(Dispatchers.Main) {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(shareIntent, "Share Scorecard Image").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(chooser)
                }
                ImageExportResult.OpenedShareSheet
            }
        }.getOrElse { ImageExportResult.Failed }
    }

    private fun renderScorecardBitmap(
        context: Context,
        userName: String,
        dateKey: String,
        sectionScores: Map<SectionId, Int>,
        sectionMaxes: Map<SectionId, Int>,
        grandScore: Int,
        maxPossible: Int,
        streakDays: Int,
        language: AppLanguage,
        customSectionTitles: Map<SectionId, String> = emptyMap()
    ): Bitmap {
        val width = 1080
        val height = 1660
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val devanagariTypeface = ResourcesCompat.getFont(context, R.font.noto_sans_devanagari)
            ?: Typeface.DEFAULT
        val boldTypeface = Typeface.create(devanagariTypeface, Typeface.BOLD)

        // Rich dark emerald green canvas matching the app theme
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B1410")
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Emerald header card with gradient
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), 370f,
                Color.parseColor("#065F46"),
                Color.parseColor("#047857"),
                Shader.TileMode.CLAMP
            )
        }
        val headerRect = RectF(48f, 48f, width - 48f, 370f)
        canvas.drawRoundRect(headerRect, 36f, 36f, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f
            typeface = boldTypeface
            textAlign = Paint.Align.CENTER
        }
        val headerTitle = if (language == AppLanguage.MR) {
            "जीवनसंकल्प स्कोअरकार्ड"
        } else {
            "JeevanSankalp Scorecard"
        }
        canvas.drawText(headerTitle, width / 2f, 150f, titlePaint)

        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D1FAE5")
            textSize = 36f
            typeface = devanagariTypeface
            textAlign = Paint.Align.CENTER
        }
        val displayName = userName.trim().ifEmpty {
            if (language == AppLanguage.MR) "साधक" else "Friend"
        }
        val namePrefix = if (language == AppLanguage.MR) "नमस्कार" else "Hello"
        canvas.drawText("$namePrefix, $displayName", width / 2f, 224f, namePaint)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A7F3D0")
            textSize = 29f
            typeface = devanagariTypeface
            textAlign = Paint.Align.CENTER
        }
        val streakSuffix = if (streakDays > 0) {
            if (language == AppLanguage.MR) " • 🔥 $streakDays दिवस" else " • 🔥 $streakDays days"
        } else ""
        canvas.drawText(
            "${DateUtils.formatDisplay(dateKey, language)} • ${DateUtils.formatDayOfWeek(dateKey, language)}$streakSuffix",
            width / 2f,
            296f,
            datePaint
        )

        // Grand Score card
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#13201A") }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#284135")
        }
        val scoreRect = RectF(48f, 412f, width - 48f, 610f)
        canvas.drawRoundRect(scoreRect, 32f, 32f, cardPaint)
        canvas.drawRoundRect(scoreRect, 32f, 32f, borderPaint)

        val grandLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9FB8AC")
            textSize = 32f
            typeface = devanagariTypeface
            textAlign = Paint.Align.CENTER
        }
        val totalLabel = if (language == AppLanguage.MR) "आजचा एकूण स्कोअर" else "Today's Total Score"
        canvas.drawText(totalLabel, width / 2f, 476f, grandLabelPaint)

        val grandValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#34D399")
            textSize = 80f
            typeface = boldTypeface
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("$grandScore / $maxPossible", width / 2f, 566f, grandValuePaint)

        // Section breakdown cards
        var topY = 648f
        val rowHeight = 114f
        val gap = 22f
        val secTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6F4EC")
            textSize = 31f
            typeface = boldTypeface
        }
        val secScorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#34D399")
            textSize = 34f
            typeface = boldTypeface
            textAlign = Paint.Align.RIGHT
        }
        val barBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E3329")
        }
        val barFgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#34D399")
        }

        SectionId.entries.forEach { section ->
            val rect = RectF(48f, topY, width - 48f, topY + rowHeight)
            canvas.drawRoundRect(rect, 26f, 26f, cardPaint)
            canvas.drawRoundRect(rect, 26f, 26f, borderPaint)

            val sc = sectionScores[section] ?: 0
            val max = (sectionMaxes[section] ?: section.defaultMax).coerceAtLeast(1)
            val ptsSuffix = if (language == AppLanguage.MR) "गु." else "pts"
            canvas.drawText(section.localizedTitle(language, customSectionTitles), 84f, topY + 50f, secTitlePaint)
            canvas.drawText("$sc/$max $ptsSuffix", width - 84f, topY + 52f, secScorePaint)

            val progressBg = RectF(84f, topY + 74f, width - 84f, topY + 90f)
            canvas.drawRoundRect(progressBg, 8f, 8f, barBgPaint)
            val fraction = (sc.toFloat() / max.toFloat()).coerceIn(0f, 1f)
            if (fraction > 0f) {
                val progressFg = RectF(
                    84f,
                    topY + 74f,
                    84f + (progressBg.width() * fraction),
                    topY + 90f
                )
                canvas.drawRoundRect(progressFg, 8f, 8f, barFgPaint)
            }

            topY += rowHeight + gap
        }

        // Life Pledge card
        val pledgeTop = topY + 20f
        val pledgeRect = RectF(48f, pledgeTop, width - 48f, height - 56f)
        val pledgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2A1D06") }
        val pledgeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#D97706")
        }
        canvas.drawRoundRect(pledgeRect, 32f, 32f, pledgeBgPaint)
        canvas.drawRoundRect(pledgeRect, 32f, 32f, pledgeBorderPaint)

        val pledgeTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FCD34D")
            textSize = 36f
            typeface = boldTypeface
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(PLEDGE_TITLE, width / 2f, pledgeTop + 68f, pledgeTitlePaint)

        val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FEF3C7")
            textSize = 31f
            typeface = devanagariTypeface
        }
        val textWidth = (width - 180)
        val staticLayout = StaticLayout.Builder
            .obtain(PLEDGE_TEXT, 0, PLEDGE_TEXT.length, quotePaint, textWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(10f, 1.15f)
            .build()

        canvas.save()
        canvas.translate(90f, pledgeTop + 104f)
        staticLayout.draw(canvas)
        canvas.restore()

        return bitmap
    }
}
