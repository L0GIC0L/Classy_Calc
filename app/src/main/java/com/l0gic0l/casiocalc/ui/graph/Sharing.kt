package com.l0gic0l.casiocalc.ui.graph

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import com.l0gic0l.casiocalc.data.GraphType
import com.l0gic0l.casiocalc.math.format.RowText
import java.io.File
import java.math.BigDecimal
import java.math.MathContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Asks which app gets a file with this [name], after [write] has made it. Only the last file of each name is kept. */
private suspend fun Context.share(name: String, type: String, title: String, text: String, write: (File) -> Unit) {
    val file = File(cacheDir, "shared/$name")
    withContext(Dispatchers.IO) { file.parentFile!!.mkdirs(); write(file) }
    val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
    val send = Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, uri).putExtra(Intent.EXTRA_TEXT, text).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    // The clip lets the list of apps show what is being shared.
    send.clipData = ClipData.newRawUri(null, uri)
    startActivity(Intent.createChooser(send, title))
}

/** The functions as text, one on each line. */
internal fun written(plots: List<Plot>): String = plots.joinToString("\n") { p ->
    "${p.label} ${p.fn.side.sign} ${RowText.linear(p.fn.expr)}" + if (p.fn.type == GraphType.PARAM) "\nYt${p.index + 1} = ${RowText.linear(p.fn.expr2)}" else ""
}

internal suspend fun Context.shareGraph(picture: ImageBitmap, plots: List<Plot>) {
    // The picture may live on the graphics chip, where it cannot be written from.
    val bitmap = picture.asAndroidBitmap().let { if (it.config == Bitmap.Config.HARDWARE) it.copy(Bitmap.Config.ARGB_8888, false) else it }
    share("graph.png", "image/png", "Share graph", written(plots)) { file -> file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } }
}

internal suspend fun Context.shareTable(xs: List<Double>, plots: List<Plot>) = share("table.csv", "text/csv", "Share table", written(plots)) { it.writeText(csv(xs, plots)) }

/** The table as spreadsheets read it, with 12 digits instead of the few on the screen. A value that does not exist is left empty. */
internal fun csv(xs: List<Double>, plots: List<Plot>): String = buildString {
    append((listOf("X") + plots.map { it.label }).joinToString(",")).append("\r\n")
    for (x in xs) append((listOf(x) + plots.map { it.f.eval(x) }).joinToString(",") { if (it.isFinite()) plain(it) else "" }).append("\r\n")
}

private fun plain(v: Double): String = if (v == 0.0) "0" else BigDecimal(v).round(MathContext(12)).stripTrailingZeros().let { if (it.scale() in -15..20) it.toPlainString() else it.toString() }
