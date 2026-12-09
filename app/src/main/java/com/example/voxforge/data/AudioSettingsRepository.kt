package com.example.voxforge.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.voxforge.dsp.EchoConfig
import com.example.voxforge.dsp.EffectsRackConfig
import com.example.voxforge.dsp.EqualizerConfig
import com.example.voxforge.dsp.FilterSlope
import com.example.voxforge.dsp.HallConfig
import com.example.voxforge.dsp.HighPassConfig
import com.example.voxforge.dsp.LowPassConfig
import com.example.voxforge.dsp.NoiseGateConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.audioStudioDataStore: DataStore<Preferences> by preferencesDataStore(name = "audio_studio_settings")

class AudioSettingsRepository(private val context: Context) {

    private object Keys {
        val GATE_ENABLED = booleanPreferencesKey("fx_gate_enabled")
        val GATE_MIX = intPreferencesKey("fx_gate_mix")
        val GATE_THRESHOLD_DB = floatPreferencesKey("fx_gate_threshold_db")
        val GATE_ATTACK_MS = floatPreferencesKey("fx_gate_attack_ms")
        val GATE_HOLD_MS = floatPreferencesKey("fx_gate_hold_ms")
        val GATE_RELEASE_MS = floatPreferencesKey("fx_gate_release_ms")
        val GATE_RANGE_DB = floatPreferencesKey("fx_gate_range_db")

        val LPF_ENABLED = booleanPreferencesKey("fx_lpf_enabled")
        val LPF_MIX = intPreferencesKey("fx_lpf_mix")
        val LPF_CUTOFF = floatPreferencesKey("fx_lpf_cutoff")
        val LPF_RESONANCE = floatPreferencesKey("fx_lpf_resonance")
        val LPF_SLOPE = intPreferencesKey("fx_lpf_slope")

        val HPF_ENABLED = booleanPreferencesKey("fx_hpf_enabled")
        val HPF_MIX = intPreferencesKey("fx_hpf_mix")
        val HPF_CUTOFF = floatPreferencesKey("fx_hpf_cutoff")
        val HPF_RESONANCE = floatPreferencesKey("fx_hpf_resonance")
        val HPF_SLOPE = intPreferencesKey("fx_hpf_slope")

        val EQ_ENABLED = booleanPreferencesKey("fx_eq_enabled")
        val EQ_MIX = intPreferencesKey("fx_eq_mix")
        val EQ_LOW_FREQ = floatPreferencesKey("fx_eq_low_freq")
        val EQ_LOW_GAIN = floatPreferencesKey("fx_eq_low_gain")
        val EQ_MID1_FREQ = floatPreferencesKey("fx_eq_mid1_freq")
        val EQ_MID1_GAIN = floatPreferencesKey("fx_eq_mid1_gain")
        val EQ_MID1_Q = floatPreferencesKey("fx_eq_mid1_q")
        val EQ_MID2_FREQ = floatPreferencesKey("fx_eq_mid2_freq")
        val EQ_MID2_GAIN = floatPreferencesKey("fx_eq_mid2_gain")
        val EQ_MID2_Q = floatPreferencesKey("fx_eq_mid2_q")
        val EQ_MID3_FREQ = floatPreferencesKey("fx_eq_mid3_freq")
        val EQ_MID3_GAIN = floatPreferencesKey("fx_eq_mid3_gain")
        val EQ_MID3_Q = floatPreferencesKey("fx_eq_mid3_q")
        val EQ_HIGH_FREQ = floatPreferencesKey("fx_eq_high_freq")
        val EQ_HIGH_GAIN = floatPreferencesKey("fx_eq_high_gain")

        val REV_ENABLED = booleanPreferencesKey("fx_rev_enabled")
        val REV_MIX = intPreferencesKey("fx_rev_mix")
        val REV_ROOM_SIZE = intPreferencesKey("fx_rev_room_size")
        val REV_DECAY_SEC = floatPreferencesKey("fx_rev_decay_sec")
        val REV_DAMPING = intPreferencesKey("fx_rev_damping")
        val REV_WET = intPreferencesKey("fx_rev_wet")
        val REV_DRY = intPreferencesKey("fx_rev_dry")
        val REV_WIDTH = intPreferencesKey("fx_rev_width")
        val REV_PREDELAY = floatPreferencesKey("fx_rev_predelay")

        val ECHO_ENABLED = booleanPreferencesKey("fx_echo_enabled")
        val ECHO_MIX = intPreferencesKey("fx_echo_mix")
        val ECHO_TIME = intPreferencesKey("fx_echo_time")
        val ECHO_FEEDBACK = intPreferencesKey("fx_echo_feedback")
        val ECHO_LEVEL = intPreferencesKey("fx_echo_level")
        val ECHO_PINGPONG = booleanPreferencesKey("fx_echo_pingpong")
        val ECHO_LOWCUT = floatPreferencesKey("fx_echo_lowcut")

