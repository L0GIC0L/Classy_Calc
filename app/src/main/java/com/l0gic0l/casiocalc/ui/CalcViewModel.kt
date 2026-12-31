package com.l0gic0l.casiocalc.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.l0gic0l.casiocalc.math.graph.LetterRange
import com.l0gic0l.casiocalc.data.AppMemory
import com.l0gic0l.casiocalc.data.Codec
import com.l0gic0l.casiocalc.data.GraphDto
import com.l0gic0l.casiocalc.data.GraphFunction
import com.l0gic0l.casiocalc.data.GraphType
import com.l0gic0l.casiocalc.data.HistoryDto
import com.l0gic0l.casiocalc.data.HistoryEntry
import com.l0gic0l.casiocalc.data.Backup
import com.l0gic0l.casiocalc.data.SavedState
import com.l0gic0l.casiocalc.data.StateJson
import com.l0gic0l.casiocalc.data.StatSettings
import com.l0gic0l.casiocalc.data.SunLocation
import com.l0gic0l.casiocalc.data.TableRange
import com.l0gic0l.casiocalc.data.FloatState
import com.l0gic0l.casiocalc.data.ResistorState
import com.l0gic0l.casiocalc.data.ToolField
import com.l0gic0l.casiocalc.data.UiPrefs
import com.l0gic0l.casiocalc.data.ViewWindow
import com.l0gic0l.casiocalc.math.CalcException
import com.l0gic0l.casiocalc.math.Calculator
import com.l0gic0l.casiocalc.math.ErrorKind
import com.l0gic0l.casiocalc.math.Preview
import com.l0gic0l.casiocalc.math.parse.Parser
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.editor.Template
import com.l0gic0l.casiocalc.math.editor.TemplateKind
import com.l0gic0l.casiocalc.math.editor.TokenNode
import com.l0gic0l.casiocalc.math.editor.Tokens
import com.l0gic0l.casiocalc.math.eval.Settings
import com.l0gic0l.casiocalc.math.format.Formatter
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.ui.keypad.Cmd
import com.l0gic0l.casiocalc.ui.keypad.InputState
import com.l0gic0l.casiocalc.ui.keypad.KeyAction
import com.l0gic0l.casiocalc.ui.keypad.Keys
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import com.l0gic0l.casiocalc.math.cas.Calculus
import com.l0gic0l.casiocalc.math.cas.DerivativeSolution
import com.l0gic0l.casiocalc.math.cas.IntegralSolution
import com.l0gic0l.casiocalc.math.cas.UnsupportedInput
import kotlinx.coroutines.withContext
import java.io.File

/** App-wide state shared by every mode, like the calculator's memory, plus saving it to disk. */
class CalcViewModel(app: Application) : AndroidViewModel(app) {
    private val json = StateJson
    private val file = File(app.filesDir, "state.json")
    private var saveJob: Job? = null
    private var loaded = false

    var settings by mutableStateOf(Settings())
        private set
    var prefs by mutableStateOf(UiPrefs())
        private set
    val memory = AppMemory { scheduleSave() }

    // ---- Run-Matrix -------------------------------------------------------------------------
    val runInput = InputState()
    val history = mutableStateListOf<HistoryEntry>()
    var runError by mutableStateOf<String?>(null)
        private set
    var computing by mutableStateOf(false)
        private set
    private var justEvaluated = false
    private var recallIndex = -1
    @Volatile private var cancelRequested = false

    /** The value of the line being typed, for simple calculations (see [Preview]); null when there is none to show. */
    var runPreview by mutableStateOf<Value?>(null)
        private set

    // ---- Graph / Table ----------------------------------------------------------------------
    val graphFunctions = mutableStateListOf<GraphFunction>().apply {
        repeat(GRAPH_SLOTS) { add(GraphFunction(colorIndex = it % GRAPH_COLORS)) }
    }
    /** How far the sliders of the graph screen go, for the letters that were given a range. */
    private val letterRanges = mutableStateMapOf<String, LetterRange>()
    fun letterRange(letter: String) = letterRanges[letter] ?: LetterRange()
    fun setLetterRange(letter: String, range: LetterRange) {
        letterRanges[letter] = range
        scheduleSave()
    }

