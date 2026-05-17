package com.example.nexara

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nexara.ui.theme.NexaraTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NexaraTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    NexaraInterface()
                }
            }
        }
    }
}

enum class MessageType {
    TEXT, TRANSACTION, SYSTEM, CODE
}

data class Message(
    val text: String,
    val isUser: Boolean,
    val type: MessageType = MessageType.TEXT,
    val metadata: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NexaraInterface() {
    var inputText by remember { mutableStateOf("") }
    val messages = remember { mutableStateListOf<Message>() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var thinkingPhase by remember { mutableStateOf<String?>(null) }
    var isTyping by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    // Initial greeting from Warehouse node
    LaunchedEffect(Unit) {
        if (messages.isEmpty()) {
            delay(500)
            messages.add(Message("Nexara Warehouse Link Established. Node active. Standing by for instructions.", false, MessageType.SYSTEM))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f)
                    )
                )
            )
    ) {
        // Advanced Dynamic Header
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(contentAlignment = Alignment.Center) {
                        if (thinkingPhase != null) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .scale(pulseScale)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), CircleShape)
                            )
                        }
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (thinkingPhase != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            "Nexara Warehouse",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        )
                        Text(
                            if (thinkingPhase != null) thinkingPhase!! else "Secure Link: Active",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (thinkingPhase != null) MaterialTheme.colorScheme.primary else Color.Gray
                        )
                    }
                }
            },
            actions = {
                IconButton(onClick = { /* History */ }) {
                    Icon(Icons.Default.History, contentDescription = "History")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        // Chat Area
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(messages) { message ->
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn() + expandVertically()
                ) {
                    ChatBubble(message)
                }
            }
            if (isTyping) {
                item {
                    TypingIndicator()
                }
            }
        }

        // Input Terminal with "Glassmorphism" effect
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .clip(RoundedCornerShape(24.dp)),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            tonalElevation = 8.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { /* Warehouse browse */ }) {
                    Icon(Icons.Default.Storage, contentDescription = "Warehouse", tint = MaterialTheme.colorScheme.primary)
                }
                
                TextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Command Warehouse...", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    colors = TextFieldDefaults.textFieldColors(
                        containerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )

                IconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            val userMsg = inputText
                            messages.add(Message(userMsg, true))
                            inputText = ""
                            isTyping = true
                            scope.launch {
                                listState.animateScrollToItem(messages.size - 1)
                                simulateWarehouseResponse(userMsg, messages) { phase ->
                                    thinkingPhase = phase
                                }
                                thinkingPhase = null
                                isTyping = false
                                listState.animateScrollToItem(messages.size - 1)
                            }
                        }
                    },
                    enabled = inputText.isNotBlank()
                ) {
                    Icon(
                        Icons.Default.ArrowUpward,
                        contentDescription = "Execute",
                        tint = if (inputText.isNotBlank()) MaterialTheme.colorScheme.primary else Color.Gray
                    )
                }
            }
        }
    }
}

suspend fun simulateWarehouseResponse(
    query: String,
    messages: SnapshotStateList<Message>,
    onPhaseChange: (String) -> Unit
) {
    if (query.lowercase().contains("pay to warehouse")) {
        val target = if (query.contains("http")) {
            query.substringAfter("warehouse").trim()
        } else {
            "https://github.com/farisxboujddain-cmyk/android.chat"
        }
        
        onPhaseChange("Authorizing Transaction...")
        delay(1000)
        onPhaseChange("Linking Warehouse Node...")
        delay(1200)
        onPhaseChange("Finalizing Payment...")
        delay(800)
        
        messages.add(
            Message(
                text = "Secure payment authorized to Warehouse node.\nSource: Nexara Protocol\nTarget Repository: $target\n\nTransaction ID: 0x${UUID.randomUUID().toString().replace("-", "").take(12).uppercase()}\nStatus: ASSETS SYNCHRONIZED",
                isUser = false,
                type = MessageType.TRANSACTION
            )
        )
        return
    }

    onPhaseChange("Analyzing Assets...")
    delay(800)

    val response = when {
        query.contains("hello", ignoreCase = true) -> "Greetings! Warehouse node is operational. Systems optimal."
        query.contains("who are you", ignoreCase = true) -> "I am Nexara, the Warehouse Intelligence core. I manage secure human-AI interactions."
        query.contains("code", ignoreCase = true) -> 
            "Retrieving implementation pattern from warehouse:\n```kotlin\nfun warehouseSync() {\n    println(\"Syncing with Nexara...\")\n}```"
        else -> "Warehouse query processed. Synthesis complete for: '$query'."
    }
    
    // Simulate streaming text
    val parts = response.split("```")
    for (i in parts.indices) {
        val isCode = i % 2 != 0
        var currentText = ""
        val msgIndex = messages.size
        messages.add(Message("", false, if (isCode) MessageType.CODE else MessageType.TEXT))
        
        val content = parts[i].trim()
        val segments = if (isCode) listOf(content) else content.split(" ")
        
        segments.forEach { segment ->
            currentText += if (isCode) segment else "$segment "
            messages[msgIndex] = messages[msgIndex].copy(text = currentText.trim())
            delay(if (isCode) 10 else 60)
        }
    }
}