        val HALL_ENABLED = booleanPreferencesKey("fx_hall_enabled")
        val HALL_ECHO = intPreferencesKey("fx_hall_echo")
        val HALL_REVERB = intPreferencesKey("fx_hall_reverb")
    }

    val effectsFlow: Flow<EffectsRackConfig> = context.audioStudioDataStore.data.map { prefs ->
        val lpfSlope = if (prefs[Keys.LPF_SLOPE] == 24) FilterSlope.SLOPE_24 else FilterSlope.SLOPE_12
        val hpfSlope = if (prefs[Keys.HPF_SLOPE] == 24) FilterSlope.SLOPE_24 else FilterSlope.SLOPE_12
        EffectsRackConfig(
            noiseGate = NoiseGateConfig(
                enabled = prefs[Keys.GATE_ENABLED] ?: false,
                mixPercent = prefs[Keys.GATE_MIX] ?: NoiseGateConfig.DEFAULT_MIX_PCT,
                thresholdDb = prefs[Keys.GATE_THRESHOLD_DB] ?: NoiseGateConfig.DEFAULT_THRESHOLD_DB,
                attackMs = prefs[Keys.GATE_ATTACK_MS] ?: NoiseGateConfig.DEFAULT_ATTACK_MS,
                holdMs = prefs[Keys.GATE_HOLD_MS] ?: NoiseGateConfig.DEFAULT_HOLD_MS,
                releaseMs = prefs[Keys.GATE_RELEASE_MS] ?: NoiseGateConfig.DEFAULT_RELEASE_MS,
                rangeDb = prefs[Keys.GATE_RANGE_DB] ?: NoiseGateConfig.DEFAULT_RANGE_DB
            ),
            lowPass = LowPassConfig(
                enabled = prefs[Keys.LPF_ENABLED] ?: false,
                mixPercent = prefs[Keys.LPF_MIX] ?: 100,
                cutoffHz = prefs[Keys.LPF_CUTOFF] ?: 5000f,
                resonance = prefs[Keys.LPF_RESONANCE] ?: 0.71f,
                slope = lpfSlope
            ),
            highPass = HighPassConfig(
                enabled = prefs[Keys.HPF_ENABLED] ?: false,
                mixPercent = prefs[Keys.HPF_MIX] ?: 100,
                cutoffHz = prefs[Keys.HPF_CUTOFF] ?: 200f,
                resonance = prefs[Keys.HPF_RESONANCE] ?: 0.71f,
                slope = hpfSlope
            ),
            equalizer = EqualizerConfig(
                enabled = prefs[Keys.EQ_ENABLED] ?: false,
                mixPercent = prefs[Keys.EQ_MIX] ?: 100,
                lowFreqHz = prefs[Keys.EQ_LOW_FREQ] ?: 120f,
                lowGainDb = prefs[Keys.EQ_LOW_GAIN] ?: 0f,
                mid1FreqHz = prefs[Keys.EQ_MID1_FREQ] ?: 400f,
                mid1GainDb = prefs[Keys.EQ_MID1_GAIN] ?: 0f,
                mid1Q = prefs[Keys.EQ_MID1_Q] ?: 0.71f,
                mid2FreqHz = prefs[Keys.EQ_MID2_FREQ] ?: 1500f,
                mid2GainDb = prefs[Keys.EQ_MID2_GAIN] ?: 0f,
                mid2Q = prefs[Keys.EQ_MID2_Q] ?: 1.00f,
                mid3FreqHz = prefs[Keys.EQ_MID3_FREQ] ?: 5000f,
                mid3GainDb = prefs[Keys.EQ_MID3_GAIN] ?: 0f,
                mid3Q = prefs[Keys.EQ_MID3_Q] ?: 1.00f,
                highFreqHz = prefs[Keys.EQ_HIGH_FREQ] ?: 10000f,
                highGainDb = prefs[Keys.EQ_HIGH_GAIN] ?: 0f
            ),
            reverb = com.example.voxforge.dsp.ReverbConfig(
                enabled = prefs[Keys.REV_ENABLED] ?: false,
                mixPercent = prefs[Keys.REV_MIX] ?: 81,
                roomSizePercent = prefs[Keys.REV_ROOM_SIZE] ?: 50,
                decayTimeSec = prefs[Keys.REV_DECAY_SEC] ?: 1.6f,
                dampingPercent = prefs[Keys.REV_DAMPING] ?: 50,
                wetPercent = prefs[Keys.REV_WET] ?: 30,
                dryPercent = prefs[Keys.REV_DRY] ?: 100,
                widthPercent = prefs[Keys.REV_WIDTH] ?: 100,
                preDelayMs = prefs[Keys.REV_PREDELAY] ?: 0f
            ),
            echo = EchoConfig(
                enabled = prefs[Keys.ECHO_ENABLED] ?: false,
                mixPercent = prefs[Keys.ECHO_MIX] ?: 60,
                timeMs = prefs[Keys.ECHO_TIME] ?: 250,
                feedbackPercent = prefs[Keys.ECHO_FEEDBACK] ?: 35,
                echoLevelPercent = prefs[Keys.ECHO_LEVEL] ?: 30,
                pingPong = prefs[Keys.ECHO_PINGPONG] ?: false,
                lowCutHz = prefs[Keys.ECHO_LOWCUT] ?: 80f
            ),
            hall = HallConfig(
                enabled = prefs[Keys.HALL_ENABLED] ?: false,
                echoAmount = prefs[Keys.HALL_ECHO] ?: 55,
                reverberationAmount = prefs[Keys.HALL_REVERB] ?: 71
            )
        )
    }

