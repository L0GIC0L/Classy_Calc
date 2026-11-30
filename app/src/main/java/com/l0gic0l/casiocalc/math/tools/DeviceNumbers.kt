package com.l0gic0l.casiocalc.math.tools

/** One IEEE C37.2 device function number, with a plain-language note. */
data class DeviceNumber(val number: Int, val name: String, val note: String)

/** A suffix that narrows a device number: what it is connected to, or what it senses. */
data class DeviceSuffix(val code: String, val meaning: String)

/** One part of a code such as "50/51N": its device, the suffixes read, and any text that could not be read. */
data class Explanation(val device: DeviceNumber?, val suffixes: List<DeviceSuffix>, val unknown: String?)

/**
 * Device function numbers 1 to 99 as used on single-line diagrams and relay schemes.
 * Names follow the list of ANSI/IEEE C37.2 device numbers on Wikipedia (checked 2026-11-30), except 4, which uses the
 * standard's own "master contactor"; the notes are our own words.
 */
object DeviceNumbers {
    private fun d(n: Int, name: String, note: String) = DeviceNumber(n, name, note)

    val all: List<DeviceNumber> = listOf(
        d(1, "Master element", "The first device that starts or permits operation, such as a control switch or a voltage-regulating element."),
        d(2, "Time-delay starting or closing relay", "Adds a deliberate delay before a sequence starts or a circuit closes."),
        d(3, "Checking or interlocking relay", "Confirms that conditions are right, or that earlier steps are complete, before the next step proceeds."),
        d(4, "Master contactor", "The main contactor that brings control circuits into service so that other devices can operate."),
        d(5, "Stopping device", "Brings equipment to rest and holds it there, including an emergency stop switch."),
        d(6, "Starting circuit breaker", "The breaker that connects a machine to its source while it is being started."),
        d(7, "Rate of change relay", "Operates when current, voltage or power changes faster than a set rate; 7F is often used for rate of change of frequency."),
        d(8, "Control power disconnecting device", "Isolates the supply that feeds the control circuits, usually a switch or fuse block."),
        d(9, "Reversing device", "Reverses the direction of a machine, for example by swapping motor connections."),
        d(10, "Unit sequence switch", "Steps a multi-part unit through its start-up or shutdown order."),
        d(11, "Multifunction device", "One unit performing several functions, each of which can then be listed by its own number."),
        d(12, "Overspeed device", "Operates when a machine runs faster than it should."),
        d(13, "Synchronous-speed device", "Senses when a machine is at or near synchronous speed."),
        d(14, "Underspeed device", "Operates when a machine runs slower than it should."),
        d(15, "Speed or frequency matching device", "Brings the speed or frequency of one machine into line with another before they are joined."),
        d(16, "Data communications device", "Carries data between equipment; its suffix letters say what kind, such as Ethernet or serial."),
        d(17, "Shunting or discharge switch", "Closes a path across equipment, or discharges stored energy such as a field or capacitor."),
        d(18, "Accelerating or decelerating device", "Closes or opens circuits to speed a machine up or slow it down."),
        d(19, "Starting-to-running transition contactor", "Moves a motor from its starting connection to its running connection."),
        d(20, "Electrically operated valve", "A valve moved by a solenoid or motor, such as one in a cooling or lubrication line."),
        d(21, "Distance relay", "Measures the impedance to a fault, and so how far away it is; it trips faster for nearer faults."),
        d(22, "Equalizer circuit breaker", "Connects equalising circuits so that machines share load or excitation evenly."),
        d(23, "Temperature control device", "Keeps a temperature within limits, for example by switching a heater."),
        d(24, "Volts per hertz relay", "Detects over-excitation, when voltage is too high for the frequency, which can overheat transformers and generators."),
        d(25, "Synchronizing or synchronism-check device", "Allows two supplies to be joined only when their voltage, frequency and phase angle are close enough."),
        d(26, "Apparatus thermal device", "Operates when the temperature of equipment or a fluid passes a set limit."),
        d(27, "Undervoltage relay", "Operates when voltage falls below a set level."),
        d(28, "Flame detector", "Senses whether a flame, such as a burner flame, is present."),
        d(29, "Isolating contactor", "Disconnects one circuit from another, for example for maintenance or when a fault is found."),
        d(30, "Annunciator relay", "Drives an indicator or alarm panel that shows which condition has operated."),
        d(31, "Separate excitation device", "Connects a separate supply to the field of a machine, for example while starting."),
        d(32, "Directional power relay", "Operates on power flowing in a chosen direction; 32R is the common reverse-power form."),
        d(33, "Position switch", "Operates when a moving part reaches a given position, such as a limit switch."),
        d(34, "Master sequence device", "A device, often motor-driven, that sets the order of operations in a sequence."),
        d(35, "Brush-operating or slip-ring short-circuiting device", "Lifts brushes or shorts the slip rings of a machine once it is up to speed."),
        d(36, "Polarity or polarizing voltage device", "Operates on, or supplies, a polarity or reference voltage that other relays rely on."),
        d(37, "Undercurrent or underpower relay", "Operates when current or power drops below a set level, for example when a pump runs dry."),
        d(38, "Bearing protective device", "Operates on bearing temperature or wear, usually from a temperature sensor."),
        d(39, "Mechanical condition monitor", "Monitors the mechanical state of a machine, such as vibration or shaft position."),
        d(40, "Field relay", "Detects loss of excitation, where a generator's field current falls too low."),
        d(41, "Field circuit breaker", "Applies or removes the field supply of a machine."),
        d(42, "Running circuit breaker", "Connects a machine to its source for normal running, after starting."),
        d(43, "Manual transfer or selector device", "A switch that a person uses to choose between modes or sources."),
        d(44, "Unit sequence starting relay", "Starts the next unit in a sequence once the previous one is ready."),
        d(45, "Atmospheric condition monitor", "Senses harmful conditions in the air, such as fumes, smoke or fire."),
        d(46, "Reverse-phase or phase-balance current relay", "Operates on negative-sequence current, which shows unbalanced or reversed phases."),
        d(47, "Phase-sequence or phase-balance voltage relay", "Operates when the phase order is wrong or the three voltages are not balanced."),
        d(48, "Incomplete sequence relay", "Operates if a start-up or shutdown sequence stalls, or if a rotor is blocked."),
        d(49, "Machine or transformer thermal relay", "Models or senses winding heat, and operates on thermal overload."),
        d(50, "Instantaneous overcurrent relay", "Operates with no intentional delay when current passes a set level."),
        d(51, "AC inverse time overcurrent relay", "Operates after a delay that shortens as the current grows, so large faults clear faster."),
        d(52, "AC circuit breaker", "Makes and breaks an AC circuit, including under fault conditions; 52a and 52b are its position contacts."),
        d(53, "Exciter or DC generator relay", "Forces the field of an exciter or DC generator to build up during starting."),
        d(54, "Turning gear engaging device", "Engages or releases the slow-turning gear that rotates a large machine at rest."),
        d(55, "Power factor relay", "Operates when power factor rises above or falls below a set value."),
        d(56, "Field application relay", "Applies the field to an AC motor at the right moment in its starting."),
        d(57, "Short-circuiting or grounding device", "Deliberately shorts or earths a circuit, often by a power- or spring-operated switch."),
        d(58, "Rectification failure relay", "Operates when a rectifier fails to conduct, or fails to block, as it should."),
        d(59, "Overvoltage relay", "Operates when voltage rises above a set level."),
        d(60, "Voltage or current balance relay", "Operates when two voltages or two currents differ by too much."),
        d(61, "Density switch or sensor", "Operates on the density of a gas or liquid, such as SF6 in a breaker."),
        d(62, "Time-delay stopping or opening relay", "Adds a delay to stopping, or to opening a circuit, in a sequence."),
        d(63, "Pressure switch", "Operates when the pressure of a gas or liquid reaches a set value."),
        d(64, "Ground protective relay", "Detects an earth fault on an ungrounded or high-impedance system, such as in a stator or rotor."),
        d(65, "Governor", "Controls the speed or power of a prime mover by regulating its fuel, steam or water."),
        d(66, "Notching or jogging device", "Limits how often or how fast a motor may be started or inched."),
        d(67, "AC directional overcurrent relay", "Operates on overcurrent only when the current flows in a chosen direction."),
        d(68, "Blocking or power-swing blocking relay", "Prevents other relays from operating, for example during a stable power swing."),
        d(69, "Permissive control device", "Allows an operation to go ahead only when it is permitted, usually from a two-position switch."),
        d(70, "Rheostat", "A variable resistor used to adjust a circuit, such as a field."),
        d(71, "Liquid or level switch", "Operates when the level of a liquid reaches a set point."),
        d(72, "DC circuit breaker", "Makes and breaks a DC circuit, including under fault conditions."),
        d(73, "Load-resistor contactor", "Connects or removes a load resistor, for example for braking or charging."),
        d(74, "Alarm relay", "Raises an alarm, as opposed to the annunciator that displays it."),
        d(75, "Position changing mechanism", "Moves equipment between positions, such as racking a breaker in or out."),
        d(76, "DC overcurrent relay", "Operates when direct current passes a set level."),
        d(77, "Telemetering device", "Sends measurements to a remote point; also used for speed sensors."),
        d(78, "Phase-angle measuring or out-of-step relay", "Operates when the angle between two sources moves outside safe limits, as in a loss of synchronism."),
        d(79, "AC reclosing relay", "Closes a breaker again automatically after a trip, to ride through temporary faults."),
        d(80, "Liquid or gas flow relay", "Operates on the flow of a liquid or gas reaching or falling below a set value."),
        d(81, "Frequency relay", "Operates when frequency is too high (81O), too low (81U) or changing too fast (81R)."),
        d(82, "DC reclosing relay", "Closes a DC breaker again automatically, or controls how it recloses."),
        d(83, "Automatic selective control or transfer relay", "Chooses between sources or circuits automatically, as in an automatic changeover."),
        d(84, "Operating mechanism", "The complete mechanism that drives equipment, such as the motor, spring and linkage of a breaker."),
        d(85, "Pilot communications relay", "Works with a carrier or pilot-wire link to exchange protection signals with the far end."),
        d(86, "Lockout relay", "Trips and stays tripped until a person resets it; often the master trip relay."),
        d(87, "Differential protective relay", "Compares current into and out of a zone, and trips when they do not match."),
        d(88, "Auxiliary motor or motor generator", "A small motor or motor-generator that drives auxiliary equipment such as a pump or fan."),
        d(89, "Line switch", "A disconnect or load switch in a power line, used to isolate it."),
        d(90, "Regulating device", "Keeps a quantity such as voltage or current steady by acting on the equipment."),
        d(91, "Voltage directional relay", "Operates when voltage across an open breaker or contact reaches a set value or direction."),
        d(92, "Voltage and power directional relay", "Allows or trips a circuit when voltage and power flow are in a chosen relation."),
        d(93, "Field-changing contactor", "Changes how much field a machine has, for example to alter its speed or load."),
        d(94, "Tripping or trip-free relay", "Trips a breaker, or makes a breaker trip even if the close signal is still held."),
        d(95, "Reserved for specific applications", "Used only for specific applications where no other number is suitable."),
        d(96, "Reserved for specific applications", "Used only for specific applications where no other number is suitable."),
        d(97, "Reserved for specific applications", "Used only for specific applications where no other number is suitable."),
        d(98, "Reserved for specific applications", "Used only for specific applications where no other number is suitable."),
        d(99, "Reserved for specific applications", "Used only for specific applications where no other number is suitable."),
    )

