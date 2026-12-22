package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.tools.CheckDigits
import com.l0gic0l.casiocalc.math.tools.Checksums
import com.l0gic0l.casiocalc.math.tools.TextCodes
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle
import com.l0gic0l.casiocalc.ui.theme.corner

/** CRCs, sums and hashes of data typed as hex or as text, and the check digits of long numbers. */
@Composable
fun ChecksumScreen(vm: CalcViewModel, onBack: () -> Unit, initialTab: Int = 0) {
    val form = rememberToolForm(vm, "checksum", "data" to "01 03 00 00 00 0A")
    ToolScreen("Checksums", onBack, form, listOf("CRC", "Sums & hashes", "Check digits"), initialTab) { tab ->
        if (tab == 2) {
            CheckDigitTab()
            return@ToolScreen
        }
        val text = form["as"] == "1"
        val data = if (text) form["data"].toByteArray() else Checksums.bytesOf(form["data"])
        ChoiceCard("The data is", listOf("Bytes in hex", "Text"), if (text) 1 else 0) { i ->
            // The same data is written the other way, where it can be.
            val hex = TextCodes.codes.first()
            if (text && i == 0) form["data"] = hex.encode(form["data"])
            if (!text && i == 1) hex.decode?.invoke(form["data"])?.let { form["data"] = it }
            form["as"] = "$i"
        }
        ToolEntries(
            form,
            Entry(
                "data", "Data", if (text) "Any text" else "e.g. 01 03 00 0A", keyboard = KeyboardType.Text, lines = 3,
                note = data?.let { if (it.size == 1) "1 byte" else "${it.size} bytes" }, error = "Hex comes in pairs of 0–9 and A–F".takeIf { data == null },
            ),
        )
        if (data == null || data.isEmpty()) return@ToolScreen
        if (tab == 0) CrcTab(form, data) else SumTab(data)
    }
}

@Composable
private fun CrcTab(form: ToolForm, data: ByteArray) {
    val picked = form.index("crc", Checksums.crcs.size)
    val crc = Checksums.crcs[picked]
    val value = crc.hex(data)
    AnswerCard(crc.name, value, crc.use)
    if (crc.name.endsWith("MODBUS")) {
        val frame = data.joinToString(" ") { "%02X".format(it) } + " " + value.drop(2) + " " + value.take(2)
        AnswerLines(listOf(Line("The whole frame", frame)), code = true)
    }
    SectionTitle("All of them")
    AnswerLines(Checksums.crcs.mapIndexed { i, c -> Line(c.name, c.hex(data), c.use, strong = i == picked) }, code = true, onTap = { form["crc"] = "$it" })
}

@Composable
private fun SumTab(data: ByteArray) {
    SectionTitle("Sums")
    AnswerLines(Checksums.sums(data).map { (name, value, use) -> Line(name, value, use) }, code = true)
    SectionTitle("Hashes")
    AnswerLines(Checksums.hashes.map { Line(it, Checksums.hash(it, data)) }, code = true)
    ToolNote("MD5 and SHA-1 still catch a damaged download, but not one that somebody changed on purpose.")
}

@Composable
private fun CheckDigitTab() {
    // These can be bank cards, so the number is kept out of the app's files and backups.
    var number by rememberSaveable { mutableStateOf("") }
    EntryRow(
        Entry("number", "Number", "e.g. 978-0-306-40615-7", keyboard = KeyboardType.Text, capitals = KeyboardCapitalization.Characters, note = "ISBN, barcode, IBAN, IMEI or card. It is not saved."),
        number, corner(24.dp),
    ) { number = it }
    val found = CheckDigits.check(number)
    for ((kind, right) in found) Verdict(right, kind, if (right) "The check digit is right" else "The check digit is wrong, so something is mistyped")
    val digits = number.filter { it.isDigit() }
    val plain = digits.length >= 2 && number.all { it.isDigit() || it == ' ' || it == '-' }
    if (found.isEmpty() && number.isNotBlank()) ToolNote("No number with a check digit that this screen knows has this length.")
    if (plain) {
        SectionTitle("The digit that belongs after it")
        AnswerTiles(listOf("Cards and IMEI (Luhn)" to "${CheckDigits.luhn(digits)}", "Barcodes and ISBN-13" to "${CheckDigits.ean(digits)}"))
    }
}