@Composable
fun ChatBubble(message: Message) {
    val alignment = if (message.isUser) Alignment.End else Alignment.Start
    val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())
    val timeString = timeFormatter.format(Date(message.timestamp))

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        if (!message.isUser) {
            Text(
                when(message.type) {
                    MessageType.TRANSACTION -> "WAREHOUSE // TRANSACTION"
                    MessageType.SYSTEM -> "WAREHOUSE // SYSTEM"
                    else -> "NEXARA // CORE"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (message.type == MessageType.TRANSACTION) Color.Cyan else MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
            )
        }

        if (message.type == MessageType.TRANSACTION) {
            TransactionCard(message, timeString)
        } else {
            Surface(
                color = if (message.isUser) MaterialTheme.colorScheme.primary else if (message.type == MessageType.CODE) Color(0xFF121212) else MaterialTheme.colorScheme.secondaryContainer,
                shape = if (message.type == MessageType.CODE) RoundedCornerShape(12.dp) else RoundedCornerShape(
                    topStart = 20.dp,
                    topEnd = 20.dp,
                    bottomStart = if (message.isUser) 20.dp else 4.dp,
                    bottomEnd = if (message.isUser) 4.dp else 20.dp
                ),
                tonalElevation = if (message.isUser) 0.dp else 2.dp,
                modifier = if (message.type == MessageType.CODE) Modifier.fillMaxWidth().border(1.dp, Color.DarkGray, RoundedCornerShape(12.dp)) else Modifier
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = message.text,
                        color = if (message.isUser) MaterialTheme.colorScheme.onPrimary else if (message.type == MessageType.CODE) Color(0xFF00FF41) else MaterialTheme.colorScheme.onSecondaryContainer,
                        fontSize = if (message.type == MessageType.CODE) 14.sp else 16.sp,
                        fontFamily = if (message.type == MessageType.CODE) FontFamily.Monospace else FontFamily.Default,
                        lineHeight = 22.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = timeString,
                        style = MaterialTheme.typography.labelSmall,
                        color = (if (message.isUser) MaterialTheme.colorScheme.onPrimary else Color.Gray).copy(alpha = 0.7f),
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }
}

@Composable
fun TransactionCard(message: Message, timeString: String) {
    Surface(
        color = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth(0.85f)
            .border(1.dp, Color.Cyan.copy(alpha = 0.3f), RoundedCornerShape(20.dp)),
        tonalElevation = 8.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Verified, contentDescription = null, tint = Color.Cyan, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sync Successful", style = MaterialTheme.typography.titleMedium, color = Color.White)
            }
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color.DarkGray)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = message.text,
                color = Color.White.copy(alpha = 0.9f),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Repo Status", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                Text("SECURED", color = Color.Green, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = timeString,
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

@Composable
fun TypingIndicator() {
    Row(
        modifier = Modifier
            .padding(8.dp)
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        repeat(3) { index ->
            val infiniteTransition = rememberInfiniteTransition(label = "dots")
            val alpha by infiniteTransition.animateFloat(
                initialValue = 0.2f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600, delayMillis = index * 200),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dotAlpha"
            )
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha))
            )
        }
    }
}
