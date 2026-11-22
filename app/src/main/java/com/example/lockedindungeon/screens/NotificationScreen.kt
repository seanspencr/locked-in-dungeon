package com.example.lockedindungeon.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lockedindungeon.components.TitleBar
import com.example.lockedindungeon.data.local.entities.Notification
import com.example.lockedindungeon.data.local.entities.NotificationType
import com.example.lockedindungeon.viewmodels.NotificationViewModel
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun NotificationScreen(
    viewModel : NotificationViewModel = hiltViewModel(),
    onNavigateBack : () -> Unit = {}
) {
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.markAllAsRead()
    }

    Column(Modifier.fillMaxSize()) {
        TitleBar(
            text = "Notifications",
            actionLeft = {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        Icons.Default.ChevronLeft,
                        contentDescription = "Back"
                    )
                }
            }
        )

        if (notifications.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No notifications yet",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(notifications, key = { it.id }) { notification ->
                    NotificationCard(notification = notification)
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
fun NotificationCard(notification : Notification) {
    val brag = if (notification.type == NotificationType.BRAG) parseBrag(notification.payloadJson) else null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = when (notification.type) {
                NotificationType.FOLLOW -> Icons.Default.Person
                NotificationType.BRAG -> Icons.Default.EmojiEvents
            },
            contentDescription = notification.type.name,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(28.dp)
        )

        Column(Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    // a brag's raw fcm title is backend noise, the card shows a fixed heading
                    text = notification.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (notification.isRead) FontWeight.Normal else FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                if (!notification.isRead) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                    )
                }
            }

            if (brag == null) {
                if (notification.body.isNotBlank()) {
                    Text(
                        text = notification.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                BragDetails(brag)
            }

            Text(
                text = formatTimestamp(notification.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BragDetails(brag : BragView) {
    brag.message?.let {
        Text(
            text = "\"$it\"",
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = FontStyle.Italic,
            color = MaterialTheme.colorScheme.onSurface
        )
    }

    brag.summaryLine?.let {
        Text(
            text = it,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    if (brag.blockedDurations.isNotEmpty()) {
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Blocked today",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        brag.blockedDurations.forEach {
            Text(
                text = "• $it",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    brag.extraLines.forEach {
        Text(
            text = it,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Everything a brag notification shows, already formatted for the card. */
private data class BragView(
    val message : String?,
    val summaryLine : String?,
    val blockedDurations : List<String>,
    val extraLines : List<String>
)

/** Payload keys the card renders itself, everything else is listed as is. */
private val BRAG_HANDLED_KEYS = setOf(
    "type", "title", "body", "message",
    "dailyUsageDurationMinutes", "currentStreak",
    "blockedAppsDurationMillis", "blockedAppDurationMillis"
)

private fun parseBrag(payloadJson : String?) : BragView? {
    if (payloadJson.isNullOrBlank()) return null

    val payload = runCatching { Json.parseToJsonElement(payloadJson).jsonObject }.getOrNull() ?: return null

    val message = payload["message"]?.text()?.takeIf { it.isNotBlank() }
    val minutes = payload["dailyUsageDurationMinutes"]?.text()?.toIntOrNull()
    val streak = payload["currentStreak"]?.text()?.toIntOrNull()

    val summaryLine = when {
        minutes != null && streak != null -> "${formatMinutes(minutes)} used today · $streak day streak"
        minutes != null -> "${formatMinutes(minutes)} used today"
        streak != null -> "$streak day streak"
        else -> null
    }

    val durations = payload["blockedAppsDurationMillis"] ?: payload["blockedAppDurationMillis"]
    val blockedDurations = durations?.obj()?.entries.orEmpty().flatMap { (group, value) ->
        value.obj()?.entries.orEmpty().mapNotNull { (name, millis) ->
            val millisValue = millis.text()?.toLongOrNull() ?: 0L
            if (millisValue <= 0L) return@mapNotNull null

            // "app" is the default group, so its entries are shown without the prefix
            val label = if (group.equals("app", ignoreCase = true) || group == name) name else "$name ($group)"
            "$label — ${formatMillis(millisValue)}"
        }
    }

    val extraLines = payload.entries
        .filterNot { it.key in BRAG_HANDLED_KEYS }
        .map { (key, value) -> "$key: ${value.text() ?: value.toString()}" }

    return BragView(
        message = message,
        summaryLine = summaryLine,
        blockedDurations = blockedDurations,
        extraLines = extraLines
    )
}

private fun kotlinx.serialization.json.JsonElement.text() : String? =
    (this as? JsonPrimitive)?.content

private fun kotlinx.serialization.json.JsonElement.obj() : JsonObject? =
    runCatching { jsonObject }.getOrNull()

/** 90 -> "1h 30m", 45 -> "45m", 0 -> "0m". */
private fun formatMinutes(minutes : Int) : String {
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours > 0 && rest > 0 -> "${hours}h ${rest}m"
        hours > 0 -> "${hours}h"
        else -> "${rest}m"
    }
}

private fun formatMillis(millis : Long) : String = formatMinutes((millis / 60_000).toInt())

private val timestampFormatter : DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.getDefault())

private fun formatTimestamp(timestamp : Long) : String =
    Instant.ofEpochMilli(timestamp)
        .atZone(ZoneId.systemDefault())
        .format(timestampFormatter)
