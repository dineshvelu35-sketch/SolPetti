package com.solpetti.app.share

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.solpetti.app.R
import com.solpetti.app.data.local.dictionary.WordEntry
import com.solpetti.app.domain.practice.MeaningText
import java.io.File

/** Links used by share text, Refer a Friend and Explore More Apps. */
object AppLinks {
    /** Always the newest release's APK (CI uploads it under this fixed name). */
    const val DOWNLOAD_URL = "https://github.com/dineshvelu35-sketch/SolPetti/releases/latest/download/SolPetti.apk"
    const val DEVELOPER_PAGE = "https://play.google.com/store/apps/developer?id=Super+Apps+for+India"

    /** Our other apps that are live on Google Play (developer: Super Apps for India). */
    val moreApps = listOf(
        MoreApp("com.timepassapps.kural", R.string.more_app_kural, R.string.more_app_kural_desc),
        MoreApp("com.timepassapps.kavasam", R.string.more_app_kavasam, R.string.more_app_kavasam_desc),
        MoreApp("com.timepassapps.hanumanchalisa", R.string.more_app_hanuman, R.string.more_app_hanuman_desc),
    )
}

data class MoreApp(val packageName: String, val nameRes: Int, val descRes: Int)

object Sharing {
    private const val WHATSAPP = "com.whatsapp"
    private const val WHATSAPP_BUSINESS = "com.whatsapp.w4b"

    fun wordText(context: Context, word: WordEntry): String = buildString {
        append(word.headword)
        word.transliteration?.takeIf { it.isNotBlank() }?.let { append(" ($it)") }
        append("\n")
        word.meaningEn?.let { append(MeaningText.short(it, maxLen = 120)).append("\n") }
        word.meaningTa?.let { append(MeaningText.short(it, maxLen = 120)).append("\n") }
        append("\n").append(context.getString(R.string.share_footer, AppLinks.DOWNLOAD_URL))
    }

    fun referText(context: Context): String = context.getString(R.string.refer_message, AppLinks.DOWNLOAD_URL)

    fun shareText(context: Context, text: String, whatsappOnly: Boolean = false) {
        val base = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        if (whatsappOnly && launchWhatsApp(context, base)) return
        start(context, Intent.createChooser(base, context.getString(R.string.share_title)))
    }

    /** Draws the word as a square card image and opens the share sheet (WhatsApp first if asked). */
    fun shareWordCard(context: Context, word: WordEntry, whatsappOnly: Boolean = false) {
        val uri = runCatching { writeCard(context, word) }.getOrNull()
        if (uri == null) {
            shareText(context, wordText(context, word), whatsappOnly)
            return
        }
        val base = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, wordText(context, word))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (whatsappOnly && launchWhatsApp(context, base)) return
        start(context, Intent.createChooser(base, context.getString(R.string.share_title)))
    }

    fun openApp(context: Context, packageName: String) {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
        if (!tryStart(context, market)) {
            start(context, Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")))
        }
    }

    fun openUrl(context: Context, url: String) = start(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    private fun launchWhatsApp(context: Context, base: Intent): Boolean =
        listOf(WHATSAPP, WHATSAPP_BUSINESS).any { pkg -> tryStart(context, Intent(base).setPackage(pkg)) }

    private fun tryStart(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    private fun start(context: Context, intent: Intent) {
        if (!tryStart(context, intent)) {
            Toast.makeText(context, R.string.share_no_app, Toast.LENGTH_SHORT).show()
        }
    }

    // ---- Card image ----

    private fun writeCard(context: Context, word: WordEntry): Uri {
        val size = 1080
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val ink = 0xFF1E1B16.toInt()
        val cream = 0xFFF0ECE1.toInt()
        val teal = 0xFF94C2C2.toInt()
        c.drawColor(cream)

        val tamilBold = ResourcesCompat.getFont(context, R.font.noto_sans_tamil_bold) ?: Typeface.DEFAULT_BOLD
        val tamil = ResourcesCompat.getFont(context, R.font.noto_sans_tamil_regular) ?: Typeface.DEFAULT
        val latinBold = ResourcesCompat.getFont(context, R.font.noto_sans_bold) ?: Typeface.DEFAULT_BOLD
        val latin = ResourcesCompat.getFont(context, R.font.noto_sans_regular) ?: Typeface.DEFAULT
        fun isTamil(s: String) = s.any { it.code in 0x0B80..0x0BFF }

        // White card with the app's thick black outline.
        val card = RectF(70f, 70f, size - 70f, size - 190f)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; style = Paint.Style.STROKE; strokeWidth = 6f }
        c.drawRoundRect(card, 48f, 48f, fill)
        c.drawRoundRect(card, 48f, 48f, stroke)

        val inner = (card.width() - 120f).toInt()
        var y = card.top + 80f
        fun draw(text: String, sizePx: Float, face: Typeface, color: Int = ink, maxLines: Int = 4): Float {
            val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = sizePx; typeface = face; this.color = color }
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, p, inner)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setMaxLines(maxLines)
                .setEllipsize(android.text.TextUtils.TruncateAt.END)
                .setLineSpacing(0f, 1.1f)
                .build()
            c.save(); c.translate(card.left + 60f, y); layout.draw(c); c.restore()
            return layout.height.toFloat()
        }

        y += draw(word.headword, 104f, if (isTamil(word.headword)) tamilBold else latinBold, maxLines = 2) + 10f
        word.transliteration?.takeIf { it.isNotBlank() }?.let { y += draw(it, 40f, latin, 0xFF6B6559.toInt(), 1) + 10f }
        // Teal rule between word and meanings.
        val rule = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = teal; strokeWidth = 10f; strokeCap = Paint.Cap.ROUND }
        y += 24f
        c.drawLine(card.left + 60f, y, card.left + 220f, y, rule)
        y += 40f
        word.meaningEn?.let { y += draw(MeaningText.short(it, 110), 50f, latin, maxLines = 3) + 20f }
        word.meaningTa?.let { draw(MeaningText.short(it, 110), 50f, tamil, maxLines = 3) }

        // Footer: app name and where to get it.
        val footer = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 44f; typeface = tamilBold; color = ink }
        c.drawText(context.getString(R.string.share_card_footer), 80f, size - 100f, footer)
        val small = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 30f; typeface = latin; color = 0xFF6B6559.toInt() }
        c.drawText(context.getString(R.string.share_card_tagline), 80f, size - 52f, small)

        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "solpetti-${word.id}.png")
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}
