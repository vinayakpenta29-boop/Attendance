package com.vivah.biodatamaker.pdf

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.vivah.biodatamaker.R
import com.vivah.biodatamaker.model.AppLanguage
import com.vivah.biodatamaker.model.BiodataState
import com.vivah.biodatamaker.ui.KundliChartView
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the Marriage Biodata onto an exact ISO A4 Portrait canvas (595 x 842 pt = 210 x 297 mm)
 * and exports a print-ready A4 PDF file.
 */
object A4BiodataRenderer {

    const val A4_WIDTH_PT = 595
    const val A4_HEIGHT_PT = 842

    fun drawA4Page(context: Context, canvas: Canvas, state: BiodataState) {
        val w = A4_WIDTH_PT.toFloat()
        val h = A4_HEIGHT_PT.toFloat()
        val theme = state.theme
        val lang = state.language

        // 1. Cream/Ivory A4 Background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.pageBackgroundColor
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // Subtle Gold Ornamental Outer Border
        val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accentGoldColor
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRect(10f, 10f, w - 10f, h - 10f, outerBorderPaint)

        // 2. Left Vertical Ribbon Sidebar (matching Parichay Patra reference)
        val sidebarLeft = 18f
        val sidebarRight = 112f
        val sidebarTop = 18f
        val sidebarBottom = h - 18f

        val sidebarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                sidebarLeft, sidebarTop, sidebarLeft, sidebarBottom,
                theme.sidebarTopColor, theme.sidebarBottomColor,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(sidebarLeft, sidebarTop, sidebarRight, sidebarBottom, sidebarPaint)

        // Gold vertical inner stripe on sidebar
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDE68A")
            strokeWidth = 1.5f
        }
        canvas.drawLine(sidebarRight - 4f, sidebarTop, sidebarRight - 4f, sidebarBottom, stripePaint)

        // Top Ganesha Sacred Emblem inside Sidebar
        val emblemSize = 72
        val emblemLeft = ((sidebarLeft + sidebarRight) / 2f - emblemSize / 2f).toInt()
        val emblemTop = (sidebarTop + 18f).toInt()
        ContextCompat.getDrawable(context, R.drawable.ic_ganesha_emblem)?.let { drawable ->
            drawable.setBounds(emblemLeft, emblemTop, emblemLeft + emblemSize, emblemTop + emblemSize)
            drawable.draw(canvas)
        }

        // Vertical Stacked Title ("प रि च य - प त्र" or "B I O D A T A")
        val verticalChars = if (lang == AppLanguage.MARATHI) {
            listOf("प", "रि", "च", "य", "-", "प", "त्र")
        } else {
            listOf("B", "I", "O", "D", "A", "T", "A")
        }

        val sidebarTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = if (lang == AppLanguage.MARATHI) 38f else 34f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val sidebarShadowPaint = Paint(sidebarTextPaint).apply {
            color = Color.parseColor("#40000000")
        }

        var charY = emblemTop + emblemSize + 68f
        val charStep = if (lang == AppLanguage.MARATHI) 66f else 64f
        val centerX = (sidebarLeft + sidebarRight) / 2f
        for (ch in verticalChars) {
            canvas.drawText(ch, centerX + 1.5f, charY + 1.5f, sidebarShadowPaint)
            canvas.drawText(ch, centerX, charY, sidebarTextPaint)
            charY += charStep
        }

        // 3. Right Content Area Coordinates
        val contentLeft = 132f
        val contentRight = w - 24f

        // Sacred Header ("|| श्री गणेशाय नमः ||")
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accentGoldColor
            textSize = 15.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(state.sacredHeader, (contentLeft + contentRight) / 2f, 44f, headerPaint)

        // 4. Exact 3.5 x 4.5 cm Portrait Photo Box (35mm x 45mm = 99.2pt x 127.6pt)
        val photoW = 99.2f
        val photoH = 127.6f
        val photoRight = contentRight
        val photoLeft = photoRight - photoW
        val photoTop = 62f
        val photoBottom = photoTop + photoH
        val photoRect = RectF(photoLeft, photoTop, photoRight, photoBottom)

