package dev.tranethan.carry.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.tranethan.carry.custom.CustomGame
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

enum class KeypadOrder { ONE_ON_TOP, SEVEN_ON_TOP }

/**
 * @property custom the custom game played last.
 * @property presets newest first.
 */
data class Settings(
    val keypadOrder: KeypadOrder = KeypadOrder.ONE_ON_TOP,
    val vibrates: Boolean = true,
    val showsTimeLeft: Boolean = true,
    val custom: CustomGame = CustomGame(),
    val presets: List<CustomGame> = emptyList(),
)

class SettingsStore(private val preferences: DataStore<Preferences>) {
    // Changes are made in order, and kept even if the screen that asked for them is gone.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    val settings: Flow<Settings> = preferences.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it.toSettings() }

    fun setKeypadOrder(order: KeypadOrder) = change { it[SEVEN_ON_TOP] = order == KeypadOrder.SEVEN_ON_TOP }

    fun setVibrates(vibrates: Boolean) = change { it[VIBRATES] = vibrates }

    fun setShowsTimeLeft(shows: Boolean) = change { it[SHOWS_TIME_LEFT] = shows }

    fun setCustom(custom: CustomGame) = change { it[CUSTOM] = custom.encode() }

    fun addPreset(preset: CustomGame) = changePresets { listOf(preset) + (it - preset) }

    fun removePreset(preset: CustomGame) = changePresets { it - preset }

    /** Takes over [imported], but keeps the presets that are already here. */
    fun import(imported: Settings) = change {
        val presets = (it.toSettings().presets + imported.presets.map { preset -> preset.simplified() }).distinct()
        it[SEVEN_ON_TOP] = imported.keypadOrder == KeypadOrder.SEVEN_ON_TOP
        it[VIBRATES] = imported.vibrates
        it[SHOWS_TIME_LEFT] = imported.showsTimeLeft
        it[CUSTOM] = imported.custom.encode()
        it[PRESETS] = presets.encode()
    }

    private fun changePresets(edit: (List<CustomGame>) -> List<CustomGame>) =
        change { it[PRESETS] = edit(it.toSettings().presets).encode() }

    private fun List<CustomGame>.encode() = joinToString("\n") { it.encode() }

    private fun change(edit: (MutablePreferences) -> Unit) {
        scope.launch {
            try {
                preferences.edit { edit(it) }
            } catch (_: IOException) {
                // A full phone must not close the app over a setting.
            }
        }
    }

    private fun Preferences.toSettings() = Settings(
        keypadOrder = if (this[SEVEN_ON_TOP] == true) KeypadOrder.SEVEN_ON_TOP else KeypadOrder.ONE_ON_TOP,
        vibrates = this[VIBRATES] ?: true,
        showsTimeLeft = this[SHOWS_TIME_LEFT] ?: true,
        custom = this[CUSTOM]?.let(CustomGame::decode) ?: CustomGame(),
        presets = this[PRESETS].orEmpty().lines().mapNotNull(CustomGame::decode).map { it.simplified() }.distinct(),
    )

    private companion object {
        val SEVEN_ON_TOP = booleanPreferencesKey("seven_on_top")
        val VIBRATES = booleanPreferencesKey("vibrates")
        val SHOWS_TIME_LEFT = booleanPreferencesKey("shows_time_left")
        val CUSTOM = stringPreferencesKey("custom")
        val PRESETS = stringPreferencesKey("presets")
    }
}
