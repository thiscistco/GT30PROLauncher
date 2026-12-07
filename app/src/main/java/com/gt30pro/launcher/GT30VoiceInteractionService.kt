package com.gt30pro.launcher

import android.content.Intent
import android.os.Bundle
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import android.service.voice.VoiceInteractionService

/**
 * GT30 Pro Launcher sebagai "asisten digital" resmi (Voice Interaction API).
 * Setelah pengguna memilihnya di Pengaturan > Aplikasi > Asisten digital,
 * tahan tombol Home / gesture asisten perangkat akan membuka sesi suara
 * launcher (seperti Google Assistant), di layar mana pun.
 *
 * Sesi tidak menampilkan UI sendiri (asisten ini membuka launcher); setelah
 * meluncurkan MainActivity, sesi langsung disembunyikan.
 */
class GT30VoiceInteractionService : VoiceInteractionService()

/**
 * Stub RecognitionService — WAJIB ada karena voice-interaction-service.xml
 * mewajibkan atribut recognitionService. Sesi suara tidak memakainya
 * (pengenalan suara berjalan di MainActivity lewat SpeechRecognizer);
 * stub ini sengaja tidak mengekspor intent-filter STT.
 */
class GT30RecognitionService : android.speech.RecognitionService() {
    override fun onStartListening(recognizerIntent: Intent, listener: Callback) {}
    override fun onCancel(listener: Callback) {}
    override fun onStopListening(listener: Callback) {}
}

class GT30VoiceInteractionSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession =
        GT30VoiceInteractionSession(this)
}

class GT30VoiceInteractionSession(
    context: android.content.Context,
) : VoiceInteractionSession(context) {

    override fun onShow(args: Bundle?, flags: Int) {
        super.onShow(args, flags)
        try {
            val intent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(MainActivity.EXTRA_START_VOICE, true)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        } finally {
            hide()
        }
    }
}
