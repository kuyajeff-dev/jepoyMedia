
package com.jepoyd.jepoymedia.player

import android.content.Context
import android.content.SharedPreferences
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class EqualizerBand(
    val index: Int,
    val frequency: Int,
    val level: Int,
    val minLevel: Int,
    val maxLevel: Int
)

object AudioEqualizerManager {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null

    private var preferences: SharedPreferences? = null

    private const val PREFS_NAME = "jepoymedia_equalizer"

    var isInitialized by mutableStateOf(false)
        private set

    var isEnabled by mutableStateOf(false)
        private set

    var isBassBoostEnabled by mutableStateOf(false)
        private set

    var isVirtualizerEnabled by mutableStateOf(false)
        private set

    var bassStrength by mutableStateOf(0)
        private set

    var virtualizerStrength by mutableStateOf(0)
        private set

    var bands by mutableStateOf<List<EqualizerBand>>(emptyList())
        private set

    var presets by mutableStateOf<List<String>>(emptyList())
        private set

    var selectedPreset by mutableStateOf("Custom")
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var bassBoostSupported by mutableStateOf(false)
        private set

    var virtualizerSupported by mutableStateOf(false)
        private set

    // --------------------------------------------------
    // INITIALIZE EQUALIZER
    // --------------------------------------------------

    fun initialize(
        context: Context,
        audioSessionId: Int
    ) {

        if (audioSessionId == 0) {
            errorMessage = "Invalid audio session."
            return
        }

        release()

        try {

            preferences = context.applicationContext
                .getSharedPreferences(
                    PREFS_NAME,
                    Context.MODE_PRIVATE
                )

            val newEqualizer = Equalizer(0, audioSessionId)
            equalizer = newEqualizer

            val range = newEqualizer.bandLevelRange

            val minLevel = range[0].toInt()
            val maxLevel = range[1].toInt()

            val bandCount =
                newEqualizer.numberOfBands.toInt()

            bands = (0 until bandCount).map { index ->

                val band = index.toShort()

                EqualizerBand(
                    index = index,
                    frequency =
                        newEqualizer.getCenterFreq(band) / 1000,
                    level =
                        newEqualizer.getBandLevel(band).toInt(),
                    minLevel = minLevel,
                    maxLevel = maxLevel
                )
            }

            presets =
                (0 until newEqualizer.numberOfPresets.toInt())
                    .map { index ->
                        newEqualizer.getPresetName(index.toShort())
                    }

            newEqualizer.enabled = false

            // Initialize Bass Boost
            try {

                val bass = BassBoost(0, audioSessionId)

                bassBoost = bass
                bass.enabled = false

                bassBoostSupported = bass.strengthSupported

            } catch (e: Exception) {

                bassBoost = null
                bassBoostSupported = false
            }

            // Initialize Virtualizer
            try {

                val effect = Virtualizer(0, audioSessionId)

                virtualizer = effect
                effect.enabled = false

                virtualizerSupported = effect.strengthSupported

            } catch (e: Exception) {

                virtualizer = null
                virtualizerSupported = false
            }

            isInitialized = true
            errorMessage = null

            // Restore previously saved settings
            restoreSettings()

        } catch (e: Exception) {

            release()

            errorMessage = e.message
                ?: "Unable to initialize the equalizer."
        }
    }

    // --------------------------------------------------
    // RESTORE SAVED SETTINGS
    // --------------------------------------------------

    private fun restoreSettings() {

        val prefs = preferences ?: return
        val effect = equalizer ?: return

        try {

            // Restore frequency bands
            bands = bands.map { band ->

                val savedLevel = prefs.getInt(
                    "band_${band.index}",
                    band.level
                )

                val safeLevel = savedLevel.coerceIn(
                    band.minLevel,
                    band.maxLevel
                )

                effect.setBandLevel(
                    band.index.toShort(),
                    safeLevel.toShort()
                )

                band.copy(level = safeLevel)
            }

            // Restore selected preset name
            selectedPreset = prefs.getString(
                "selected_preset",
                "Custom"
            ) ?: "Custom"

            // Restore Bass Boost strength
            bassStrength = prefs.getInt(
                "bass_strength",
                0
            ).coerceIn(0, 1000)

            if (bassBoostSupported) {
                bassBoost?.setStrength(
                    bassStrength.toShort()
                )
            }

            // Restore Virtualizer strength
            virtualizerStrength = prefs.getInt(
                "virtualizer_strength",
                0
            ).coerceIn(0, 1000)

            if (virtualizerSupported) {
                virtualizer?.setStrength(
                    virtualizerStrength.toShort()
                )
            }

            // Restore enabled states
            isEnabled = prefs.getBoolean(
                "equalizer_enabled",
                false
            )

            isBassBoostEnabled = prefs.getBoolean(
                "bass_enabled",
                false
            )

            isVirtualizerEnabled = prefs.getBoolean(
                "virtualizer_enabled",
                false
            )

            equalizer?.enabled = isEnabled
            bassBoost?.enabled = isBassBoostEnabled
            virtualizer?.enabled = isVirtualizerEnabled

        } catch (e: Exception) {

            errorMessage = e.message
                ?: "Unable to restore equalizer settings."
        }
    }

