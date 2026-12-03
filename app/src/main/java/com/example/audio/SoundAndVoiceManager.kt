package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import com.example.model.ManeuverType
import com.example.model.VoiceConfig
import com.example.model.VoiceLanguageStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

class SoundAndVoiceManager(
    context: Context,
    private val scope: CoroutineScope
) {
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var currentConfig = VoiceConfig()
    private var lastSpokenKey: String = ""
    private var lastAlertTimeMs: Long = 0L

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                ttsReady = (status == TextToSpeech.SUCCESS)
                if (ttsReady) {
                    applyConfig(currentConfig)
                }
            }
        } catch (_: Throwable) {
            ttsReady = false
        }
    }

    fun applyConfig(config: VoiceConfig) {
        currentConfig = config
        val engine = tts ?: return
        if (!ttsReady) return
        try {
            engine.setSpeechRate(config.speedPreset.rate)
            engine.setPitch(config.pitchPreset.pitch)
            val targetLocale = if (config.languageStyle == VoiceLanguageStyle.URDU_ROMAN) {
                val ur = Locale("ur", "PK")
                val res = engine.isLanguageAvailable(ur)
                if (res >= TextToSpeech.LANG_AVAILABLE) ur else Locale.ENGLISH
            } else {
                Locale.ENGLISH
            }
            engine.language = targetLocale
        } catch (_: Throwable) {
        }
    }

    fun testVoice(config: VoiceConfig) {
        applyConfig(config)
        val phrase = if (config.languageStyle == VoiceLanguageStyle.URDU_ROMAN) {
            "Assalam o alaikum. Rasta Nav voice guidance ready hai. Agle sau meter mein bayein murein."
        } else {
            "Rasta Nav voice guidance is ready. In one hundred meters, turn left ahead."
        }
        speakInternal(phrase, queueFlush = true)
    }

    fun speakTurnPrompt(
        stepKey: String,
        maneuver: ManeuverType?,
        roadName: String,
        distanceMeters: Int,
        config: VoiceConfig
    ) {
        if (!config.enabled || stepKey == lastSpokenKey) return
        lastSpokenKey = stepKey
        applyConfig(config)

        val cleanRoad = roadName.ifBlank { "next road" }
        val text = if (config.languageStyle == VoiceLanguageStyle.URDU_ROMAN) {
            when (maneuver) {
                ManeuverType.LEFT -> "Agle $distanceMeters meter mein left murein, $cleanRoad par"
                ManeuverType.SLIGHT_LEFT -> "Agle $distanceMeters meter mein thora left rakhein, $cleanRoad"
                ManeuverType.RIGHT -> "Agle $distanceMeters meter mein right murein, $cleanRoad par"
                ManeuverType.SLIGHT_RIGHT -> "Agle $distanceMeters meter mein thora right rakhein, $cleanRoad"
                ManeuverType.ROUNDABOUT -> "Agle $distanceMeters meter mein chowrangi se $cleanRoad par niklein"
                ManeuverType.UTURN -> "Agle $distanceMeters meter mein U turn lein"
                ManeuverType.ARRIVE -> "Aap apni manzil par pohanch gaye hain"
                else -> "$cleanRoad par seedha chalte rahein"
            }
        } else {
            when (maneuver) {
                ManeuverType.LEFT -> "In $distanceMeters meters, turn left onto $cleanRoad"
                ManeuverType.SLIGHT_LEFT -> "In $distanceMeters meters, keep left onto $cleanRoad"
                ManeuverType.RIGHT -> "In $distanceMeters meters, turn right onto $cleanRoad"
                ManeuverType.SLIGHT_RIGHT -> "In $distanceMeters meters, keep right onto $cleanRoad"
                ManeuverType.ROUNDABOUT -> "In $distanceMeters meters, enter the roundabout onto $cleanRoad"
                ManeuverType.UTURN -> "In $distanceMeters meters, make a U-turn"
                ManeuverType.ARRIVE -> "You have arrived at your destination"
                else -> "Continue straight on $cleanRoad"
            }
        }
        speakInternal(text, queueFlush = true)
    }

    fun speakHazardAlert(message: String, config: VoiceConfig) {
        if (!config.enabled || !config.speakHazardAlerts) return
        val now = System.currentTimeMillis()
        if (now - lastAlertTimeMs < 5500L) return
        lastAlertTimeMs = now
        applyConfig(config)
        speakInternal(message, queueFlush = false)
    }

    fun speakAccidentAlert(entityName: String, speedKmh: Int, config: VoiceConfig) {
        if (!config.enabled) return
        lastAlertTimeMs = System.currentTimeMillis()
        applyConfig(config)
        val text = if (config.languageStyle == VoiceLanguageStyle.URDU_ROMAN) {
            "Accident! $entityName se $speedKmh ki speed par takkar ho gayi hai. Gaari ruk gayi hai."
        } else {
            "Accident detected! Collision with $entityName at $speedKmh kilometers per hour."
        }
        speakInternal(text, queueFlush = true)
    }

    fun resetNavigationSpeech() {
        lastSpokenKey = ""
    }

    private fun speakInternal(text: String, queueFlush: Boolean) {
        if (!ttsReady) return
        try {
            val mode = if (queueFlush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts?.speak(text, mode, null, "rasta_nav_${System.currentTimeMillis()}")
        } catch (_: Throwable) {
        }
    }

    fun playIndicatorTick(enabled: Boolean, highTick: Boolean) {
        if (!enabled) return
        playToneAsync(freqHz = if (highTick) 880.0 else 660.0, durationMs = 24, amplitude = 0.14)
    }

    fun playHorn(enabled: Boolean) {
        if (!enabled) return
        playDualToneAsync(freq1 = 415.0, freq2 = 520.0, durationMs = 170, amplitude = 0.30)
    }

    fun playAebWarningBeep(enabled: Boolean) {
        if (!enabled) return
        playToneAsync(freqHz = 1280.0, durationMs = 95, amplitude = 0.25)
    }

    fun playReverseBeep(enabled: Boolean) {
        if (!enabled) return
        playToneAsync(freqHz = 1040.0, durationMs = 65, amplitude = 0.18)
    }

    fun playCrashImpactSound(enabled: Boolean) {
        if (!enabled) return
        scope.launch(Dispatchers.Default) {
            playPcm(340) { t ->
                val thud = sin(2.0 * PI * 92.0 * t) * 0.65 + sin(2.0 * PI * 54.0 * t) * 0.55
                val crunch = sin(2.0 * PI * (310.0 - 220.0 * t) * t) * 0.40
                val decay = (1.0 - (t / 0.34)).coerceIn(0.0, 1.0)
                ((thud + crunch) * decay * 0.55).coerceIn(-0.95, 0.95)
            }
        }
    }

    private fun playToneAsync(freqHz: Double, durationMs: Int, amplitude: Double) {
        scope.launch(Dispatchers.Default) {
            playPcm(durationMs) { t -> sin(2.0 * PI * freqHz * t) * amplitude }
        }
    }

    private fun playDualToneAsync(freq1: Double, freq2: Double, durationMs: Int, amplitude: Double) {
        scope.launch(Dispatchers.Default) {
            playPcm(durationMs) { t ->
                ((sin(2.0 * PI * freq1 * t) + sin(2.0 * PI * freq2 * t)) * 0.5) * amplitude
            }
        }
    }

    private fun playPcm(durationMs: Int, sampleFn: (Double) -> Double) {
        try {
            val sampleRate = 22050
            val numSamples = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(numSamples)
            for (i in 0 until numSamples) {
                val env = when {
                    i < numSamples * 0.12 -> i / (numSamples * 0.12)
                    i > numSamples * 0.78 -> (numSamples - i) / (numSamples * 0.22)
                    else -> 1.0
                }.coerceIn(0.0, 1.0)
                val v = (sampleFn(i / sampleRate.toDouble()) * env * Short.MAX_VALUE).toInt()
                buffer[i] = v.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(buffer, 0, buffer.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 30L)
            track.stop()
            track.release()
        } catch (_: Throwable) {
        }
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Throwable) {
        }
    }
}