    val suffixes: List<DeviceSuffix> = listOf(
        DeviceSuffix("A", "Alarm or auxiliary power"),
        DeviceSuffix("AC", "Alternating current"),
        DeviceSuffix("B", "Bus, battery or blower"),
        DeviceSuffix("BF", "Breaker failure"),
        DeviceSuffix("C", "Capacitor, condenser, compensator, carrier current, case or compressor"),
        DeviceSuffix("D", "Discharge (valve)"),
        DeviceSuffix("DC", "Direct current"),
        DeviceSuffix("E", "Exciter"),
        DeviceSuffix("F", "Feeder, field, filament, filter or fan"),
        DeviceSuffix("G", "Ground, or generator"),
        DeviceSuffix("GC", "Ground check"),
        DeviceSuffix("H", "Heater or housing"),
        DeviceSuffix("L", "Line, or logic"),
        DeviceSuffix("M", "Motor, or metering"),
        DeviceSuffix("N", "Neutral, or network"),
        DeviceSuffix("O", "Over (for example 81O, over-frequency)"),
        DeviceSuffix("P", "Phase, or pump"),
        DeviceSuffix("Q", "Negative sequence (for example 51Q); lube oil on plant"),
        DeviceSuffix("R", "Reactor, rectifier or room; reverse in 32R"),
        DeviceSuffix("S", "Synchronizing, secondary, strainer, sump or suction (valve)"),
        DeviceSuffix("T", "Transformer, or thyratron"),
        DeviceSuffix("TT", "Transformer, tertiary-voltage side"),
        DeviceSuffix("U", "Under (for example 81U, under-frequency), or unit"),
        DeviceSuffix("V", "Voltage (for example 51V, voltage-restrained)"),
        DeviceSuffix("X", "Auxiliary"),
        DeviceSuffix("Y", "Auxiliary"),
        DeviceSuffix("Z", "Auxiliary, or impedance"),
        DeviceSuffix("a", "Auxiliary contact that is open when the device is open"),
        DeviceSuffix("b", "Auxiliary contact that is closed when the device is open"),
    )

