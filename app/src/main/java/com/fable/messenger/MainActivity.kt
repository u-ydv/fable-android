package com.fable.messenger

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

private val Ink = Color(0xFF20243A)
private val Muted = Color(0xFF898DA0)
private val Violet = Color(0xFF7165E3)
private val Pale = Color(0xFFF7F7FB)
private val Mint = Color(0xFF56C7AC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(247, 247, 251)
        window.navigationBarColor = android.graphics.Color.rgb(247, 247, 251)
        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        setContent {
            MaterialTheme(
                colorScheme = MaterialTheme.colorScheme.copy(
                    primary = Violet,
                    onPrimary = Color.White,
                    background = Pale,
                    surface = Color.White,
                    onSurface = Ink,
                ),
            ) {
                Surface(Modifier.fillMaxSize(), color = Pale) {
                    FableApp()
                }
            }
        }
    }
}
@Composable
private fun FableApp(model: MessengerViewModel = viewModel()) {
    val state by model.state.collectAsState()
    val selected = state.selectedChat
    BackHandler(enabled = selected != null) { model.closeChat() }

    when {
        state.ready && selected != null -> ConversationScreen(
            chat = selected,
            messages = state.messages,
            error = state.error,
            onBack = model::closeChat,
            onSend = model::sendMessage,
        )
        state.ready -> ChatsScreen(
            chats = state.chats,
            onChatClick = model::openChat,
        )
        else -> LoginScreen(
            step = state.authStep,
            prompt = state.authPrompt,
            loading = state.loading,
            error = state.error,
            onSubmit = model::submitAuth,
        )
    }
}