    suspend fun saveEffectsRack(config: EffectsRackConfig) {
        context.audioStudioDataStore.edit { prefs ->
            val g = config.noiseGate
            prefs[Keys.GATE_ENABLED] = g.enabled
            prefs[Keys.GATE_MIX] = g.mixPercent
            prefs[Keys.GATE_THRESHOLD_DB] = g.thresholdDb
            prefs[Keys.GATE_ATTACK_MS] = g.attackMs
            prefs[Keys.GATE_HOLD_MS] = g.holdMs
            prefs[Keys.GATE_RELEASE_MS] = g.releaseMs
            prefs[Keys.GATE_RANGE_DB] = g.rangeDb

            val lp = config.lowPass
            prefs[Keys.LPF_ENABLED] = lp.enabled
            prefs[Keys.LPF_MIX] = lp.mixPercent
            prefs[Keys.LPF_CUTOFF] = lp.cutoffHz
            prefs[Keys.LPF_RESONANCE] = lp.resonance
            prefs[Keys.LPF_SLOPE] = lp.slope.dbPerOct

            val hp = config.highPass
            prefs[Keys.HPF_ENABLED] = hp.enabled
            prefs[Keys.HPF_MIX] = hp.mixPercent
            prefs[Keys.HPF_CUTOFF] = hp.cutoffHz
            prefs[Keys.HPF_RESONANCE] = hp.resonance
            prefs[Keys.HPF_SLOPE] = hp.slope.dbPerOct

            val eq = config.equalizer
            prefs[Keys.EQ_ENABLED] = eq.enabled
            prefs[Keys.EQ_MIX] = eq.mixPercent
            prefs[Keys.EQ_LOW_FREQ] = eq.lowFreqHz
            prefs[Keys.EQ_LOW_GAIN] = eq.lowGainDb
            prefs[Keys.EQ_MID1_FREQ] = eq.mid1FreqHz
            prefs[Keys.EQ_MID1_GAIN] = eq.mid1GainDb
            prefs[Keys.EQ_MID1_Q] = eq.mid1Q
            prefs[Keys.EQ_MID2_FREQ] = eq.mid2FreqHz
            prefs[Keys.EQ_MID2_GAIN] = eq.mid2GainDb
            prefs[Keys.EQ_MID2_Q] = eq.mid2Q
            prefs[Keys.EQ_MID3_FREQ] = eq.mid3FreqHz
            prefs[Keys.EQ_MID3_GAIN] = eq.mid3GainDb
            prefs[Keys.EQ_MID3_Q] = eq.mid3Q
            prefs[Keys.EQ_HIGH_FREQ] = eq.highFreqHz
            prefs[Keys.EQ_HIGH_GAIN] = eq.highGainDb

            val rev = config.reverb
            prefs[Keys.REV_ENABLED] = rev.enabled
            prefs[Keys.REV_MIX] = rev.mixPercent
            prefs[Keys.REV_ROOM_SIZE] = rev.roomSizePercent
            prefs[Keys.REV_DECAY_SEC] = rev.decayTimeSec
            prefs[Keys.REV_DAMPING] = rev.dampingPercent
            prefs[Keys.REV_WET] = rev.wetPercent
            prefs[Keys.REV_DRY] = rev.dryPercent
            prefs[Keys.REV_WIDTH] = rev.widthPercent
            prefs[Keys.REV_PREDELAY] = rev.preDelayMs

            val ec = config.echo
            prefs[Keys.ECHO_ENABLED] = ec.enabled
            prefs[Keys.ECHO_MIX] = ec.mixPercent
            prefs[Keys.ECHO_TIME] = ec.timeMs
            prefs[Keys.ECHO_FEEDBACK] = ec.feedbackPercent
            prefs[Keys.ECHO_LEVEL] = ec.echoLevelPercent
            prefs[Keys.ECHO_PINGPONG] = ec.pingPong
            prefs[Keys.ECHO_LOWCUT] = ec.lowCutHz

            val hall = config.hall
            prefs[Keys.HALL_ENABLED] = hall.enabled
            prefs[Keys.HALL_ECHO] = hall.echoAmount
            prefs[Keys.HALL_REVERB] = hall.reverberationAmount
        }
    }
}