    private val longestFirst = suffixes.sortedByDescending { it.code.length }

    fun explain(code: String): List<Explanation> =
        code.split('/').map { it.filterNot(Char::isWhitespace) }.filter { it.isNotEmpty() }.map { explainOne(it) }

    private fun explainOne(part: String): Explanation {
        val digits = part.takeWhile { it in '0'..'9' }
        val device = digits.takeIf { it.isNotEmpty() && it.length <= 2 }?.toInt()?.let { n -> all.firstOrNull { it.number == n } }
        if (device == null) return Explanation(null, emptyList(), part)
        var rest = part.substring(digits.length)
        val found = mutableListOf<DeviceSuffix>()
        while (rest.isNotEmpty()) {
            // Exact case first, so "b" is the contact suffix; any other lower-case letter reads as its capital.
            // Multi-letter codes first in any case, so "50bf" is breaker failure, not contact b then F.
            val hit = longestFirst.firstOrNull { it.code.length > 1 && it.code[0].isUpperCase() && rest.startsWith(it.code, ignoreCase = true) }
                ?: longestFirst.firstOrNull { rest.startsWith(it.code) }
                ?: longestFirst.firstOrNull { it.code[0].isUpperCase() && rest.startsWith(it.code, ignoreCase = true) }
                ?: break
            found += hit
            rest = rest.substring(hit.code.length)
        }
        return Explanation(device, found, rest.ifEmpty { null })
    }

    /** Matches a device number (including the one a code such as "51G" starts with), or any word in the name or note. */
    fun search(query: String): List<DeviceNumber> {
        val q = query.trim()
        if (q.isEmpty()) return all
        val digits = q.takeWhile { it in '0'..'9' }
        if (digits.isNotEmpty()) {
            val n = digits.toIntOrNull()
            return all.filter { it.number == n }
        }
        val words = q.lowercase().split(Regex("\\s+"))
        return all.filter { dn -> val text = (dn.name + " " + dn.note).lowercase(); words.all { it in text } }
    }
}
