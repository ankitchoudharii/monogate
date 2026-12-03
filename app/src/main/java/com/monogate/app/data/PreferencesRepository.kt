package com.monogate.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.monogate.app.domain.MathDifficulty
import com.monogate.app.domain.MathOperation
import com.monogate.app.domain.UnlockTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "monogate_prefs")

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("AMOLED Dark"),
    LIGHT("Paper Light")
}

data class MonoGateState(
    val protectionEnabled: Boolean = true,
    val unlockDurationMinutes: Int = UnlockTracker.DEFAULT_UNLOCK_MINUTES,
    val difficulty: MathDifficulty = MathDifficulty.SIMPLE,
    val allowedOperations: Set<MathOperation> = MathOperation.entries.toSet(),
    val problemsPerUnlock: Int = 1,
    val questionTimeoutSeconds: Int = 0, // 0 = auto by difficulty, -1 = off, >0 = custom seconds
    val floatingTimerEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val monochromeIcons: Boolean = true,
    val gatedPackages: Set<String> = emptySet(),
    val unlockExpiries: Map<String, Long> = emptyMap(),
    val isLoaded: Boolean = false
)

class PreferencesRepository(
    private val context: Context,
    scope: CoroutineScope
) {
    private object Keys {
        val PROTECTION_ENABLED = booleanPreferencesKey("protection_enabled")
        val UNLOCK_MINUTES = intPreferencesKey("unlock_duration_minutes")
        val DIFFICULTY = stringPreferencesKey("math_difficulty")
        val ALLOWED_OPS = stringSetPreferencesKey("allowed_operations")
        val PROBLEMS_PER_UNLOCK = intPreferencesKey("problems_per_unlock")
        val QUESTION_TIMEOUT_SECONDS = intPreferencesKey("question_timeout_seconds")
        val FLOATING_TIMER_ENABLED = booleanPreferencesKey("floating_timer_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val MONOCHROME_ICONS = booleanPreferencesKey("monochrome_icons")
        val GATED_PACKAGES = stringSetPreferencesKey("gated_packages")
        val UNLOCK_EXPIRIES = stringSetPreferencesKey("unlock_expiries")
    }

    val stateFlow: StateFlow<MonoGateState> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs -> prefs.toMonoGateState() }
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = MonoGateState()
        )

    val currentState: MonoGateState
        get() = stateFlow.value

    suspend fun setProtectionEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PROTECTION_ENABLED] = enabled }
    }

    suspend fun setUnlockDurationMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.UNLOCK_MINUTES] = minutes.coerceIn(1, 120) }
    }

    suspend fun setDifficulty(difficulty: MathDifficulty) {
        context.dataStore.edit { it[Keys.DIFFICULTY] = difficulty.name }
    }

    suspend fun toggleOperation(operation: MathOperation) {
        context.dataStore.edit { prefs ->
            val current = parseOperations(prefs[Keys.ALLOWED_OPS])
            val updated = if (operation in current) {
                if (current.size > 1) current - operation else current
            } else {
                current + operation
            }
            prefs[Keys.ALLOWED_OPS] = updated.map { it.name }.toSet()
        }
    }

    suspend fun setProblemsPerUnlock(count: Int) {
        context.dataStore.edit { it[Keys.PROBLEMS_PER_UNLOCK] = count.coerceIn(1, 5) }
    }

    suspend fun setQuestionTimeoutSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.QUESTION_TIMEOUT_SECONDS] = seconds.coerceIn(-1, 120) }
    }

    suspend fun setFloatingTimerEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FLOATING_TIMER_ENABLED] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setMonochromeIcons(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MONOCHROME_ICONS] = enabled }
    }

    suspend fun togglePackageGated(packageName: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.GATED_PACKAGES] ?: emptySet()
            val updated = if (packageName in current) {
                // Also clean up any unlock timer if user removes it from gated apps
                val expiries = parseExpiries(prefs[Keys.UNLOCK_EXPIRIES]).toMutableMap()
                expiries.remove(packageName)
                prefs[Keys.UNLOCK_EXPIRIES] = serializeExpiries(expiries)
                current - packageName
            } else {
                current + packageName
            }
            prefs[Keys.GATED_PACKAGES] = updated
        }
    }

    suspend fun grantUnlock(packageName: String, durationMinutes: Int? = null) {
        val now = System.currentTimeMillis()
        context.dataStore.edit { prefs ->
            val minutes = durationMinutes
                ?: prefs[Keys.UNLOCK_MINUTES]
                ?: UnlockTracker.DEFAULT_UNLOCK_MINUTES
            val expiry = UnlockTracker.computeExpiryMillis(now, minutes)
            val expiries = UnlockTracker.pruneExpired(
                parseExpiries(prefs[Keys.UNLOCK_EXPIRIES]),
                now
            ).toMutableMap()
            expiries[packageName] = expiry
            prefs[Keys.UNLOCK_EXPIRIES] = serializeExpiries(expiries)
        }
    }

    suspend fun revokeUnlock(packageName: String) {
        val now = System.currentTimeMillis()
        context.dataStore.edit { prefs ->
            val expiries = UnlockTracker.pruneExpired(
                parseExpiries(prefs[Keys.UNLOCK_EXPIRIES]),
                now
            ).toMutableMap()
            expiries.remove(packageName)
            prefs[Keys.UNLOCK_EXPIRIES] = serializeExpiries(expiries)
        }
    }

    suspend fun pruneExpiredUnlocks() {
        val now = System.currentTimeMillis()
        context.dataStore.edit { prefs ->
            val parsed = parseExpiries(prefs[Keys.UNLOCK_EXPIRIES])
            val pruned = UnlockTracker.pruneExpired(parsed, now)
            if (pruned.size != parsed.size) {
                prefs[Keys.UNLOCK_EXPIRIES] = serializeExpiries(pruned)
            }
        }
    }

    private fun Preferences.toMonoGateState(): MonoGateState {
        val difficultyName = this[Keys.DIFFICULTY]
        val difficulty = MathDifficulty.entries.firstOrNull { it.name == difficultyName }
            ?: MathDifficulty.SIMPLE

        val themeName = this[Keys.THEME_MODE]
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName }
            ?: ThemeMode.SYSTEM

        return MonoGateState(
            protectionEnabled = this[Keys.PROTECTION_ENABLED] ?: true,
            unlockDurationMinutes = this[Keys.UNLOCK_MINUTES] ?: UnlockTracker.DEFAULT_UNLOCK_MINUTES,
            difficulty = difficulty,
            allowedOperations = parseOperations(this[Keys.ALLOWED_OPS]),
            problemsPerUnlock = this[Keys.PROBLEMS_PER_UNLOCK] ?: 1,
            questionTimeoutSeconds = this[Keys.QUESTION_TIMEOUT_SECONDS] ?: 0,
            floatingTimerEnabled = this[Keys.FLOATING_TIMER_ENABLED] ?: true,
            themeMode = themeMode,
            monochromeIcons = this[Keys.MONOCHROME_ICONS] ?: true,
            gatedPackages = this[Keys.GATED_PACKAGES] ?: emptySet(),
            unlockExpiries = parseExpiries(this[Keys.UNLOCK_EXPIRIES]),
            isLoaded = true
        )
    }

    private fun parseOperations(raw: Set<String>?): Set<MathOperation> {
        if (raw.isNullOrEmpty()) return MathOperation.entries.toSet()
        val parsed = raw.mapNotNull { name ->
            MathOperation.entries.firstOrNull { it.name == name }
        }.toSet()
        return parsed.ifEmpty { MathOperation.entries.toSet() }
    }

    private fun parseExpiries(raw: Set<String>?): Map<String, Long> {
        if (raw.isNullOrEmpty()) return emptyMap()
        val result = mutableMapOf<String, Long>()
        for (entry in raw) {
            val sep = entry.lastIndexOf('|')
            if (sep <= 0 || sep == entry.lastIndex) continue
            val pkg = entry.substring(0, sep)
            val timestamp = entry.substring(sep + 1).toLongOrNull() ?: continue
            result[pkg] = timestamp
        }
        return result
    }

    private fun serializeExpiries(map: Map<String, Long>): Set<String> =
        map.entries.map { (pkg, ts) -> "$pkg|$ts" }.toSet()
}

data class GateSession(
    val packageName: String,
    val isPreview: Boolean
)

class GateSessionManager {
    private val _activeSession = MutableStateFlow<GateSession?>(null)
    val activeSession: StateFlow<GateSession?> = _activeSession.asStateFlow()

    private val _dismissEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val dismissEvents: SharedFlow<Unit> = _dismissEvents.asSharedFlow()

    fun onGateShown(packageName: String, isPreview: Boolean) {
        _activeSession.value = GateSession(packageName = packageName, isPreview = isPreview)
    }

    fun onGateClosed(packageName: String? = null) {
        val current = _activeSession.value ?: return
        if (packageName == null || current.packageName == packageName) {
            _activeSession.value = null
        }
    }

    fun requestDismissIfActive() {
        val current = _activeSession.value ?: return
        if (!current.isPreview) {
            _activeSession.value = null
            _dismissEvents.tryEmit(Unit)
        }
    }
}
