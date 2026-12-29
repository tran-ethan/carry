package dev.tranethan.carry.settings

import dev.tranethan.carry.data.HistoryFile

/** Where an export or import has got to. */
sealed interface Transfer {
    data object Working : Transfer

    data class Exported(val games: Int) : Transfer

    /** Read and checked. Nothing is saved until the player agrees. */
    data class Ready(val file: HistoryFile, val missing: Int) : Transfer {
        val known get() = file.games.size - missing
    }

    data class Imported(val games: Int) : Transfer

    enum class Failed : Transfer { NOT_EXPORTED, UNREADABLE, NEWER_VERSION, NOT_IMPORTED }
}
