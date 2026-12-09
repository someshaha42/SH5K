package com.example.voxforge.audio

object AudioConfig {
    const val OUTPUT_FORMAT_LABEL = "WAV (PCM)"
    const val OUTPUT_SAMPLE_RATE_HZ = 48_000
    const val OUTPUT_BITS_PER_SAMPLE = 16
    const val OUTPUT_CHANNELS = 1
    const val OUTPUT_BITRATE_BPS =
        OUTPUT_SAMPLE_RATE_HZ * OUTPUT_BITS_PER_SAMPLE * OUTPUT_CHANNELS // 768 kbps
    const val OUTPUT_BITRATE_KBPS = OUTPUT_BITRATE_BPS / 1000
    const val BYTES_PER_SAMPLE = OUTPUT_BITS_PER_SAMPLE / 8
    const val BYTES_PER_SECOND = OUTPUT_SAMPLE_RATE_HZ * OUTPUT_CHANNELS * BYTES_PER_SAMPLE
    const val DSP_HOP_SIZE = 128
}

enum class RecordingStatus {
    IDLE,
    RECORDING,
    PAUSED,
    INTERRUPTED_PAUSED
}

data class AudioHardwareState(
    val inputDeviceId: Int? = null,
    val inputDeviceName: String = "Internal Microphone",
    val isUsbMicConnected: Boolean = false,
    val supportedSampleRates: List<Int> = listOf(48_000),
    val activeInputSampleRateHz: Int = AudioConfig.OUTPUT_SAMPLE_RATE_HZ,
    val activeInputChannelCount: Int = 1,
    val isResamplingActive: Boolean = false
)
