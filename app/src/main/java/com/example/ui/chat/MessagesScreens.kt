package com.example.ui.chat

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ImageUploadValidator
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.Listing
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MechImage
import com.example.ui.components.SafetyReminderCard
import com.example.ui.components.formatInr
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.VerifiedGreen
import com.example.ui.theme.VerifiedGreenContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ConversationListScreen(
    currentUserId: String,
    conversations: List<Conversation>,
    onOpenConversation: (Conversation) -> Unit,
    modifier: Modifier = Modifier
) {
    if (conversations.isEmpty()) {
        EmptyStatePanel(
            icon = Icons.Filled.Forum,
            title = "No mechanic chats yet",
            subtitle = "Tap 'Chat with Seller' on any mobile part listing or reply to a 'Need a Part' request to start negotiating directly.",
            modifier = modifier.fillMaxSize()
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Direct Mechanic Chats",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Conversations are private to buyer & seller only. Phone numbers stay hidden.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(conversations, key = { it.id }) { conv ->
            val isBuyer = conv.buyerId == currentUserId
            val otherName = if (isBuyer) conv.sellerName else conv.buyerName
            val unread = if (isBuyer) conv.unreadByBuyer else conv.unreadBySeller

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("conversation_card_${conv.id}")
                    .clickable { onOpenConversation(conv) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = NavyDeep,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = otherName.take(1).uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = SafetyOrange,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = otherName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (unread > 0) {
                                Badge(containerColor = SafetyOrange) {
                                    Text(unread.toString(), color = Color.White)
                                }
                            }
                        }
                        if (!conv.listingTitle.isNullOrBlank()) {
                            Text(
                                text = "${conv.listingTitle}${conv.listingPriceInr?.let { " • ${formatInr(it)}" } ?: ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SafetyOrange,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (conv.blockedByUid.isNotBlank()) "Chat blocked" else conv.lastMessageText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatThreadScreen(
    currentUserId: String,
    conversation: Conversation,
    messages: List<ChatMessage>,
    myActiveListings: List<Listing>,
    onBack: () -> Unit,
    onMarkRead: () -> Unit,
    onSendMessage: (text: String, imageData: String?, sharedListing: Listing?) -> Unit,
    onConfirmDeal: () -> Unit,
    onSubmitReview: (rating: Int, comment: String) -> Unit,
    onBlockToggle: (otherUid: String, block: Boolean) -> Unit,
    onReportUser: (otherUid: String, reason: String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isBuyer = conversation.buyerId == currentUserId
    val otherUid = if (isBuyer) conversation.sellerId else conversation.buyerId
    val otherName = if (isBuyer) conversation.sellerName else conversation.buyerName
    val iConfirmed = if (isBuyer) conversation.buyerConfirmedDeal else conversation.sellerConfirmedDeal
    val isBlocked = conversation.blockedByUid.isNotBlank()
    val blockedByMe = conversation.blockedByUid == currentUserId

    var inputText by remember { mutableStateOf("") }
    var showSharePartDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var rating by remember { mutableIntStateOf(5) }
    var reviewComment by remember { mutableStateOf("") }
    var reportNote by remember { mutableStateOf("") }
    var imageError by remember { mutableStateOf<String?>(null) }

    val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    LaunchedEffect(messages.size) {
        onMarkRead()
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                imageError = null
                val res = withContext(Dispatchers.IO) {
                    ImageUploadValidator.validateAndCompressToDataUri(context, uri)
                }
                res.onSuccess { encoded ->
                    onSendMessage(inputText.trim(), encoded, null)
                    inputText = ""
                }.onFailure { err ->
                    imageError = err.localizedMessage
                }
            }
        }
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(otherName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (!conversation.listingTitle.isNullOrBlank()) {
                            Text(
                                text = conversation.listingTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = SafetyOrange,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onBlockToggle(otherUid, !blockedByMe) },
                        modifier = Modifier.testTag("chat_block_button")
                    ) {
                        Icon(
                            Icons.Filled.Block,
                            contentDescription = if (blockedByMe) "Unblock user" else "Block user",
                            tint = if (isBlocked) SafetyOrange else Color.White
                        )
                    }
                    IconButton(
                        onClick = { showReportDialog = true },
                        modifier = Modifier.testTag("chat_report_button")
                    ) {
                        Icon(Icons.Filled.Flag, contentDescription = "Report user", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NavyDeep,
                    titleContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Deal Confirmation & Review Strip (strictly offline transaction confirmation)
            Surface(
                color = if (conversation.dealConfirmed) VerifiedGreenContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Filled.Handshake,
                            contentDescription = null,
                            tint = if (conversation.dealConfirmed) VerifiedGreen else NavyPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when {
                                conversation.dealConfirmed -> "Offline deal confirmed by both parties!"
                                iConfirmed -> "You confirmed. Waiting for $otherName to confirm."
                                else -> "Met & settled directly? Confirm deal to unlock reviews."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    when {
                        conversation.dealConfirmed -> {
                            Button(
                                onClick = { showReviewDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = VerifiedGreen),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Rate", color = Color.White)
                            }
                        }
                        !iConfirmed -> {
                            OutlinedButton(
                                onClick = onConfirmDeal,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Confirm Deal")
                            }
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    SafetyReminderCard()
                }
                items(messages, key = { it.id }) { msg ->
                    val isMine = msg.senderId == currentUserId
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 14.dp,
                                topEnd = 14.dp,
                                bottomStart = if (isMine) 14.dp else 4.dp,
                                bottomEnd = if (isMine) 4.dp else 14.dp
                            ),
                            color = if (isMine) NavyPrimary else MaterialTheme.colorScheme.surface,
                            border = if (isMine) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                            modifier = Modifier.widthIn(max = 285.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!msg.sharedListingTitle.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = SafetyOrange.copy(alpha = 0.16f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Filled.Inventory2, contentDescription = null, tint = SafetyOrange, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = "Part: ${msg.sharedListingTitle}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isMine) Color.White else NavyDeep
                                            )
                                        }
                                    }
                                }
                                if (!msg.imageData.isNullOrBlank()) {
                                    MechImage(
                                        source = msg.imageData,
                                        contentDescription = "Shared photo",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(160.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                                if (msg.text.isNotBlank()) {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Row(
                                    modifier = Modifier.align(Alignment.End),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val timeStr = msg.createdAt?.toDate()?.let { timeFormat.format(it) } ?: "Sending"
                                    Text(
                                        text = timeStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isMine) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (isMine) {
                                        Icon(
                                            imageVector = if (msg.readByReceiver) Icons.Filled.DoneAll else Icons.Filled.Check,
                                            contentDescription = if (msg.readByReceiver) "Read" else "Sent",
                                            tint = if (msg.readByReceiver) SafetyOrange else Color.White.copy(alpha = 0.7f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!imageError.isNullOrBlank()) {
                Text(
                    text = imageError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }

            if (isBlocked) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (blockedByMe) "You blocked this conversation. Tap the block icon above to unblock."
                        else "This conversation has been blocked.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("chat_attach_photo_button")
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = "Send photo", tint = NavyPrimary)
                    }
                    IconButton(
                        onClick = { showSharePartDialog = true },
                        modifier = Modifier.testTag("chat_share_part_button")
                    ) {
                        Icon(Icons.Filled.AttachFile, contentDescription = "Share part listing", tint = NavyPrimary)
                    }
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Negotiate price or arrange pickup...") },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )
                    IconButton(
                        onClick = {
                            if (inputText.isNotBlank()) {
                                val textToSend = inputText.trim()
                                inputText = ""
                                onSendMessage(textToSend, null, null)
                            }
                        },
                        modifier = Modifier.testTag("chat_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = SafetyOrange)
                    }
                }
            }
        }
    }

    if (showSharePartDialog) {
        AlertDialog(
            onDismissRequest = { showSharePartDialog = false },
            title = { Text("Share One of Your Parts") },
            text = {
                if (myActiveListings.isEmpty()) {
                    Text("You don't have any active part listings yet.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(myActiveListings) { l ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSendMessage("Sharing my listing: ${l.title} (${formatInr(l.priceInr)})", null, l)
                                        showSharePartDialog = false
                                    }
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Text(l.title, style = MaterialTheme.typography.titleSmall)
                                    Text("${l.brand} ${l.phoneModel} • ${formatInr(l.priceInr)}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSharePartDialog = false }) { Text("Close") } }
        )
    }

    if (showReviewDialog) {
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text("Review $otherName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (star in 1..5) {
                            IconButton(onClick = { rating = star }) {
                                Icon(
                                    Icons.Filled.Star,
                                    contentDescription = "$star stars",
                                    tint = if (star <= rating) SafetyOrange else MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = reviewComment,
                        onValueChange = { reviewComment = it },
                        label = { Text("Share how the part quality & deal went") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange),
                    onClick = {
                        if (reviewComment.trim().length >= 2) {
                            onSubmitReview(rating, reviewComment.trim())
                            showReviewDialog = false
                            reviewComment = ""
                        }
                    }
                ) {
                    Text("Submit Review", color = Color.White)
                }
            },
            dismissButton = { TextButton(onClick = { showReviewDialog = false }) { Text("Cancel") } }
        )
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report $otherName") },
            text = {
                OutlinedTextField(
                    value = reportNote,
                    onValueChange = { reportNote = it },
                    label = { Text("Describe spam, scam, or abuse") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onReportUser(otherUid, reportNote.ifBlank { "Abusive or suspicious behavior in chat" })
                        showReportDialog = false
                        reportNote = ""
                    }
                ) {
                    Text("Submit Report", color = Color.White)
                }
            },
            dismissButton = { TextButton(onClick = { showReportDialog = false }) { Text("Cancel") } }
        )
    }
}
