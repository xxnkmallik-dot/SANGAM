package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.InterestRequest
import com.example.data.InterestStatus
import com.example.data.MatrimonyProfile
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.StatusPill

@Composable
fun MatchesScreen(
    myUid: String,
    profiles: List<MatrimonyProfile>,
    interestsState: UiState<List<InterestRequest>>,
    shortlistedUids: List<String>,
    onAcceptInterest: (InterestRequest) -> Unit,
    onDeclineInterest: (InterestRequest) -> Unit,
    onWithdrawInterest: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenChatForUser: (String) -> Unit,
    onToggleShortlist: (String) -> Unit,
    onExploreClick: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val profileByUid = remember(profiles) { profiles.associateBy { it.userId } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text(
                    text = "Matches",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Review incoming interests, sent requests, and mutual connections",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val allInterests = (interestsState as? UiState.Success)?.data.orEmpty()
            val received = allInterests.filter {
                it.toUid == myUid && it.parsedStatus == InterestStatus.PENDING
            }
            val sent = allInterests.filter { it.fromUid == myUid }
            val mutual = allInterests.filter { it.parsedStatus == InterestStatus.ACCEPTED }
            val shortlisted = profiles.filter { shortlistedUids.contains(it.userId) }

            val tabs = listOf(
                "Received (${received.size})",
                "Mutual (${mutual.size})",
                "Sent (${sent.size})",
                "Saved (${shortlisted.size})"
            )

            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                edgePadding = 16.dp
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, style = MaterialTheme.typography.labelLarge) }
                    )
                }
            }

            when (interestsState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            icon = Icons.Rounded.FavoriteBorder,
                            title = "Could not load matches",
                            subtitle = interestsState.message
                        )
                    }
                }
                is UiState.Success -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (selectedTab) {
                            0 -> {
                                if (received.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            icon = Icons.Rounded.MailOutline,
                                            title = "No pending requests",
                                            subtitle = "When someone expresses interest in your profile, you can accept or decline here.",
                                            actionLabel = "Explore profiles",
                                            onAction = onExploreClick
                                        )
                                    }
                                } else {
                                    items(received, key = { it.id }) { req ->
                                        val otherProfile = profileByUid[req.fromUid]
                                        ReceivedInterestCard(
                                            interest = req,
                                            photoUri = otherProfile?.photoDataUri.orEmpty(),
                                            onOpenProfile = { onOpenProfile(req.fromUid) },
                                            onAccept = { onAcceptInterest(req) },
                                            onDecline = { onDeclineInterest(req) }
                                        )
                                    }
                                }
                            }
                            1 -> {
                                if (mutual.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            icon = Icons.Rounded.FavoriteBorder,
                                            title = "No mutual matches yet",
                                            subtitle = "Accept an incoming interest or wait for someone to accept yours to start chatting.",
                                            actionLabel = "Discover matches",
                                            onAction = onExploreClick
                                        )
                                    }
                                } else {
                                    items(mutual, key = { it.id }) { req ->
                                        val otherUid = req.otherUid(myUid)
                                        val otherProfile = profileByUid[otherUid]
                                        MutualMatchCard(
                                            name = otherProfile?.fullName ?: req.otherName(myUid),
                                            meta = otherProfile?.shortMeta() ?: req.otherMeta(myUid),
                                            photoUri = otherProfile?.photoDataUri.orEmpty(),
                                            onOpenProfile = { onOpenProfile(otherUid) },
                                            onMessage = { onOpenChatForUser(otherUid) }
                                        )
                                    }
                                }
                            }
                            2 -> {
                                if (sent.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            icon = Icons.Rounded.Send,
                                            title = "No interests sent yet",
                                            subtitle = "Browse profiles in Discover and send an interest when someone resonates with you.",
                                            actionLabel = "Browse profiles",
                                            onAction = onExploreClick
                                        )
                                    }
                                } else {
                                    items(sent, key = { it.id }) { req ->
                                        val otherProfile = profileByUid[req.toUid]
                                        SentInterestCard(
                                            interest = req,
                                            photoUri = otherProfile?.photoDataUri.orEmpty(),
                                            onOpenProfile = { onOpenProfile(req.toUid) },
                                            onWithdraw = { onWithdrawInterest(req.id) },
                                            onMessage = { onOpenChatForUser(req.toUid) }
                                        )
                                    }
                                }
                            }
                            3 -> {
                                if (shortlisted.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            icon = Icons.Rounded.BookmarkBorder,
                                            title = "No shortlisted profiles",
                                            subtitle = "Tap the bookmark icon on any profile to keep them handy here.",
                                            actionLabel = "Discover profiles",
                                            onAction = onExploreClick
                                        )
                                    }
                                } else {
                                    items(shortlisted, key = { it.userId }) { profile ->
                                        ShortlistedCard(
                                            profile = profile,
                                            onOpen = { onOpenProfile(profile.userId) },
                                            onRemove = { onToggleShortlist(profile.userId) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceivedInterestCard(
    interest: InterestRequest,
    photoUri: String,
    onOpenProfile: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenProfile)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProfileAvatar(interest.fromName, photoUri, size = 56.dp, showGoldRing = true)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = interest.fromName,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = interest.fromMeta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (interest.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "“${interest.note}”",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDecline, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Decline")
                }
                Button(onClick = onAccept, modifier = Modifier.weight(1.3f)) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Accept & Chat")
                }
            }
        }
    }
}

@Composable
private fun MutualMatchCard(
    name: String,
    meta: String,
    photoUri: String,
    onOpenProfile: () -> Unit,
    onMessage: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenProfile)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProfileAvatar(name, photoUri, size = 56.dp, showGoldRing = true)
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    StatusPill(
                        label = "Matched",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(onClick = onMessage) {
                Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Chat")
            }
        }
    }
}

@Composable
private fun SentInterestCard(
    interest: InterestRequest,
    photoUri: String,
    onOpenProfile: () -> Unit,
    onWithdraw: () -> Unit,
    onMessage: () -> Unit
) {
    val status = interest.parsedStatus
    val (pillBg, pillFg) = when (status) {
        InterestStatus.ACCEPTED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        InterestStatus.DECLINED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        InterestStatus.PENDING -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenProfile)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProfileAvatar(interest.toName, photoUri, size = 54.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(interest.toName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(interest.toMeta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                StatusPill(label = status.name.lowercase().replaceFirstChar { it.uppercase() }, containerColor = pillBg, contentColor = pillFg)
            }
            when (status) {
                InterestStatus.ACCEPTED -> FilledTonalButton(onClick = onMessage) { Text("Chat") }
                InterestStatus.PENDING -> OutlinedButton(onClick = onWithdraw) { Text("Cancel") }
                InterestStatus.DECLINED -> {}
            }
        }
    }
}

@Composable
private fun ShortlistedCard(
    profile: MatrimonyProfile,
    onOpen: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProfileAvatar(profile.fullName, profile.photoDataUri, size = 54.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(profile.fullName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(profile.shortMeta(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(onClick = onRemove) { Text("Remove") }
        }
    }
}
