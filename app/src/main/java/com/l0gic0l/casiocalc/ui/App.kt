package com.l0gic0l.casiocalc.ui

import android.content.pm.ActivityInfo
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.EaseInCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigationevent.NavigationEvent
import com.l0gic0l.casiocalc.ui.adaptive.LocalFold
import com.l0gic0l.casiocalc.ui.adaptive.LocalScreenSettled
import com.l0gic0l.casiocalc.ui.adaptive.rememberFold
import com.l0gic0l.casiocalc.data.ScreenLock
import com.l0gic0l.casiocalc.math.tools.FormulaCatalog
import com.l0gic0l.casiocalc.ui.basen.BaseNScreen
import com.l0gic0l.casiocalc.ui.tools.FormulaGroupScreen
import com.l0gic0l.casiocalc.ui.tools.FormulaScreen
import com.l0gic0l.casiocalc.ui.tools.DeviceNumbersScreen
import com.l0gic0l.casiocalc.ui.tools.Ieee754Screen
import com.l0gic0l.casiocalc.ui.tools.ResistorScreen
import com.l0gic0l.casiocalc.ui.tools.SunMoonScreen
import com.l0gic0l.casiocalc.ui.tools.toolScreens
import com.l0gic0l.casiocalc.ui.keypad.KeypadLook
import com.l0gic0l.casiocalc.ui.keypad.LocalKeypadLook
import com.l0gic0l.casiocalc.ui.calculus.DerivativeScreen
import com.l0gic0l.casiocalc.ui.calculus.IntegralScreen
import com.l0gic0l.casiocalc.ui.conic.ConicScreen
import com.l0gic0l.casiocalc.ui.convert.ConvertScreen
import com.l0gic0l.casiocalc.ui.financial.FinancialScreen
import com.l0gic0l.casiocalc.ui.inequality.InequalityScreen
import com.l0gic0l.casiocalc.ui.stat.DistributionScreen
import com.l0gic0l.casiocalc.ui.stat.StatTestScreen
import com.l0gic0l.casiocalc.ui.triangle.TriangleScreen
import com.l0gic0l.casiocalc.ui.vector.VectorScreen
import com.l0gic0l.casiocalc.ui.equation.EquationScreen
import com.l0gic0l.casiocalc.ui.graph.GraphListScreen
import com.l0gic0l.casiocalc.ui.graph.GraphViewScreen
import com.l0gic0l.casiocalc.ui.graph.TableScreen
import com.l0gic0l.casiocalc.ui.matrix.MatrixScreen
import com.l0gic0l.casiocalc.ui.menu.MainMenuScreen
import com.l0gic0l.casiocalc.ui.menu.subApps
import com.l0gic0l.casiocalc.ui.motion.AnimationSpeed
import com.l0gic0l.casiocalc.ui.motion.BackGestureState
import com.l0gic0l.casiocalc.ui.motion.ScreenMotion
import com.l0gic0l.casiocalc.ui.motion.notesTouch
import com.l0gic0l.casiocalc.ui.motion.predictiveBack
import com.l0gic0l.casiocalc.ui.motion.rememberBackGesture
import com.l0gic0l.casiocalc.ui.motion.rememberScreenMotion
import com.l0gic0l.casiocalc.ui.motion.roundedWhileMoving
import com.l0gic0l.casiocalc.ui.recursion.RecursionScreen
import com.l0gic0l.casiocalc.ui.run.RunScreen
import com.l0gic0l.casiocalc.ui.settings.SettingsPageScreen
import com.l0gic0l.casiocalc.ui.settings.SettingsScreen
import com.l0gic0l.casiocalc.ui.stat.StatGraphScreen
import com.l0gic0l.casiocalc.ui.stat.StatScreen
import com.l0gic0l.casiocalc.ui.theme.CasioCalcTheme