@Composable
private fun LoginScreen(
    step: String,
    prompt: String,
    loading: Boolean,
    error: String?,
    onSubmit: (String) -> Unit,
) {
    val configured = BuildConfig.TDLIB_API_ID > 0 && BuildConfig.TDLIB_API_HASH.isNotBlank()
    var value by rememberSaveable(step) { mutableStateOf("") }
    var showSetup by remember { mutableStateOf(false) }
    val isSetupError = error?.startsWith("Set tdlibApiId") == true
    val title = when (step) {
        "code" -> "Check your messages"
        "password" -> "Welcome back"
        "email" -> "Add your email"
        "email_code" -> "Check your email"
        else -> "Your chats,\nyour way."
    }

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFFF0EEFF), Pale, Pale)),
        ),
    ) {
        Column(
            Modifier.fillMaxSize().imePadding().padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(0.7f))
            Box(
                Modifier.size(82.dp).clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(Violet, Color(0xFF978CF5)))),
                contentAlignment = Alignment.Center,
            ) {
                Text("f", color = Color.White, fontSize = 50.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(24.dp))
            Text(title, color = Ink, fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text(
                if (!configured) "A calmer space for the conversations that matter."
                else prompt,
                color = Muted, fontSize = 15.sp,
            )
            Spacer(Modifier.height(30.dp))

            if (!configured || isSetupError) {
                Surface(
                    Modifier.fillMaxWidth().clickable { showSetup = true },
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text("One quick setup", color = Ink, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(5.dp))
                        Text(
                            "Add your Telegram API credentials to connect.",
                            color = Muted, fontSize = 14.sp,
                        )
                        Spacer(Modifier.height(14.dp))
                        Text("HOW TO SET UP  →", color = Violet, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            } else if (loading && step == "starting") {
                CircularProgressIndicator(color = Violet)
            } else {
                val password = step == "password"
                val keyboardType = when (step) {
                    "phone" -> KeyboardType.Phone
                    "email" -> KeyboardType.Email
                    "code", "email_code" -> KeyboardType.Number
                    else -> KeyboardType.Password
                }
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(when (step) {
                        "phone" -> "Phone number"
                        "code", "email_code" -> "Verification code"
                        "password" -> "Password"
                        "email" -> "Email address"
                        else -> "Phone number"
                    }) },
                    placeholder = { Text(when (step) {
                        "phone" -> "+1 555 123 4567"
                        "email" -> "you@example.com"
                        else -> null
                    } ?: "") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = keyboardType,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSubmit(value) }),
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { onSubmit(value) },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    enabled = value.isNotBlank() && !loading,
                ) {
                    if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Text(if (step == "phone") "Continue" else "Verify and continue", fontWeight = FontWeight.SemiBold)
                }
            }

            if (error != null && !isSetupError) {
                Spacer(Modifier.height(16.dp))
                Text(error, color = Color(0xFFB34354), fontSize = 14.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("PRIVATE BY DESIGN  ·  POWERED BY TDLib", color = Muted, fontSize = 10.sp, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showSetup) {
        AlertDialog(
            onDismissRequest = { showSetup = false },
            title = { Text("Connect your Telegram account") },
            text = {
                Text(
                    "Create an app at my.telegram.org, then add these lines to ~/.gradle/gradle.properties:\n\n" +
                        "tdlibApiId=YOUR_API_ID\ntdlibApiHash=YOUR_API_HASH\n\n" +
                        "Rebuild and reinstall Fable. Your login code and messages stay on this device.",
                    fontSize = 14.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = { showSetup = false }) { Text("Got it") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatsScreen(chats: List<Chat>, onChatClick: (Chat) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedTab by rememberSaveable { mutableStateOf("All") }
    Scaffold(
        containerColor = Pale,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Fable", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Text("Good conversations start here", fontSize = 12.sp, color = Muted)
                    }
                },
                actions = {
                    IconButton(onClick = {}) {
                        Icon(Icons.Default.Edit, contentDescription = "New message", tint = Violet)
                    }
                    IconButton(onClick = {}) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More options", tint = Ink)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Pale),
            )
        },
    ) { inset ->
        Column(Modifier.fillMaxSize().padding(inset)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                placeholder = { Text("Search messages", color = Muted) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = Muted) },
                singleLine = true,
                shape = RoundedCornerShape(15.dp),
            )
            Row(
                Modifier.padding(start = 20.dp, end = 20.dp, top = 7.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                listOf("All", "Personal", "Groups").forEach { label ->
                    val active = label == selectedTab
                    Surface(
                        modifier = Modifier.clip(CircleShape).clickable { selectedTab = label },
                        color = if (active) Ink else Color.White,
                        shape = CircleShape,
                    ) {
                        Text(
                            label, Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            color = if (active) Color.White else Muted, fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
            Divider(color = Color(0xFFEDEDF2))
            val visibleChats = chats.filter { chat ->
                val matchesFilter = selectedTab == "All" ||
                    (selectedTab == "Groups" && chat.isGroup) ||
                    (selectedTab == "Personal" && !chat.isGroup)
                matchesFilter &&
                    (chat.title.contains(query, ignoreCase = true) || chat.preview.contains(query, ignoreCase = true))
            }
            if (visibleChats.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("✦", color = Violet, fontSize = 36.sp)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (chats.isEmpty()) "Your inbox is a blank canvas" else "No chats match this filter",
                            color = Ink, fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            if (chats.isEmpty()) "Your Telegram chats will appear here." else "Try another search or category.",
                            color = Muted, fontSize = 14.sp,
                        )
                    }
                }
            } else {
                LazyColumn {
                    items(visibleChats, key = { it.id }) { chat ->
                        ChatRow(chat, onClick = { onChatClick(chat) })
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatRow(chat: Chat, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(chat.title, Modifier.size(54.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(chat.title, Modifier.weight(1f), color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(chat.time, color = Muted, fontSize = 11.sp)
            }
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(chat.preview.ifBlank { "Start a conversation" }, Modifier.weight(1f), color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (chat.unread > 0) {
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.clip(CircleShape).background(Mint).padding(horizontal = 7.dp, vertical = 3.dp)) {
                        Text(chat.unread.toString(), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConversationScreen(
    chat: Chat,
    messages: List<Message>,
    error: String?,
    onBack: () -> Unit,
    onSend: (String) -> Unit,
) {
    var draft by rememberSaveable(chat.id) { mutableStateOf("") }
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }
    Scaffold(
        containerColor = Color(0xFFF4F3F8),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(chat.title, Modifier.size(40.dp))
                        Spacer(Modifier.width(11.dp))
                        Column {
                            Text(chat.title, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Telegram chat", color = Muted, fontSize = 11.sp)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Ink)
                    }
                },
                actions = {
                    IconButton(onClick = {}) { Icon(Icons.Default.MoreVert, "More options", tint = Ink) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
            )
        },
        bottomBar = {
            Row(
                Modifier.fillMaxWidth().background(Color(0xFFF4F3F8)).imePadding()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Write a message…", color = Muted) },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        onSend(draft)
                        draft = ""
                    }),
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        onSend(draft)
                        draft = ""
                    },
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(Violet),
                    enabled = draft.isNotBlank(),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White)
                }
            }
        },
    ) { inset ->
        Column(Modifier.fillMaxSize().padding(inset)) {
            if (error != null) {
                Text(error, Modifier.fillMaxWidth().background(Color(0xFFFFE8E8)).padding(12.dp), color = Color(0xFF9E3343), fontSize = 13.sp)
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
                state = listState,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(messages, key = { it.id }) { message ->
                    MessageBubble(message)
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: Message) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.outgoing) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            Modifier.clip(
                RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = if (message.outgoing) 18.dp else 5.dp,
                    bottomEnd = if (message.outgoing) 5.dp else 18.dp,
                ),
            ).background(if (message.outgoing) Color(0xFFE8E5FF) else Color.White)
                .padding(start = 14.dp, end = 12.dp, top = 9.dp, bottom = 7.dp)
                .fillMaxWidth(0.82f),
        ) {
            Text(message.text, color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
            Spacer(Modifier.height(3.dp))
            Row(Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                Text(message.time, color = Muted, fontSize = 10.sp)
                if (message.outgoing) {
                    Spacer(Modifier.width(3.dp))
                    Icon(Icons.Default.DoneAll, null, modifier = Modifier.size(14.dp), tint = Violet)
                }
            }
        }
    }
}

@Composable
private fun Avatar(title: String, modifier: Modifier = Modifier) {
    val colors = listOf(
        Color(0xFFE5E1FF), Color(0xFFFFE7DB), Color(0xFFDDF5ED),
        Color(0xFFFFE5EF), Color(0xFFE0EEFF), Color(0xFFFFF0D8),
    )
    val color = colors[(title.hashCode().toUInt().toLong() % colors.size).toInt()]
    Box(modifier.clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
        Text(
            title.firstOrNull()?.uppercase() ?: "•",
            color = Ink, fontSize = 19.sp, fontWeight = FontWeight.SemiBold,
        )
    }
}