    var viewWindow by mutableStateOf(ViewWindow())
    var tableRange by mutableStateOf(TableRange())

    // ---- Statistics / Equation --------------------------------------------------------------
    var statSettings by mutableStateOf(StatSettings())
    var lastRegression by mutableStateOf<com.l0gic0l.casiocalc.math.numeric.Stats.Regression?>(null)
    var simUnknowns by mutableIntStateOf(2)
    val simCoefficients = mutableStateListOf<Value>().apply { repeat(6 * 7) { add(Value.of(0)) } }
    var polyDegree by mutableIntStateOf(2)
    val polyCoefficients = mutableStateListOf<Value>().apply { repeat(7) { add(Value.of(0)) } }
    var solverEquation by mutableStateOf(MathRow())

    // ---- Toolbox formula screens -------------------------------------------------------------
    /** Per formula set id, the text and unit typed into each variable's field. */
    val toolInputs = mutableStateMapOf<String, Map<String, ToolField>>()

    fun setToolField(setId: String, key: String, field: ToolField) {
        val current = toolInputs[setId].orEmpty()
        toolInputs[setId] = if (field == ToolField()) current - key else current + (key to field)
        scheduleSave()
    }

    fun clearTool(setId: String) {
        toolInputs.remove(setId)
        scheduleSave()
    }

    // ---- Resistor codes ------------------------------------------------------------------------
    var resistor by mutableStateOf(ResistorState())
        private set

    fun updateResistor(state: ResistorState) {
        resistor = state
        scheduleSave()
    }

    // ---- IEEE 754 --------------------------------------------------------------------------------
    var ieee754 by mutableStateOf(FloatState())
        private set

    fun updateIeee754(state: FloatState) {
        ieee754 = state
        scheduleSave()
    }

    // ---- Sun & moon -------------------------------------------------------------------------------
    var sunLocation by mutableStateOf(SunLocation())
        private set

    fun updateSunLocation(location: SunLocation) {
        sunLocation = location
        scheduleSave()
    }

    // ---- Integral / Derivative ----------------------------------------------------------------
    var integrand by mutableStateOf(MathRow())
    var integralLower by mutableStateOf(MathRow())
    var integralUpper by mutableStateOf(MathRow())
    var integralDefinite by mutableStateOf(false)
    var integralSolution by mutableStateOf<IntegralSolution?>(null)
        private set
    var integralError by mutableStateOf<String?>(null)
        private set
    var derivFunction by mutableStateOf(MathRow())
    var derivOrder by mutableIntStateOf(1)
    var derivAt by mutableStateOf(MathRow())
    var derivAtEnabled by mutableStateOf(false)
    var derivativeSolution by mutableStateOf<DerivativeSolution?>(null)
        private set
    var derivativeError by mutableStateOf<String?>(null)
        private set
    /** True while that mode's solve runs; each mode has its own, so one never blocks or cancels the other. */
    var integralSolving by mutableStateOf(false)
        private set
    var derivativeSolving by mutableStateOf(false)
        private set
    private var integralJob: Job? = null
    private var derivativeJob: Job? = null

    // ---- Form modes (Financial, Distribution, Stat Tests, Inequality, Vector, Triangle, Convert) ----
    /** Numbers typed into form fields, by field key. */
    val formValues = mutableStateMapOf<String, Value>()
    /** List and matrix fields keep the row typed (List 1, Mat A), so they follow later edits. */
    val formRows = mutableStateMapOf<String, MathRow>()
    /** The option picked in each form choice. */
    val formChoices = mutableStateMapOf<String, Int>()

    init {
        load()
        // Every edit, and any change to the settings or memory it reads, works the preview out again;
        // collectLatest drops the one still pending.
        viewModelScope.launch {
            snapshotFlow { listOf(runInput.revision, prefs.livePreview, settings, memory.version) }.collectLatest { refreshPreview() }
        }
    }