/*
 * The back gesture scrubs these with the finger, like Android's Settings. A swipe usually lets go
 * at a third of the way or less, so the shrink is front-loaded (it shows from the start of the
 * drag) while the slide and fade are back-loaded: barely visible while dragging, then the screen
 * leaves toward the side the finger was moving to as soon as you let go. predictiveBack adds the
 * rounded corners, the finger tracking and the dimmed screen underneath.
 */
private const val GESTURE = 400

private val predictivePopExit: AnimatedContentTransitionScope<NavBackStackEntry>.(Int) -> ExitTransition = { edge ->
    val side = if (edge == NavigationEvent.EDGE_RIGHT) -1 else 1
    scaleOut(tween(GESTURE, easing = LinearOutSlowInEasing), targetScale = 0.9f, transformOrigin = TransformOrigin.Center) +
        slideOutHorizontally(tween(GESTURE, easing = EaseInCubic)) { side * it / 3 } +
        // Opaque through the first half, so the screen underneath never ghosts through it mid-drag.
        fadeOut(
            keyframes {
                durationMillis = GESTURE
                1f at GESTURE / 2 using LinearEasing
            },
        )
}

// No scale here: the revealed screen fills the window, so the dimming covers all of it.
private val predictivePopEnter: AnimatedContentTransitionScope<NavBackStackEntry>.(Int) -> EnterTransition = {
    fadeIn(tween(GESTURE, easing = LinearEasing), initialAlpha = 0.5f)
}

