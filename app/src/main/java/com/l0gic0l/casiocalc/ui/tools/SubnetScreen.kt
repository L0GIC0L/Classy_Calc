package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.math.tools.Subnet
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.RollingText
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle
import com.l0gic0l.casiocalc.ui.theme.corner
import java.util.Locale
import kotlin.math.roundToInt

private fun grouped(n: Long) = "%,d".format(Locale.US, n).replace(',', '\u202F')

/** What an IPv4 address and its prefix mean, how the block splits, and which block holds a number of hosts. */
@Composable
fun SubnetScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val form = rememberToolForm(vm, "subnet", "address" to "192.168.1.10/24", "hosts" to "50")
    ToolScreen("Subnets", onBack, form) {
        val net = Subnet.parse(form["address"])
        ToolEntries(
            form,
            Entry(
                "address", "Address", "e.g. 192.168.1.10/24", keyboard = KeyboardType.Uri, note = "With a prefix such as /24, or a mask after a space",
                error = "Four numbers from 0 to 255, then a prefix or a mask".takeIf { form["address"].isNotBlank() && net == null },
            ),
        )
        if (net != null) {
            BitsCard(net) { form["address"] = "${Subnet.text(net.address)}/$it" }
            AnswerCard("Network", "${Subnet.text(net.network)}/${net.prefix}", net.use)
            AnswerTiles(listOf("First host" to Subnet.text(net.firstHost), "Last host" to Subnet.text(net.lastHost)))
            AnswerLines(
                listOfNotNull(
                    if (net.prefix < 31) Line("Broadcast", Subnet.text(net.broadcast)) else null,
                    Line("Mask", Subnet.text(net.mask)), Line("Wildcard mask", Subnet.text(net.wildcard)),
                    Line("Addresses", grouped(net.size)), Line("Of those for hosts", grouped(net.hosts)),
                ),
                code = true,
            )
            if (net.prefix < 32) Split(form, net)
        }
        SectionTitle("Room for a number of hosts")
        val hosts = form["hosts"].trim().toLongOrNull()?.takeIf { it > 0 }
        val fit = hosts?.let { h -> (30 downTo 0).firstOrNull { Subnet(0, it).hosts >= h } }
        ToolEntries(form, Entry("hosts", "Hosts needed", "e.g. 50", keyboard = KeyboardType.Number, error = "No IPv4 block holds that many".takeIf { hosts != null && fit == null }))
        if (fit != null) Subnet(0, fit).let { AnswerLines(listOf(Line("Smallest block", "/$fit", "${Subnet.text(it.mask)}, up to ${grouped(it.hosts)} hosts", strong = true))) }
    }
}

@Composable
private fun Split(form: ToolForm, net: Subnet) {
    SectionTitle("Split it up")
    val steps = (1..minOf(4, 32 - net.prefix)).toList()
    val step = steps[form.index("split", steps.size)]
    ChoiceCard(null, steps.map { "${1 shl it} × /${net.prefix + it}" }, step - 1) { form["split"] = "$it" }
    AnswerLines(net.split(net.prefix + step).map { Line("${Subnet.text(it.network)}/${it.prefix}", "to ${Subnet.text(it.broadcast)}", "${grouped(it.hosts)} hosts") }.toList(), code = true)
}

/** The 32 bits of the address with the network's share in colour, and a slider that moves the border between the two. */
@Composable
private fun BitsCard(net: Subnet, onPrefix: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = corner(28.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RollingText("/${net.prefix}", Modifier.weight(1f), MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold), scheme.primary)
                Column(horizontalAlignment = Alignment.End) {
                    Text("${net.prefix} network bits", style = MaterialTheme.typography.labelLarge, color = scheme.primary)
                    Text("${32 - net.prefix} host bits", style = MaterialTheme.typography.labelLarge, color = scheme.tertiary)
                }
            }
            Column(Modifier.clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (half in 0..1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (octet in 0..1) Column(Modifier.weight(1f)) {
                            val first = 16 * half + 8 * octet
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                for (i in first until first + 8) Bit((net.address shr (31 - i)) and 1 == 1L, i < net.prefix, Modifier.weight(1f))
                            }
                            Text(((net.address shr (24 - first)) and 255).toString(), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 2.dp, top = 2.dp))
                        }
                    }
                }
            }
            Slider(
                value = net.prefix.toFloat(), onValueChange = { v -> v.roundToInt().let { if (it != net.prefix) onPrefix(it) } }, valueRange = 0f..32f, steps = 31,
                modifier = Modifier.semantics { contentDescription = "Prefix length" },
            )
        }
    }
}

@Composable
private fun Bit(one: Boolean, network: Boolean, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val colour by animateColorAsState(
        when {
            network -> if (one) scheme.primary else scheme.primaryContainer
            else -> if (one) scheme.tertiary else scheme.tertiaryContainer
        },
        MaterialTheme.motionScheme.defaultEffectsSpec(), label = "bit",
    )
    val round by animateDpAsState(if (one) 9.dp else 3.dp, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "round")
    Box(modifier.height(30.dp).background(colour, RoundedCornerShape(round.coerceAtLeast(0.dp))), contentAlignment = Alignment.Center) {
        Text(
            if (one) "1" else "0", fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold,
            color = if (network) (if (one) scheme.onPrimary else scheme.onPrimaryContainer) else if (one) scheme.onTertiary else scheme.onTertiaryContainer,
        )
    }
}
