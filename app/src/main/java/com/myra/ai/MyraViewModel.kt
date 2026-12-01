package com.myra.ai

import android.Manifest
import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.myra.ai.apps.AppRepository
import com.myra.ai.apps.LaunchableApp
import com.myra.ai.notifications.MyraNotificationListener
import com.myra.ai.notifications.NotificationBus
import com.myra.ai.notifications.NotificationEvent
import com.myra.ai.settings.MyraSettings
import com.myra.ai.settings.SettingsStore
import com.myra.ai.smart.ModeId
import com.myra.ai.smart.ModePolicy
import com.myra.ai.voice.Command
import com.myra.ai.voice.CommandParser
import com.myra.ai.voice.Speaker
import com.myra.ai.voice.SpeechInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class LogEntry(val id: Long, val fromUser: Boolean, val text: String, val timeMillis: Long)

class MyraViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application
    private val store = SettingsStore(application)
    private val apps = AppRepository(application)
    private val speaker = Speaker(application)
    private val speechInput = SpeechInput(application)

    val settings: StateFlow<MyraSettings> = store.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, MyraSettings())

    val notifications: StateFlow<List<NotificationEvent>> = NotificationBus.feed
    val speaking: StateFlow<Boolean> = speaker.speaking

    private val _log = MutableStateFlow<List<LogEntry>>(emptyList())
    val log: StateFlow<List<LogEntry>> = _log.asStateFlow()

    private val _listening = MutableStateFlow(false)
    val listening: StateFlow<Boolean> = _listening.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    private val _installedApps = MutableStateFlow<List<LaunchableApp>?>(null)
    val installedApps: StateFlow<List<LaunchableApp>?> = _installedApps.asStateFlow()

    private var nextLogId = 0L

    init {
        viewModelScope.launch {
            settings.collect { NotificationBus.settings = it }
        }
        NotificationBus.speaker = { text ->
            val s = NotificationBus.settings
            if (ModePolicy.speechAllowed(s.activeMode)) {
                speaker.speak(text, s.language, s.speechRate, s.pitch)
            }
        }
    }

    // ---------- Permission helpers (real checks, no simulated grants) ----------

    fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun hasNotificationAccess(): Boolean = MyraNotificationListener.isAccessEnabled(appContext)

    fun isSpeechRecognitionAvailable(): Boolean = speechInput.isAvailable()

    // ---------- Voice ----------

    fun startListening() {
        if (!hasMicPermission()) {
            _voiceError.value = "Microphone permission nahi hai. Permission Center se allow karein."
            return
        }
        _voiceError.value = null
        _partialText.value = ""
        speaker.stop()
        _listening.value = true
        speechInput.listen(
            language = settings.value.language,
            onPartialText = { _partialText.value = it },
            onFinalText = { text ->
                _listening.value = false
                _partialText.value = text
                submitCommand(text)
            },
            onFailure = { message ->
                _listening.value = false
                _voiceError.value = message
            },
        )
    }

    fun stopListening() {
        speechInput.stop()
        _listening.value = false
    }

    fun stopSpeaking() {
        speaker.stop()
    }

    fun testVoice() {
        viewModelScope.launch {
            val s = store.settings.first()
            val spoke = speaker.speak("MYRA AI ULTRA ki awaaz theek hai.", s.language, s.speechRate, s.pitch)
            if (!spoke) {
                _voiceError.value = "Bolne ki awaaz is language ke liye available nahi hai. Device ki TTS settings check karein."
            }
        }
    }

    /** Runs a typed or spoken command through the parser and the real action handlers. */
    fun submitCommand(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        addLog(fromUser = true, text = clean)
        viewModelScope.launch {
            val reply = execute(CommandParser.parse(clean))
            if (reply.isNotEmpty()) {
                addLog(fromUser = false, text = reply)
                val s = store.settings.first()
                if (ModePolicy.speechAllowed(s.activeMode)) {
                    val spoke = speaker.speak(reply, s.language, s.speechRate, s.pitch)
                    if (!spoke) {
                        _voiceError.value = "Bolne ki awaaz is language ke liye ready nahi hai."
                    }
                }
            }
        }
    }

    private suspend fun execute(command: Command): String {
        return when (command) {
            is Command.OpenApp -> openApp(command.name)
            Command.OpenSettings -> {
                if (launchSystemSettings()) "Settings khol raha hoon." else "Settings abhi khul nahi paayi."
            }
            Command.StopSpeaking -> {
                speaker.stop()
                "" // Stopping is silent by design.
            }
            is Command.SetMode -> setModeFromVoice(command.mode, command.enabled)
            Command.Greet -> "Main theek hoon. Aap kya chahte hain?"
            Command.TellTime -> "Abhi ka time hai ${LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"))}."
            Command.ReadNotifications -> readNotificationsAloud()
            is Command.Unsupported -> "${command.feature}."
            is Command.Unknown ->
                "Ye command abhi samajh nahi aaya. Aap bol sakte hain: WhatsApp kholo, settings kholo, ya driving mode on karo."
        }
    }

    private suspend fun openApp(name: String): String {
        val app = withContext(Dispatchers.IO) { apps.findByName(name) }
            ?: return "$name naam ka app installed nahi mila."
        return if (apps.launch(app.packageName)) {
            "${app.label} khol raha hoon."
        } else {
            "${app.label} abhi open nahi ho paya."
        }
    }

    private fun launchSystemSettings(): Boolean {
        val intent = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            appContext.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }

    private suspend fun setModeFromVoice(mode: ModeId, enabled: Boolean): String {
        val current = store.settings.first().activeMode
        return if (enabled) {
            store.setActiveMode(mode)
            "${mode.label} on ho gaya."
        } else if (current == mode) {
            store.setActiveMode(null)
            "${mode.label} band ho gaya."
        } else {
            "${mode.label} pehle se band hai."
        }
    }

    private suspend fun readNotificationsAloud(): String {
        val s = store.settings.first()
        if (!hasNotificationAccess()) {
            return "Notification access on nahi hai. Permission Center se enable karein."
        }
        if (!s.readNotifications) {
            return "Notification reading band hai. Settings me on karein."
        }
        val items = NotificationBus.feed.value.take(3)
        if (items.isEmpty()) return "Abhi koi naya notification nahi hai."
        return items.joinToString(" ") { item ->
            if (item.title.isEmpty()) "${item.appLabel} se notification." else "${item.appLabel}: ${item.title}. ${item.text}"
        }
    }

    // ---------- Chat log ----------

    private fun addLog(fromUser: Boolean, text: String) {
        val entry = LogEntry(nextLogId++, fromUser, text, System.currentTimeMillis())
        _log.value = (_log.value + entry).takeLast(MAX_LOG)
    }

    fun clearConversation() {
        _log.value = emptyList()
    }

    /** Clears local conversation and notification history. Settings are kept. */
    fun clearLocalActivity() {
        _log.value = emptyList()
        NotificationBus.clear()
    }

    // ---------- Apps ----------

    fun refreshApps() {
        viewModelScope.launch {
            _installedApps.value = withContext(Dispatchers.IO) { apps.launchableApps() }
        }
    }

    fun launchPackage(packageName: String): Boolean = apps.launch(packageName)

    fun toggleFavorite(packageName: String) {
        viewModelScope.launch { store.toggleFavorite(packageName) }
    }

    // ---------- Settings writes (each one is persisted and read back by the flow) ----------

    fun setLanguage(tag: String) = viewModelScope.launch { store.put(SettingsStore.Keys.LANGUAGE, tag) }
    fun setSpeechRate(value: Float) = viewModelScope.launch { store.put(SettingsStore.Keys.SPEECH_RATE, value) }
    fun setPitch(value: Float) = viewModelScope.launch { store.put(SettingsStore.Keys.PITCH, value) }

    fun setFlag(key: Preferences.Key<Boolean>, value: Boolean) =
        viewModelScope.launch { store.put(key, value) }

    fun setMode(mode: ModeId, enabled: Boolean) {
        viewModelScope.launch {
            val current = store.settings.first().activeMode
            when {
                enabled -> store.setActiveMode(mode)
                current == mode -> store.setActiveMode(null)
            }
        }
    }

    override fun onCleared() {
        speechInput.stop()
        speaker.shutdown()
        NotificationBus.speaker = null
        super.onCleared()
    }

    companion object {
        private const val MAX_LOG = 100
    }
}
