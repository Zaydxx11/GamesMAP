package com.example.data.location

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class VoiceNavigator(context: Context) {

  private var tts: TextToSpeech? = null
  private var isReady = false

  init {
    tts = TextToSpeech(context.applicationContext) { status ->
      if (status == TextToSpeech.SUCCESS) {
        val result = tts?.setLanguage(Locale.getDefault())
        isReady = result != TextToSpeech.LANG_MISSING_DATA &&
          result != TextToSpeech.LANG_NOT_SUPPORTED
      }
    }
  }

  fun speak(message: String) {
    if (!isReady || message.isBlank()) return
    tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "gameverse_nav_${System.currentTimeMillis()}")
  }

  fun stop() {
    tts?.stop()
  }

  fun shutdown() {
    tts?.stop()
    tts?.shutdown()
    tts = null
    isReady = false
  }
}
