package com.l0gic0l.casiocalc.data

import kotlinx.serialization.Serializable

/** A backup file: everything the app keeps, under a line that says which app wrote it. */
@Serializable
class Backup(val app: String, val state: SavedState) {
    companion object {
        private const val APP = "Classy Calc"

        fun write(state: SavedState): String = StateJson.encodeToString(serializer(), Backup(APP, state))

        /** What [text] holds, or null when it is not a backup of this app. */
        fun read(text: String): SavedState? =
            runCatching { StateJson.decodeFromString(serializer(), text) }.getOrNull()?.takeIf { it.app == APP }?.state
    }
}
