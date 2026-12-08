package com.example.audio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class UiAudioPlayer(context: Context) {
  private val appContext = context.applicationContext
  private var toneGen: ToneGenerator? = runCatching {
    ToneGenerator(AudioManager.STREAM_MUSIC, 60)
  }.getOrNull()

  fun playClick(soundVolume: Float) {
    if (soundVolume <= 0.05f) return
    runCatching {
      toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, 35)
    }
  }

  fun playSuccess(soundVolume: Float) {
    if (soundVolume <= 0.05f) return
    runCatching {
      toneGen?.startTone(ToneGenerator.TONE_PROP_ACK, 180)
    }
  }

  fun playFailure(soundVolume: Float) {
    if (soundVolume <= 0.05f) return
    runCatching {
      toneGen?.startTone(ToneGenerator.TONE_PROP_NACK, 220)
    }
  }

  @Suppress("DEPRECATION")
  fun vibrateImpact(enabled: Boolean, ms: Long = 55L) {
    if (!enabled) return
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
      } else {
        val vib = appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          vib?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
          vib?.vibrate(ms)
        }
      }
    }
  }
}
