package com.fable.messenger

import android.os.Build
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sun.jna.Pointer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

internal data class Chat(
    val id: Long,
    val title: String,
    val preview: String = "",
    val time: String = "",
    val unread: Int = 0,
    val isGroup: Boolean = false,
)

internal data class Message(
    val id: Long,
    val chatId: Long,
    val text: String,
    val outgoing: Boolean,
    val time: String,
)

internal data class MessengerState(
    val authStep: String = "starting",
    val authPrompt: String = "Connecting securely…",
    val chats: List<Chat> = emptyList(),
    val selectedChat: Chat? = null,
    val messages: List<Message> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val ready: Boolean = false,
)

internal class MessengerViewModel(application: Application) : AndroidViewModel(application) {
    private var client: Pointer? = null
    private var parametersSent = false
    private var chatsRequested = false
    private var messageRequestId = 0
    private val chatMap = linkedMapOf<Long, Chat>()
    private val chatTimes = mutableMapOf<Long, Long>()
    private val messageMap = linkedMapOf<Pair<Long, Long>, Message>()

    val state = kotlinx.coroutines.flow.MutableStateFlow(MessengerState())

    init {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    if (BuildConfig.TDLIB_API_ID <= 0 || BuildConfig.TDLIB_API_HASH.isBlank()) {
                        error("Set tdlibApiId and tdlibApiHash in ~/.gradle/gradle.properties to connect.")
                    }
                    client = TdJson.td_json_client_create()
                    val directory = File(getApplicationFilesDir(), "tdlib")
                    File(directory, "files").mkdirs()
                    while (isActive) {
                        val response = TdJson.td_json_client_receive(client!!, 1.0)
                        if (!response.isNullOrBlank()) {
                            processUpdate(JSONObject(response))
                        }
                    }
                }
            }.onFailure { failure ->
                state.value = state.value.copy(
                    loading = false,
                    error = failure.message ?: "Could not start TDLib.",
                )
            }
        }
    }

    private fun getApplicationFilesDir(): File = getApplication<Application>().filesDir

    fun submitAuth(value: String) {
        val request = when (state.value.authStep) {
            "phone" -> JSONObject().put("@type", "setAuthenticationPhoneNumber")
                .put("phone_number", value.trim())
            "code" -> JSONObject().put("@type", "checkAuthenticationCode")
                .put("code", value.trim())
            "password" -> JSONObject().put("@type", "checkAuthenticationPassword")
                .put("password", value)
            "email" -> JSONObject().put("@type", "setAuthenticationEmailAddress")
                .put("email_address", value.trim())
            "email_code" -> JSONObject().put("@type", "checkAuthenticationEmailCode")
                .put("code", JSONObject().put("@type", "emailAddressAuthenticationCode").put("code", value.trim()))
            else -> return
        }
        send(request)
    }

    fun openChat(chat: Chat) {
        state.value = state.value.copy(selectedChat = chat, messages = emptyList(), error = null)
        send(JSONObject().put("@type", "openChat").put("chat_id", chat.id))
        val requestId = ++messageRequestId
        send(JSONObject().put("@type", "getChatHistory")
            .put("@extra", "history:$requestId")
            .put("chat_id", chat.id)
            .put("from_message_id", 0)
            .put("offset", 0)
            .put("limit", 50)
            .put("only_local", false))
    }

    fun closeChat() {
        state.value.selectedChat?.let {
            send(JSONObject().put("@type", "closeChat").put("chat_id", it.id))
        }
        state.value = state.value.copy(selectedChat = null, messages = emptyList())
    }

    fun sendMessage(text: String) {
        val chat = state.value.selectedChat ?: return
        if (text.isBlank()) return
        val content = JSONObject().put("@type", "inputMessageText")
            .put("text", JSONObject().put("@type", "formattedText").put("text", text.trim()))
        send(JSONObject().put("@type", "sendMessage")
            .put("chat_id", chat.id)
            .put("input_message_content", content))
    }

    private fun send(request: JSONObject) {
        val activeClient = client
        if (activeClient == null) {
            state.value = state.value.copy(error = "TDLib is not connected yet.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                TdJson.td_json_client_send(activeClient, request.toString())
            } catch (failure: Exception) {
                state.value = state.value.copy(error = failure.message ?: "TDLib request failed.")
            }
        }
    }

    private fun processUpdate(update: JSONObject) {
        val type = update.optString("@type")
        when (type) {
            "updateAuthorizationState" -> handleAuthorization(update.optJSONObject("authorization_state"))
            "updateNewChat", "updateChatTitle", "updateChatLastMessage", "updateChatUnreadMessageCount" ->
                updateChat(update.optJSONObject("chat"))
            "updateNewMessage" -> updateMessage(update.optJSONObject("message"))
            "messages" -> {
                val messages = update.optJSONArray("messages") ?: JSONArray()
                for (index in 0 until messages.length()) updateMessage(messages.optJSONObject(index))
            }
            "error" -> state.value = state.value.copy(
                error = update.optString("message", "The request could not be completed."),
                loading = false,
            )
        }
    }

    private fun handleAuthorization(auth: JSONObject?) {
        val authType = auth?.optString("@type") ?: return
        when (authType) {
            "authorizationStateWaitTdlibParameters" -> if (!parametersSent) {
                parametersSent = true
                val directory = File(getApplicationFilesDir(), "tdlib").absolutePath
                send(JSONObject().put("@type", "setTdlibParameters")
                    .put("database_directory", directory)
                    .put("files_directory", "$directory/files")
                    .put("use_message_database", true)
                    .put("use_secret_chats", false)
                    .put("api_id", BuildConfig.TDLIB_API_ID)
                    .put("api_hash", BuildConfig.TDLIB_API_HASH)
                    .put("system_language_code", "en")
                    .put("device_model", Build.MODEL)
                    .put("system_version", Build.VERSION.RELEASE ?: "Android")
                    .put("application_version", BuildConfig.VERSION_NAME)
                    .put("enable_storage_optimizer", true))
            }
            "authorizationStateWaitEncryptionKey" ->
                send(JSONObject().put("@type", "checkDatabaseEncryptionKey").put("encryption_key", ""))
            "authorizationStateWaitPhoneNumber" -> authPrompt("phone", "Enter your phone number")
            "authorizationStateWaitCode" -> authPrompt("code", "Enter the Telegram login code")
            "authorizationStateWaitPassword" -> authPrompt(
                "password",
                auth?.optString("password_hint")
                    ?.takeIf { it.isNotBlank() }?.let { "Two-step verification password · hint: $it" }
                    ?: "Enter your two-step verification password",
            )
            "authorizationStateWaitEmailAddress" -> authPrompt("email", "Enter your email address")
            "authorizationStateWaitEmailCode" -> authPrompt("email_code", "Enter the email verification code")
            "authorizationStateReady" -> {
                state.value = state.value.copy(ready = true, loading = false, error = null)
                if (!chatsRequested) {
                    chatsRequested = true
                    send(JSONObject().put("@type", "loadChats")
                        .put("chat_list", JSONObject().put("@type", "chatListMain"))
                        .put("limit", 50))
                }
            }
            "authorizationStateLoggingOut", "authorizationStateClosing" ->
                state.value = state.value.copy(loading = true, authPrompt = "Signing in…")
            "authorizationStateClosed" -> state.value = state.value.copy(
                ready = false, loading = false, authStep = "phone",
                authPrompt = "Session ended. Enter your phone number to sign in again.",
            )
        }
    }

    private fun authPrompt(step: String, prompt: String) {
        state.value = state.value.copy(authStep = step, authPrompt = prompt, loading = false, error = null)
    }

    private fun updateChat(chatJson: JSONObject?) {
        if (chatJson == null || !chatJson.has("id")) return
        val id = chatJson.optLong("id")
        val existing = chatMap[id]
        val lastMessage = chatJson.optJSONObject("last_message")
        val preview = lastMessage?.optJSONObject("content")?.let(::messageText).orEmpty()
        val updated = Chat(
            id = id,
            title = chatJson.optString("title", existing?.title ?: "Chat"),
            preview = preview.ifBlank { existing?.preview.orEmpty() },
            time = lastMessage?.optLong("date")?.let(::formatTime).orEmpty().ifBlank { existing?.time.orEmpty() },
            unread = chatJson.optInt("unread_count", existing?.unread ?: 0),
            isGroup = chatJson.optJSONObject("type")?.optString("@type")
                ?.let { it == "chatTypeBasicGroup" || it == "chatTypeSupergroup" }
                ?: existing?.isGroup
                ?: false,
        )
        chatMap[id] = updated
        lastMessage?.optLong("date")?.let { chatTimes[id] = it }
        state.value = state.value.copy(
            chats = chatMap.values.sortedByDescending { chatTimes[it.id] ?: 0L },
            selectedChat = state.value.selectedChat?.let { if (it.id == id) updated else it },
        )
    }

    private fun updateMessage(message: JSONObject?) {
        if (message == null) return
        val chatId = message.optLong("chat_id")
        val outgoing = message.optBoolean("is_outgoing")
        val id = message.optLong("id")
        val text = message.optJSONObject("content")?.let(::messageText).orEmpty()
        val displayText = if (text.isBlank()) "Message" else text
        messageMap[chatId to id] = Message(
            id = id,
            chatId = chatId,
            text = displayText,
            outgoing = outgoing,
            time = formatTime(message.optLong("date")),
        )
        val chat = chatMap[chatId]
        if (chat != null) {
            chatMap[chatId] = chat.copy(preview = displayText, time = formatTime(message.optLong("date")))
            chatTimes[chatId] = message.optLong("date")
        }
        if (state.value.selectedChat?.id == chatId) {
            state.value = state.value.copy(
                messages = messageMap.values.filter { it.chatId == chatId }.sortedBy { it.id },
                chats = chatMap.values.sortedByDescending { chatTimes[it.id] ?: 0L },
                error = null,
            )
        }
    }

    private fun messageText(content: JSONObject): String {
        return when (content.optString("@type")) {
            "messageText" -> content.optJSONObject("text")?.optString("text").orEmpty()
            "messagePhoto" -> "📷 Photo"
            "messageVideo" -> "▶ Video"
            "messageDocument" -> "📎 ${content.optJSONObject("document")?.optString("file_name").orEmpty()}"
            else -> ""
        }
    }

    private fun formatTime(timestamp: Long): String {
        if (timestamp <= 0) return ""
        val formatter = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
        return formatter.format(java.util.Date(timestamp * 1000))
    }

    override fun onCleared() {
        client?.let { activeClient ->
            Thread {
                runCatching { TdJson.td_json_client_destroy(activeClient) }
            }.start()
        }
    }
}