@Composable
fun CasioCalcApp(vm: CalcViewModel = viewModel()) {
    val prefs = vm.prefs
    SideEffect { AnimationSpeed.user = prefs.motionSpeed.factor }
    CasioCalcTheme(prefs) {
        val view = LocalView.current
        SideEffect { view.keepScreenOn = prefs.keepScreenOn }
        val activity = LocalActivity.current
        LaunchedEffect(prefs.screenLock) {
            activity?.requestedOrientation = when (prefs.screenLock) {
                ScreenLock.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                ScreenLock.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT
                ScreenLock.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE
            }
        }
        val nav = rememberNavController()
        val gesture = rememberBackGesture()
        val motion = rememberScreenMotion(prefs.transition)
        // The menu stays the first screen, so back from the start screen still reaches it.
        var started by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            if (!started) {
                started = true
                subApps.firstOrNull { it.id == prefs.startId }?.let { nav.navigate(it.route) }
            }
        }
        CompositionLocalProvider(LocalFold provides rememberFold(), LocalKeypadLook provides KeypadLook.of(prefs)) {
            NavHost(
                navController = nav,
                startDestination = "menu",
                // A solid background so screens never show through each other mid-transition.
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).notesTouch(motion),
                enterTransition = { motion.enter(targetState.id) },
                exitTransition = { motion.exit(targetState.id) },
                popEnterTransition = { motion.popEnter(initialState.id) },
                popExitTransition = { motion.popExit(initialState.id) },
                predictivePopEnterTransition = predictivePopEnter,
                predictivePopExitTransition = { edge ->
                    motion.gestureStarted()
                    predictivePopExit(edge)
                },
            ) {
                // Taps on a screen that is already leaving (a double tap on back, say) are ignored.
                screen("menu", gesture, motion) {
                    val s = vm.settings
                    val entry = LocalLifecycleOwner.current
                    MainMenuScreen(
                        prefs = vm.prefs,
                        status = "${s.angle.label} · ${if (s.exactOutput) "Math" else "Decimal"} · ${s.display.label}",
                        onPrefs = vm::updatePrefs,
                        onOpen = { route ->
                            if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                                nav.navigate(route) { launchSingleTop = true }
                            }
                        },
                    )
                }
                screen("run", gesture, motion) {
                    RunScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }, onSettings = dropUnlessResumed { nav.navigate("settings") })
                }
                screen("stat", gesture, motion) {
                    StatScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }, onGraph = dropUnlessResumed { nav.navigate("statgraph") })
                }
                screen("statgraph", gesture, motion) { StatGraphScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }) }
                screen("graph", gesture, motion) {
                    GraphListScreen(
                        vm,
                        onBack = dropUnlessResumed { nav.popBackStack() },
                        onDraw = dropUnlessResumed { nav.navigate("graphview") },
                        onTable = dropUnlessResumed { nav.navigate("table") },
                        onSettings = dropUnlessResumed { nav.navigate("settings/graph") },
                    )
                }
                screen("graphview", gesture, motion) { GraphViewScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }) }
                screen("table", gesture, motion) { TableScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }) }
                screen("equation", gesture, motion) { EquationScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }) }
                screen("matrix", gesture, motion) { MatrixScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }) }
                screen("recursion", gesture, motion) { RecursionScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }) }
                screen("basen", gesture, motion) { BaseNScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }) }
                screen("integral", gesture, motion) { IntegralScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }) }
                screen("derivative", gesture, motion) { DerivativeScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }) }
                // A group opens its list of sets, a set its formula screen.
                screen("tools/{id}", gesture, motion) { entry ->
                    FormulaCatalog.groups[entry.arguments?.getString("id")]?.let { group ->
                        FormulaGroupScreen(
                            group,
                            onBack = dropUnlessResumed { nav.popBackStack() },
                            onOpen = { id -> if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) nav.navigate("tool/$id") },
                        )
                    }
                }
                screen("tool/{id}", gesture, motion) { entry ->
                    FormulaCatalog.sets[entry.arguments?.getString("id")]?.let { set ->
                        FormulaScreen(vm, set, onBack = dropUnlessResumed { nav.popBackStack() })
                    }
                }
                for ((route, content) in toolScreens) screen(route, gesture, motion) { content(vm, dropUnlessResumed { nav.popBackStack() }) }
                screen("resistor", gesture, motion) { ResistorScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }) }
                screen("ieee754", gesture, motion) { Ieee754Screen(vm, onBack = dropUnlessResumed { nav.popBackStack() }) }
                screen("devicenumbers", gesture, motion) { DeviceNumbersScreen(onBack = dropUnlessResumed { nav.popBackStack() }) }
                screen("distribution", gesture, motion) { DistributionScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }) }
                screen("stattest", gesture, motion) { StatTestScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }) }
                screen("financial", gesture, motion) { FinancialScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }) }
                screen("inequality", gesture, motion) { InequalityScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }) }
                screen("conic", gesture, motion) { ConicScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }) }
                screen("vector", gesture, motion) { VectorScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }) }
                screen("triangle", gesture, motion) { TriangleScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }) }
                screen("convert", gesture, motion) {
                    ConvertScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }, onUseInRun = dropUnlessResumed { nav.navigate("run") })
                }
                screen("settings", gesture, motion) { entry ->
                    SettingsScreen(
                        vm,
                        onBack = dropUnlessResumed { nav.popBackStack() },
                        onOpen = { id -> if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) nav.navigate("settings/$id") },
                    )
                }
                screen("settings/{id}", gesture, motion) { entry ->
                    SettingsPageScreen(vm, entry.arguments?.getString("id").orEmpty(), onBack = dropUnlessResumed { nav.popBackStack() })
                }
                screen("sunmoon", gesture, motion) { SunMoonScreen(vm, onBack = dropUnlessResumed { nav.popBackStack() }) }
            }
        }
    }
}

/** A destination with the Settings-style back gesture and the settled flag for fold layouts. */
private fun NavGraphBuilder.screen(
    route: String,
    gesture: BackGestureState,
    motion: ScreenMotion,
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) {
    composable(route) { entry ->
        val settled = transition.currentState == transition.targetState
        Box(Modifier.fillMaxSize().roundedWhileMoving(this, motion, entry.id).predictiveBack(this, gesture)) {
            CompositionLocalProvider(LocalScreenSettled provides settled) { content(entry) }
        }
    }
}