    private suspend fun refreshPreview() {
        if (!prefs.livePreview || runInput.row.isEmpty) {
            runPreview = null
            return
        }
        val row = runInput.row.copy()
        val currentSettings = settings
        val ansIsNumber = memory.ans is Value.Num
        // The old preview stays up until the new one is ready, so it does not flicker while typing.
        // Parsing runs off the main thread too, and the evaluator stops at the time limit or as soon
        // as the next keystroke cancels this job.
        runPreview = withContext(Dispatchers.Default) {
            val job = coroutineContext.job
            val deadline = System.nanoTime() + PREVIEW_LIMIT_MS * 1_000_000
            runCatching {
                val expr = Parser.parse(row)
                // The evaluator on its own, not Calculator.evaluate: a preview must not change Ans.
                if (!Preview.worthShowing(expr, ansIsNumber)) null
                else Calculator.evaluator(expr, memory, currentSettings) { System.nanoTime() > deadline || !job.isActive }.eval(expr)
            }.getOrNull()
        } as? Value.Num
    }

    /** Works out the integral in the background; gives up after [SOLVE_SECONDS]. */
    fun solveIntegral() {
        val f = integrand.copy()
        if (f.isEmpty) return
        val lower = if (integralDefinite) integralLower.copy() else null
        val upper = if (integralDefinite) integralUpper.copy() else null
        integralJob?.cancel()
        integralSolving = true
        integralJob = solve(
            work = { cancelled -> Calculus.integral(f, lower, upper, memory, settings, cancelled) },
            done = { integralSolving = false; integralSolution = it; integralError = null },
            failed = { integralSolving = false; integralSolution = null; integralError = it },
        )
    }

    fun solveDerivative() {
        val f = derivFunction.copy()
        if (f.isEmpty) return
        val at = if (derivAtEnabled) derivAt.copy() else null
        val order = derivOrder
        derivativeJob?.cancel()
        derivativeSolving = true
        derivativeJob = solve(
            work = { cancelled -> Calculus.derivative(f, order, at, memory, settings, cancelled) },
            done = { derivativeSolving = false; derivativeSolution = it; derivativeError = null },
            failed = { derivativeSolving = false; derivativeSolution = null; derivativeError = it },
        )
    }

    private fun <T> solve(work: (() -> Boolean) -> T, done: (T) -> Unit, failed: (String) -> Unit): Job {
        scheduleSave()
        return viewModelScope.launch {
            val deadline = System.nanoTime() + SOLVE_SECONDS * 1_000_000_000L
            val result = withContext(Dispatchers.Default) {
                runCatching { work { System.nanoTime() > deadline || !isActive } }
            }
            result.onSuccess(done).onFailure { e ->
                failed(
                    when (e) {
                        is UnsupportedInput -> e.message ?: "Can't solve this"
                        is CalcException -> e.kind.message
                        else -> "Can't solve this"
                    },
                )
            }
        }
    }

    /** Drops the result, and stops a solve still running so its answer does not appear afterwards. */
    fun clearIntegral() {
        integralJob?.cancel()
        integralSolving = false
        integralSolution = null
        integralError = null
    }

    fun clearDerivative() {
        derivativeJob?.cancel()
        derivativeSolving = false
        derivativeSolution = null
        derivativeError = null
    }

    fun updateSettings(transform: (Settings) -> Settings) {
        settings = transform(settings)
        scheduleSave()
    }

    fun updatePrefs(transform: (UiPrefs) -> UiPrefs) {
        prefs = transform(prefs)
        scheduleSave()
    }

    fun formatter() = Formatter(settings)

    // ---- Run-Matrix key handling -----------------------------------------------------------

