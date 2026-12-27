package com.okallamitra.app.features.jobs.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.okallamitra.app.features.jobs.data.model.VoiceJob
import com.okallamitra.app.features.jobs.data.model.VoiceJob.Slot
import com.okallamitra.app.i18n.AppLanguage
import com.okallamitra.app.i18n.label
import com.okallamitra.app.i18n.tr
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject

/** Midnight UTC of a yyyy-MM-dd day: the same value the date picker gives. */
fun voiceDate(day: String): Date? = runCatching {
    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC"); isLenient = false }.parse(day)
}.getOrNull()

/**
 * A short spoken conversation that fills in a job: ask, listen, let the server pick out the details,
 * ask for the next missing one. The phone does the listening and speaking; nothing is posted from here.
 */
@HiltViewModel
class VoiceJobViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val functions: FirebaseFunctions
) : ViewModel() {

    enum class Phase { SPEAKING, LISTENING, THINKING, WAITING }

    var phase by mutableStateOf(Phase.WAITING)
        private set
    var draft by mutableStateOf(VoiceJob())
        private set
    var question by mutableStateOf("")
        private set
    var heard by mutableStateOf("")
        private set
    var problem by mutableStateOf<String?>(null)
        private set

    /** Loudness of the voice, 0..1, for the microphone ring. */
    var level by mutableFloatStateOf(0f)
        private set

    private val main = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var canSpeak = false
    private var running = false
    private var thinking: Job? = null

    fun start() {
        if (running) return
        running = true
        draft = VoiceJob()
        heard = ""
        problem = null
        phase = Phase.THINKING
        // The first question waits until the phone's voice has loaded.
        tts = TextToSpeech(context) { status ->
            main.post { if (running) { prepareVoice(status == TextToSpeech.SUCCESS); askNext() } }
        }
    }

    fun stop() {
        running = false
        thinking?.cancel()
        recognizer?.destroy()
        recognizer = null
        tts?.shutdown()
        tts = null
        phase = Phase.WAITING
    }

    override fun onCleared() = stop()

    /** The microphone button: talk now, or finish talking. */
    fun onMicTap() {
        when (phase) {
            Phase.LISTENING -> recognizer?.stopListening()
            Phase.THINKING -> Unit
            else -> { tts?.stop(); listen() }
        }
    }

    private fun prepareVoice(loaded: Boolean) {
        val voice = tts ?: return
        canSpeak = loaded && voice.setLanguage(AppLanguage.locale) >= TextToSpeech.LANG_AVAILABLE
        voice.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) = Unit
            override fun onDone(id: String?) { main.post(::afterSpeaking) }
            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) { main.post(::afterSpeaking) }
        })
    }

    private fun askNext() {
        val missing = draft.nextMissing()
        question = when {
            draft == VoiceJob() -> tr("ಯಾವ ಕೆಲಸ, ಎಷ್ಟು ಜನ, ಯಾವಾಗ ಬೇಕು? ಹೇಳಿ.", "What work is it, how many people, and when? Tell me.")
            missing == Slot.CATEGORY -> tr("ಯಾವ ಕೆಲಸ? ನಾಟಿ, ಕಟಾವು, ಕಳೆ, ಸಿಂಪಡಣೆ?", "What work is it? Transplanting, harvesting, weeding or spraying?")
            missing == Slot.WORKERS -> tr("ಎಷ್ಟು ಜನ ಬೇಕು?", "How many people do you need?")
            missing == Slot.DATE -> tr("ಯಾವ ದಿನ ಕೆಲಸ ಶುರು?", "Which day does the work start?")
            missing == Slot.DAYS -> tr("ಎಷ್ಟು ದಿನದ ಕೆಲಸ?", "How many days of work is it?")
            missing == Slot.WAGE -> tr("ಒಬ್ಬರಿಗೆ ಒಂದು ದಿನಕ್ಕೆ ಎಷ್ಟು ಕೂಲಿ?", "How much will you pay one person for a day?")
            else -> summary()
        }
        say(question)
    }

    private fun summary(): String {
        val day = draft.date?.let(::voiceDate)?.let {
            SimpleDateFormat("EEEE, d MMMM", AppLanguage.locale).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(it)
        }.orEmpty()
        val work = label(draft.category.orEmpty())
        return tr(
            "$work ಕೆಲಸ, ${draft.workers} ಜನ, $day, ${draft.days} ದಿನ, ಒಬ್ಬರಿಗೆ ದಿನಕ್ಕೆ ${draft.wage} ರೂಪಾಯಿ. ಸರಿ ಇದ್ದರೆ ಪೋಸ್ಟ್ ಒತ್ತಿ.",
            "$work, ${draft.workers} people, $day, ${draft.days} days, ${draft.wage} rupees a day each. If that's right, press Post."
        )
    }

    private fun say(text: String) {
        phase = Phase.SPEAKING
        val spoken = canSpeak && tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ask") == TextToSpeech.SUCCESS
        if (!spoken) afterSpeaking()   // no Kannada voice on this phone: the question is on screen
    }

    private fun afterSpeaking() {
        if (!running || phase != Phase.SPEAKING) return
        if (draft.nextMissing() == null) phase = Phase.WAITING else listen()
    }

    private fun listen() {
        if (!running) return
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            return fail(tr("ಈ ಫೋನ್‌ನಲ್ಲಿ ಧ್ವನಿ ಗುರುತಿಸುವಿಕೆ ಇಲ್ಲ. ಟೈಪ್ ಮಾಡಿ.", "This phone can't recognise speech. Please type instead."))
        }
        problem = null
        heard = ""
        level = 0f
        phase = Phase.LISTENING
        val mic = recognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also {
            it.setRecognitionListener(listener)
            recognizer = it
        }
        mic.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, AppLanguage.locale.toLanguageTag())
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        )
    }

    private val listener = object : RecognitionListener {
        override fun onRmsChanged(rms: Float) { level = ((rms + 2f) / 12f).coerceIn(0f, 1f) }
        override fun onPartialResults(results: Bundle?) { best(results)?.let { heard = it } }
        override fun onResults(results: Bundle?) {
            val text = best(results)
            if (text == null) onError(SpeechRecognizer.ERROR_NO_MATCH) else understand(text)
        }
        override fun onError(error: Int) {
            if (!running || phase != Phase.LISTENING) return
            fail(
                when (error) {
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_SERVER ->
                        tr("ಇಂಟರ್ನೆಟ್ ಇಲ್ಲ. ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ.", "No internet. Please try again.")
                    ERROR_LANGUAGE_NOT_SUPPORTED, ERROR_LANGUAGE_UNAVAILABLE ->
                        tr("ಈ ಫೋನ್ ಕನ್ನಡ ಧ್ವನಿ ಗುರುತಿಸುವುದಿಲ್ಲ. ಟೈಪ್ ಮಾಡಿ.", "This phone can't recognise this language. Please type instead.")
                    else -> tr("ಕೇಳಿಸಲಿಲ್ಲ. ಮೈಕ್ ಒತ್ತಿ ಮತ್ತೆ ಹೇಳಿ.", "I didn't hear that. Tap the microphone and say it again.")
                }
            )
        }
        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() { level = 0f }
        override fun onEvent(type: Int, params: Bundle?) = Unit
        private fun best(results: Bundle?) =
            results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.takeIf(String::isNotBlank)
    }

    private fun understand(text: String) {
        if (!running) return
        heard = text
        phase = Phase.THINKING
        thinking = viewModelScope.launch {
            val request = mapOf(
                "text" to text,
                "asked" to draft.nextMissing()?.key.takeIf { draft != VoiceJob() },
                "known" to draft.toMap(),
                "language" to if (AppLanguage.isKannada) "kn" else "en"
            )
            try {
                val found = VoiceJob.from(functions.getHttpsCallable("understandJobVoice").call(request).await().data as Map<*, *>)
                draft += found
                askNext()
            } catch (e: FirebaseFunctionsException) {
                Log.e("VoiceJob", "Could not understand: ${e.code}")
                fail(
                    if (e.code == FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED)
                        tr("ಈಗ ತುಂಬಾ ಜನ ಬಳಸುತ್ತಿದ್ದಾರೆ. ಟೈಪ್ ಮಾಡಿ ಅಥವಾ ನಂತರ ಪ್ರಯತ್ನಿಸಿ.", "The voice helper is at its limit. Please type, or try again later.")
                    else tr("ಅರ್ಥವಾಗಲಿಲ್ಲ. ಮೈಕ್ ಒತ್ತಿ ಮತ್ತೆ ಹೇಳಿ.", "Something went wrong. Tap the microphone and say it again.")
                )
            }
        }
    }

    private fun fail(message: String) {
        problem = message
        phase = Phase.WAITING
    }

    private companion object {
        // SpeechRecognizer's own constants need Android 12.
        const val ERROR_LANGUAGE_NOT_SUPPORTED = 12
        const val ERROR_LANGUAGE_UNAVAILABLE = 13
    }
}