        // Photo Frame Shadow & Double Border
        val frameBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
            style = Paint.Style.FILL
        }
        canvas.drawRect(photoRect, frameBgPaint)

        state.photoBitmap?.let { bmp ->
            canvas.save()
            canvas.clipRect(photoRect)

            val viewRatio = photoW / photoH
            val bmpRatio = bmp.width.toFloat() / bmp.height.toFloat()
            val baseScale = if (bmpRatio > viewRatio) {
                photoH / bmp.height.toFloat()
            } else {
                photoW / bmp.width.toFloat()
            }
            val finalScale = baseScale * state.photoZoom
            val drawW = bmp.width * finalScale
            val drawH = bmp.height * finalScale
            val dx = photoLeft + (photoW - drawW) / 2f
            val maxPanY = ((drawH - photoH) / 2f).coerceAtLeast(20f)
            val dy = photoTop + (photoH - drawH) / 2f + (state.photoPanY * maxPanY)

            val destRect = RectF(dx, dy, dx + drawW, dy + drawH)
            canvas.drawBitmap(bmp, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
        } ?: run {
            val phPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 10.5f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("3.5 × 4.5 cm", photoRect.centerX(), photoRect.centerY() - 4f, phPaint)
            canvas.drawText("Photo", photoRect.centerX(), photoRect.centerY() + 10f, phPaint)
        }

        val photoBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accentGoldColor
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRect(photoRect, photoBorderPaint)

        // 5. Name & Core Birth Info (next to Photo)
        var curY = 82f
        val nameLabel = if (lang == AppLanguage.MARATHI) "नांव :" else "Name :"
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryTextColor
            textSize = 16.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText("$nameLabel ${state.fullName}", contentLeft, curY, namePaint)
        curY += 25f

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }

        val colonX = contentLeft + 88f
        val valX = colonX + 10f

        val dobStr = KundliChartView.formatNumber(state.birthDay, lang).padStart(2, if (lang == AppLanguage.MARATHI) '०' else '0') +
                "." + KundliChartView.formatNumber(state.birthMonth, lang).padStart(2, if (lang == AppLanguage.MARATHI) '०' else '0') +
                "." + KundliChartView.formatNumber(state.birthYear, lang)

        val timeStr = formatBirthTime(state.birthHour, state.birthMinute, lang)
        val placeStr = if (lang == AppLanguage.MARATHI) state.birthCity.nameMr else state.birthCity.nameEn

        val coreRows = listOf(
            (if (lang == AppLanguage.MARATHI) "जन्म तारीख" else "Birth Date") to dobStr,
            (if (lang == AppLanguage.MARATHI) "जन्म वेळ" else "Birth Time") to timeStr,
            (if (lang == AppLanguage.MARATHI) "जन्म ठिकाण" else "Birth Place") to placeStr
        )

        for ((lbl, v) in coreRows) {
            canvas.drawText(lbl, contentLeft, curY, labelPaint)
            canvas.drawText(":", colonX, curY, labelPaint)
            canvas.drawText(v, valX, curY, valuePaint)
            curY += 21f
        }

        // Dynamic Personal Fields
        for (field in state.personalFields) {
            if (field.value.isBlank() && field.labelMr.isBlank() && field.labelEn.isBlank()) continue
            val maxValW = (if (curY < photoBottom + 10f) photoLeft - 8f else contentRight) - valX
            canvas.drawText(field.displayLabel(lang), contentLeft, curY, labelPaint)
            canvas.drawText(":", colonX, curY, labelPaint)
            curY = drawWrappedText(canvas, field.value, valX, curY, maxValW, valuePaint, 17f)
            curY += 4f
        }

        // 6. Family Details Section ("कौटुंबिक माहिती :" / "Family Details :")
        curY = maxOf(curY + 8f, photoBottom + 18f)
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.sectionTitleColor
            textSize = 15f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val familyHeader = if (lang == AppLanguage.MARATHI) "कौटुंबिक माहिती :" else "Family Details :"
        canvas.drawText(familyHeader, contentLeft, curY, sectionPaint)
        curY += 22f

        for (field in state.familyFields) {
            if (field.value.isBlank() && field.labelMr.isBlank() && field.labelEn.isBlank()) continue
            val maxValW = contentRight - valX
            canvas.drawText(field.displayLabel(lang), contentLeft, curY, labelPaint)
            canvas.drawText(":", colonX, curY, labelPaint)
            curY = drawWrappedText(canvas, field.value, valX, curY, maxValW, valuePaint, 17f)
            curY += 3f
        }

        // Dashed Divider Line before Kundli Section
        val dividerY = maxOf(curY + 8f, h - 245f)
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accentGoldColor
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            pathEffect = DashPathEffect(floatArrayOf(5f, 4f), 0f)
        }
        canvas.drawLine(contentLeft, dividerY, contentRight, dividerY, dashPaint)

        // 7. Bottom Left: Avakahada Chakra Details & Bottom Right: Lagna Kundli Chart
        val kundliSectionTop = dividerY + 18f
        val k = state.kundliData

        val avakahadaRows = listOf(
            (if (lang == AppLanguage.MARATHI) "जन्म नाव" else "Birth Name") to k.janmaAkshar,
            (if (lang == AppLanguage.MARATHI) "नक्षत्र" else "Nakshatra") to (if (lang == AppLanguage.MARATHI) k.nakshatraMr else k.nakshatraEn),
            (if (lang == AppLanguage.MARATHI) "चरण" else "Charan") to formatCharan(k.charan, lang),
            (if (lang == AppLanguage.MARATHI) "राशी" else "Rashi") to (if (lang == AppLanguage.MARATHI) k.rashiMr else k.rashiEn),
            (if (lang == AppLanguage.MARATHI) "नाडी" else "Nadi") to (if (lang == AppLanguage.MARATHI) k.nadiMr else k.nadiEn),
            (if (lang == AppLanguage.MARATHI) "योनि" else "Yoni") to (if (lang == AppLanguage.MARATHI) k.yoniMr else k.yoniEn),
            (if (lang == AppLanguage.MARATHI) "गण" else "Gan") to (if (lang == AppLanguage.MARATHI) k.ganMr else k.ganEn),
            (if (lang == AppLanguage.MARATHI) "पाद" else "Pad") to (if (lang == AppLanguage.MARATHI) k.padMr else k.padEn)
        )

        val kLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.sectionTitleColor
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val kValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.valueBlueColor
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }

        var ky = kundliSectionTop + 14f
        val kColonX = contentLeft + 62f
        val kValX = kColonX + 8f
        for ((kl, kv) in avakahadaRows) {
            canvas.drawText(kl, contentLeft, ky, kLabelPaint)
            canvas.drawText(":", kColonX, ky, kLabelPaint)
            canvas.drawText(kv, kValX, ky, kValPaint)
            ky += 18.5f
        }

        // Right: Lagna Kundli Title + Curved-Petal Chart
        val chartW = 215f
        val chartH = 152f
        val chartRight = contentRight
        val chartLeft = chartRight - chartW
        val chartTop = kundliSectionTop + 16f
        val chartBottom = chartTop + chartH

        val kundliHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryTextColor
            textSize = 13.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val kundliTitle = if (lang == AppLanguage.MARATHI) "卐 लग्न कुंडली 卐" else "卐 Lagna Kundli 卐"
        canvas.drawText(kundliTitle, (chartLeft + chartRight) / 2f, kundliSectionTop + 8f, kundliHeaderPaint)

        KundliChartView.drawKundli(
            canvas,
            RectF(chartLeft, chartTop, chartRight, chartBottom),
            k,
            lang
        )

        // 8. Bottom Traditional Ornamental Divider
        val bottomY = h - 28f
        val ornamentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accentGoldColor
            strokeWidth = 1.5f
        }
        val midX = (contentLeft + contentRight) / 2f
        canvas.drawLine(contentLeft + 30f, bottomY, midX - 36f, bottomY, ornamentPaint)
        canvas.drawLine(midX + 36f, bottomY, contentRight - 30f, bottomY, ornamentPaint)
        for (i in -2..2) {
            canvas.drawCircle(midX + i * 11f, bottomY, if (i == 0) 4.2f else 2.8f, ornamentPaint)
        }
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        paint: Paint,
        lineHeight: Float
    ): Float {
        if (text.isBlank()) return startY + lineHeight
        val words = text.split(" ")
        var line = ""
        var y = startY
        for (word in words) {
            val test = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(test) <= maxWidth) {
                line = test
            } else {
                if (line.isNotEmpty()) {
                    canvas.drawText(line, x, y, paint)
                    y += lineHeight
                }
                line = word
            }
        }
        if (line.isNotEmpty()) {
            canvas.drawText(line, x, y, paint)
            y += lineHeight
        }
        return y
    }

    private fun formatBirthTime(hour24: Int, minute: Int, lang: AppLanguage): String {
        val h12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val hStr = KundliChartView.formatNumber(h12, lang)
        val mStr = KundliChartView.formatNumber(minute, lang)
            .padStart(2, if (lang == AppLanguage.MARATHI) '०' else '0')

        return if (lang == AppLanguage.MARATHI) {
            val period = when (hour24) {
                in 4..11 -> "सकाळी"
                in 12..15 -> "दुपारी"
                in 16..19 -> "सायंकाळी"
                else -> "रात्री"
            }
            "$period $hStr.$mStr मि."
        } else {
            val amPm = if (hour24 < 12) "AM" else "PM"
            "$hStr:$mStr $amPm"
        }
    }

    private fun formatCharan(charan: Int, lang: AppLanguage): String {
        return if (lang == AppLanguage.MARATHI) {
            when (charan) {
                1 -> "प्रथम"
                2 -> "द्वितीय"
                3 -> "तृतीय"
                else -> "चतुर्थ"
            }
        } else {
            "Pada $charan"
        }
    }

    /**
     * Exports the biodata as a crisp A4 Portrait PDF file and returns its shareable URI.
     */
    fun exportToA4Pdf(context: Context, state: BiodataState): Pair<Uri, String> {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, 1).create()
        val page = document.startPage(pageInfo)

        drawA4Page(context, page.canvas, state)
        document.finishPage(page)

        val safeName = state.fullName
            .replace(Regex("[^a-zA-Z0-9\\u0900-\\u097F]+"), "_")
            .trim('_')
            .ifBlank { "Marriage_Biodata" }
        val fileName = "Biodata_${safeName}_A4.pdf"

        // Save copy in app cache for instant FileProvider sharing
        val cacheDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val cacheFile = File(cacheDir, fileName)
        FileOutputStream(cacheFile).use { out ->
            document.writeTo(out)
        }

        // Also save to public Downloads folder
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val resolver = context.contentResolver
            resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)?.let { downloadUri ->
                resolver.openOutputStream(downloadUri)?.use { out ->
                    cacheFile.inputStream().copyTo(out)
                }
            }
        } else {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!downloadsDir.exists()) downloadsDir.mkdirs()
            val outFile = File(downloadsDir, fileName)
            cacheFile.copyTo(outFile, overwrite = true)
        }

        document.close()

        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cacheFile
        )
        return shareUri to fileName
    }
}