    // --------------------------------------------------
    // SAVE SETTINGS
    // --------------------------------------------------

    private fun saveSettings() {

        val editor = preferences?.edit() ?: return

        editor.putBoolean(
            "equalizer_enabled",
            isEnabled
        )

        editor.putBoolean(
            "bass_enabled",
            isBassBoostEnabled
        )

        editor.putBoolean(
            "virtualizer_enabled",
            isVirtualizerEnabled
        )

        editor.putInt(
            "bass_strength",
            bassStrength
        )

        editor.putInt(
            "virtualizer_strength",
            virtualizerStrength
        )

        editor.putString(
            "selected_preset",
            selectedPreset
        )

        editor.putInt(
            "band_count",
            bands.size
        )

        bands.forEach { band ->

            editor.putInt(
                "band_${band.index}",
                band.level
            )
        }

        editor.apply()
    }

    // --------------------------------------------------
    // EQUALIZER ON/OFF
    // --------------------------------------------------

    fun toggleEqualizer(enabled: Boolean) {

        try {

            equalizer?.enabled = enabled
            isEnabled = enabled

            saveSettings()

        } catch (e: Exception) {

            errorMessage = e.message
        }
    }

    // --------------------------------------------------
    // FREQUENCY BAND ADJUSTMENT
    // --------------------------------------------------

    fun setBandLevel(
        index: Int,
        level: Int
    ) {

        try {

            val effect = equalizer ?: return
            val band = bands.getOrNull(index) ?: return

            val safeLevel = level.coerceIn(
                band.minLevel,
                band.maxLevel
            )

            effect.setBandLevel(
                index.toShort(),
                safeLevel.toShort()
            )

            bands = bands.map {

                if (it.index == index) {
                    it.copy(level = safeLevel)
                } else {
                    it
                }
            }

            selectedPreset = "Custom"

            saveSettings()

        } catch (e: Exception) {

            errorMessage = e.message
        }
    }

    // --------------------------------------------------
    // APPLY EQUALIZER PRESET
    // --------------------------------------------------

    fun applyPreset(index: Int) {

        try {

            val effect = equalizer ?: return

            if (index !in presets.indices) return

            effect.usePreset(index.toShort())

            val updatedBands = bands.map { band ->

                band.copy(
                    level = effect.getBandLevel(
                        band.index.toShort()
                    ).toInt()
                )
            }

            bands = updatedBands
            selectedPreset = presets[index]

            saveSettings()

        } catch (e: Exception) {

            errorMessage = e.message
        }
    }

    // --------------------------------------------------
    // BASS BOOST ON/OFF
    // --------------------------------------------------

    fun toggleBassBoost(enabled: Boolean) {

        try {

            val effect = bassBoost ?: return

            effect.enabled = enabled
            isBassBoostEnabled = enabled

            saveSettings()

        } catch (e: Exception) {

            errorMessage = e.message
        }
    }

    // --------------------------------------------------
    // BASS BOOST STRENGTH
    // --------------------------------------------------

    fun updateBassStrength(strength: Int) {

        try {

            val safeStrength = strength.coerceIn(0, 1000)

            bassBoost?.setStrength(
                safeStrength.toShort()
            )

            bassStrength = safeStrength

            saveSettings()

        } catch (e: Exception) {

            errorMessage = e.message
        }
    }

    // --------------------------------------------------
    // VIRTUALIZER ON/OFF
    // --------------------------------------------------

    fun toggleVirtualizer(enabled: Boolean) {

        try {

            val effect = virtualizer ?: return

            effect.enabled = enabled
            isVirtualizerEnabled = enabled

            saveSettings()

        } catch (e: Exception) {

            errorMessage = e.message
        }
    }

    // --------------------------------------------------
    // VIRTUALIZER STRENGTH
    // --------------------------------------------------

    fun updateVirtualizerStrength(strength: Int) {

        try {

            val safeStrength = strength.coerceIn(0, 1000)

            virtualizer?.setStrength(
                safeStrength.toShort()
            )

            virtualizerStrength = safeStrength

            saveSettings()

        } catch (e: Exception) {

            errorMessage = e.message
        }
    }

    // --------------------------------------------------
    // RELEASE AUDIO EFFECTS
    // --------------------------------------------------

    fun release() {

        try {
            equalizer?.release()
        } catch (_: Exception) {
        }

        try {
            bassBoost?.release()
        } catch (_: Exception) {
        }

        try {
            virtualizer?.release()
        } catch (_: Exception) {
        }

        equalizer = null
        bassBoost = null
        virtualizer = null

        isInitialized = false

        isEnabled = false
        isBassBoostEnabled = false
        isVirtualizerEnabled = false

        bands = emptyList()
        presets = emptyList()

        bassBoostSupported = false
        virtualizerSupported = false

        // Do not erase saved preferences here.
    }
}
