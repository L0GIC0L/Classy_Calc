package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.runtime.Composable
import com.l0gic0l.casiocalc.ui.CalcViewModel

/** The tools with a screen of their own that need nothing but the view model and a way back, by route. */
val toolScreens: Map<String, @Composable (CalcViewModel, () -> Unit) -> Unit> = mapOf(
    "capcodes" to { vm, back -> ComponentCodeScreen(vm, back) },
    "network" to { vm, back -> NetworkScreen(vm, back) },
    "tempsensor" to { vm, back -> SensorScreen(vm, back) },
    "signal" to { vm, back -> SignalScreen(vm, back) },
    "pid" to { vm, back -> PidScreen(vm, back) },
    "checksum" to { vm, back -> ChecksumScreen(vm, back) },
    "subnet" to { vm, back -> SubnetScreen(vm, back) },
    "registers" to { vm, back -> RegisterScreen(vm, back) },
    "logic" to { vm, back -> LogicScreen(vm, back) },
    "textcodes" to { vm, back -> TextCodeScreen(vm, back) },
    "colours" to { vm, back -> ColourScreen(vm, back) },
    "periodic" to { vm, back -> PeriodicScreen(vm, back) },
    "molarmass" to { vm, back -> MolarMassScreen(vm, back) },
    "planets" to { vm, back -> PlanetScreen(vm, back) },
    "tip" to { vm, back -> TipScreen(vm, back) },
    "dice" to { vm, back -> ChanceScreen(vm, back) },
    "numbers" to { vm, back -> NumberScreen(vm, back) },
    "music" to { vm, back -> MusicScreen(vm, back) },
    "dates" to { vm, back -> DateScreen(vm, back) },
)