    /** Handles a key in Run-Matrix. Returns a command the screen must act on (OPTN, VARS …) or null. */
    fun runKey(action: KeyAction): Cmd? {
        val input = runInput
        if (computing) {
            if ((action as? KeyAction.Command)?.cmd == Cmd.AC) cancelRequested = true
            return null
        }
        if (action is KeyAction.Command) {
            when (action.cmd) {
                Cmd.EXE, Cmd.EXE_DECIMAL -> {
                    execute(action.cmd == Cmd.EXE_DECIMAL)
                    return null
                }
                Cmd.SD -> {
                    history.lastOrNull()?.let { it.decimal = !it.decimal }
                    return null
                }
                Cmd.AC -> {
                    input.clear()
                    runError = null
                    justEvaluated = false
                    recallIndex = -1
                    return null
                }
                Cmd.LEFT, Cmd.RIGHT -> if (input.isEmpty && history.isNotEmpty() && (justEvaluated || runError == null)) {
                    // Like the calculator: arrows after a result reopen that calculation for editing.
                    input.load(history.last().input)
                    if (action.cmd == Cmd.RIGHT) input.edit { moveToStart() }
                    justEvaluated = false
                    return null
                }
                Cmd.UP -> if (!input.apply(action, Tokens.X)) {
                    recall(older = true)
                    return null
                } else return null
                Cmd.DOWN -> if (!input.apply(action, Tokens.X)) {
                    recall(older = false)
                    return null
                } else return null
                else -> {}
            }
        }
        if (input.isEmpty && history.isNotEmpty() && Keys.continuesFromAns(action)) {
            input.edit { insert(Tokens.ANS) }
        }
        runError = null
        justEvaluated = false
        if (!input.apply(action, Tokens.X)) return (action as? KeyAction.Command)?.cmd
        return null
    }

    private fun recall(older: Boolean) {
        if (history.isEmpty()) return
        recallIndex = when {
            older && recallIndex < 0 -> history.size - 1
            older -> (recallIndex - 1).coerceAtLeast(0)
            recallIndex < 0 -> return
            else -> recallIndex + 1
        }
        if (recallIndex >= history.size) {
            recallIndex = -1
            runInput.clear()
            return
        }
        runInput.load(history[recallIndex].input)
    }

    fun loadIntoInput(row: MathRow) {
        runInput.load(row)
        runError = null
        justEvaluated = false
    }

    fun insertIntoInput(row: MathRow) {
        runInput.edit { insertRow(row) }
        runError = null
    }

    private fun execute(decimal: Boolean) {
        val row = runInput.row.copy()
        if (row.isEmpty) {
            // EXE on an empty line repeats the previous calculation.
            val last = history.lastOrNull() ?: return
            runInput.load(last.input)
            execute(decimal)
            return
        }
        computing = true
        cancelRequested = false
        val currentSettings = settings
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                runCatching { Calculator.evaluate(row, memory, currentSettings) { cancelRequested } }
            }
            computing = false
            result.onSuccess {
                history += HistoryEntry(row, it.value, it.style, decimal = decimal).apply { fresh = true }
                while (history.size > prefs.historyLimit) history.removeAt(0)
                runInput.clear()
                runError = null
                justEvaluated = true
                recallIndex = -1
            }.onFailure { e ->
                runError = errorMessage(e)
            }
            scheduleSave()
        }
    }

    fun resetMemory() {
        memory.variables.clear()
        memory.matrices.clear()
        memory.lists.clear()
        memory.ans = Value.of(0)
        memory.changed()
    }

    fun clearHistory() {
        history.clear()
        scheduleSave()
    }

    fun removeHistory(entry: HistoryEntry) {
        history.remove(entry)
        scheduleSave()
    }

    // ---- shared evaluation helpers ----------------------------------------------------------

    /** Evaluates a row for an editor cell (lists, matrices, coefficients) without touching Ans. */
    fun evaluateCell(row: MathRow): Result<Value> = runCatching {
        val ans = memory.ans
        try {
            Calculator.evaluate(row, memory, settings).value
        } finally {
            memory.ans = ans
        }
    }

    fun setGraphFunction(index: Int, f: GraphFunction) {
        graphFunctions[index] = f
        scheduleSave()
    }

    fun updateViewWindow(w: ViewWindow) {
        viewWindow = w
        scheduleSave()
    }

    fun updateTableRange(r: TableRange) {
        tableRange = r
        scheduleSave()
    }

    fun updateStatSettings(s: StatSettings) {
        statSettings = s
        scheduleSave()
    }

    // ---- persistence -------------------------------------------------------------------------

    fun scheduleSave() {
        if (!loaded) return
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(400)
            val state = snapshot()
            withContext(Dispatchers.IO) {
                runCatching {
                    val tmp = File(file.parentFile, "state.json.tmp")
                    tmp.writeText(json.encodeToString(SavedState.serializer(), state))
                    tmp.renameTo(file)
                }
            }
        }
    }

    private fun snapshot() = SavedState(
        settings = settings,
        prefs = prefs,
        variables = memory.variables.mapValues { Codec.encode(it.value) },
        matrices = memory.matrices.entries.associate { "${it.key}" to Codec.encode(it.value) },
        lists = memory.lists.entries.associate { "${it.key}" to Codec.encode(it.value) },
        ans = Codec.encode(memory.ans),
        history = history.takeLast(prefs.historyLimit).map {
            HistoryDto(Codec.encode(it.input), Codec.encode(it.value), it.style.name, it.decimal)
        },
        graphs = graphFunctions.map {
            GraphDto(it.type.name, Codec.encode(it.expr), Codec.encode(it.expr2), it.colorIndex, it.enabled, it.relation)
        },
        viewWindow = viewWindow,
        letterRanges = letterRanges.toMap(),
        table = tableRange,
        stat = statSettings,
        simUnknowns = simUnknowns,
        simCoefficients = simCoefficients.map { Codec.encode(it) },
        polyDegree = polyDegree,
        polyCoefficients = polyCoefficients.map { Codec.encode(it) },
        solverEquation = Codec.encode(solverEquation),
        integrand = Codec.encode(integrand),
        integralLower = Codec.encode(integralLower),
        integralUpper = Codec.encode(integralUpper),
        integralDefinite = integralDefinite,
        derivFunction = Codec.encode(derivFunction),
        derivOrder = derivOrder,
        derivAt = Codec.encode(derivAt),
        derivAtEnabled = derivAtEnabled,
        tools = toolInputs.toMap(),
        resistor = resistor,
        ieee754 = ieee754,
        sunLocation = sunLocation,
        formValues = formValues.mapValues { Codec.encode(it.value) },
        formRows = formRows.mapValues { Codec.encode(it.value) },
        formChoices = formChoices.toMap(),
    )

    private fun load() {
        runCatching {
            if (file.exists()) json.decodeFromString(SavedState.serializer(), file.readText()) else null
        }.getOrNull()?.let { replaceWith(it) }
        if (solverEquation.isEmpty) solverEquation = startingEquation()
        loaded = true
    }

    /** Replaces everything the app keeps with what is in [state]. */
    private fun replaceWith(state: SavedState) {
        settings = state.settings
        prefs = state.prefs
        memory.variables.clear()
        state.variables.forEach { (k, v) -> Codec.decode(v)?.let { memory.variables[k] = it } }
        memory.matrices.clear()
        state.matrices.forEach { (k, v) -> (Codec.decode(v) as? Value.Mat)?.let { memory.matrices[k.first()] = it } }
        memory.lists.clear()
        state.lists.forEach { (k, v) -> (Codec.decode(v) as? Value.Lst)?.let { memory.lists[k.toInt()] = it } }
        memory.ans = state.ans?.let { Codec.decode(it) } ?: Value.of(0)
        history.clear()
        state.history.forEach { h ->
            val v = Codec.decode(h.value) ?: return@forEach
            val style = runCatching { Formatter.Style.valueOf(h.style) }.getOrDefault(Formatter.Style.AUTO)
            history += HistoryEntry(Codec.decode(h.input), v, style, h.decimal)
        }
        for (i in graphFunctions.indices) {
            graphFunctions[i] = state.graphs.getOrNull(i)?.let { g ->
                val type = runCatching { GraphType.valueOf(g.type) }.getOrDefault(GraphType.Y)
                GraphFunction(type, Codec.decode(g.expr), Codec.decode(g.expr2), g.color, g.enabled, g.relation)
            } ?: GraphFunction(colorIndex = i % GRAPH_COLORS)
        }
        viewWindow = state.viewWindow
        letterRanges.clear()
        letterRanges.putAll(state.letterRanges.filterValues { it.from < it.to })
        tableRange = state.table
        statSettings = state.stat
        simUnknowns = state.simUnknowns.coerceIn(2, 6)
        for (i in simCoefficients.indices) simCoefficients[i] = state.simCoefficients.getOrNull(i)?.let { Codec.decode(it) } ?: Value.of(0)
        polyDegree = state.polyDegree.coerceIn(2, 6)
        for (i in polyCoefficients.indices) polyCoefficients[i] = state.polyCoefficients.getOrNull(i)?.let { Codec.decode(it) } ?: Value.of(0)
        solverEquation = Codec.decode(state.solverEquation)
        integrand = Codec.decode(state.integrand)
        integralLower = Codec.decode(state.integralLower)
        integralUpper = Codec.decode(state.integralUpper)
        integralDefinite = state.integralDefinite
        derivFunction = Codec.decode(state.derivFunction)
        derivOrder = state.derivOrder.coerceIn(1, 3)
        derivAt = Codec.decode(state.derivAt)
        derivAtEnabled = state.derivAtEnabled
        toolInputs.clear()
        toolInputs.putAll(state.tools)
        resistor = state.resistor
        ieee754 = state.ieee754
        sunLocation = state.sunLocation
        formValues.clear()
        state.formValues.forEach { (k, v) -> Codec.decode(v)?.let { formValues[k] = it } }
        formRows.clear()
        state.formRows.forEach { (k, v) -> formRows[k] = Codec.decode(v) }
        formChoices.clear()
        formChoices.putAll(state.formChoices)
    }

    /** Something for the Solver to start with: X² − 2 = 0. */
    private fun startingEquation() = MathRow(
        listOf(
            TokenNode(Tokens.letter('X')),
            Template.create(TemplateKind.POWER, listOf(TokenNode(Tokens.digit(2)))),
            TokenNode(Tokens.SUB), TokenNode(Tokens.digit(2)), TokenNode(Tokens.EQ), TokenNode(Tokens.digit(0)),
        ),
    )

    // ---- backup and reset ---------------------------------------------------------------------

    /** Everything the app keeps, as the text of a backup file. */
    fun backup(): String = Backup.write(snapshot())

    /** Puts back everything from the backup file [text]. False, with nothing changed, when it is not one. */
    fun restore(text: String): Boolean {
        val state = Backup.read(text) ?: return false
        val before = snapshot()
        // A damaged file may fail half way through, so then what was there goes back.
        val done = runCatching { replaceWith(state) }.isSuccess
        if (!done) replaceWith(before)
        lastRegression = null
        clearIntegral()
        clearDerivative()
        runInput.clear()
        runError = null
        recallIndex = -1
        memory.changed()
        return done
    }

    /** Empties the fields of every calculator. */
    fun clearInputs() {
        val fresh = SavedState()
        replaceWith(
            snapshot().copy(
                simCoefficients = fresh.simCoefficients, polyCoefficients = fresh.polyCoefficients, solverEquation = Codec.encode(startingEquation()),
                integrand = fresh.integrand, integralLower = fresh.integralLower, integralUpper = fresh.integralUpper,
                derivFunction = fresh.derivFunction, derivAt = fresh.derivAt,
                tools = fresh.tools, resistor = fresh.resistor, ieee754 = fresh.ieee754,
                formValues = fresh.formValues, formRows = fresh.formRows, formChoices = fresh.formChoices,
            ),
        )
        clearIntegral()
        clearDerivative()
        scheduleSave()
    }

    companion object {
        const val GRAPH_SLOTS = 10
        const val GRAPH_COLORS = 6
        const val SOLVE_SECONDS = 8L
        private const val PREVIEW_LIMIT_MS = 250L

        fun errorMessage(e: Throwable): String = when (e) {
            is CalcException -> e.kind.message
            is ArithmeticException -> ErrorKind.MATH.message
            is StackOverflowError -> ErrorKind.STACK.message
            else -> ErrorKind.MATH.message
        }
    }
}
