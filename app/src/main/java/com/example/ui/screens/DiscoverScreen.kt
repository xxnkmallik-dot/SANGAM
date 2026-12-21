package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.InterestRequest
import com.example.data.InterestStatus
import com.example.data.MatrimonyProfile
import com.example.data.PartnerFilter
import com.example.data.UiState
import com.example.ui.components.CompatBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.StatusPill

@Composable
fun DiscoverScreen(
    myUid: String,
    myProfile: MatrimonyProfile?,
    profilesState: UiState<List<MatrimonyProfile>>,
    interests: List<InterestRequest>,
    shortlistedUids: List<String>,
    filter: PartnerFilter,
    onSearchChange: (String) -> Unit,
    onApplyFilter: (PartnerFilter) -> Unit,
    onResetFilters: () -> Unit,
    onProfileClick: (MatrimonyProfile) -> Unit,
    onSendInterest: (MatrimonyProfile) -> Unit,
    onToggleShortlist: (String) -> Unit,
    onOpenChatForUser: (String) -> Unit,
    onCreateProfileClick: () -> Unit
) {
    val context = LocalContext.current
    var showFilterSheet by remember { mutableStateOf(false) }
    val activeFilterCount = filter.activeCount()
    val shareInviteText = stringResource(R.string.share_invite_text)

    if (showFilterSheet) {
        FilterBottomSheet(
            currentFilter = filter,
            onApply = onApplyFilter,
            onReset = onResetFilters,
            onDismiss = { showFilterSheet = false }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Editorial welcome header banner
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_banner_discover),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sangam",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (myProfile != null) {
                                        "Discover compatible matches for you"
                                    } else {
                                        "Complete your profile to send interests"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareInviteText)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Invite to Sangam"))
                                },
                                modifier = Modifier.testTag("invite_friends_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = stringResource(R.string.invite_friends),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Prompt banner if user skipped profile creation
            if (myProfile == null) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Your profile isn't live yet",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    "Add your biodata so others can discover and connect with you.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Button(onClick = onCreateProfileClick) {
                                Text("Create")
                            }
                        }
                    }
                }
            }

            // Search bar + Filter icon button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = filter.query,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                stringResource(R.string.search_hint),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = if (filter.query.isNotBlank()) {
                            {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(999.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("discover_search_input")
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (activeFilterCount > 0) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        },
                        border = BorderStroke(
                            1.dp,
                            if (activeFilterCount > 0) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .size(52.dp)
                            .clickable { showFilterSheet = true }
                            .testTag("open_filters_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            BadgedBox(
                                badge = {
                                    if (activeFilterCount > 0) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.secondary,
                                            contentColor = MaterialTheme.colorScheme.onSecondary
                                        ) {
                                            Text("$activeFilterCount")
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FilterList,
                                    contentDescription = stringResource(R.string.filters),
                                    tint = if (activeFilterCount > 0) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Active filter summary chips
            if (activeFilterCount > 0) {
                item {
                    val activeChips = buildList {
                        if (filter.gender != "Any") add(filter.gender)
                        if (filter.minAge > 18 || filter.maxAge < 60) add("${filter.minAge}-${filter.maxAge} yrs")
                        if (filter.minHeightCm > 135 || filter.maxHeightCm < 215) add("${filter.minHeightCm}-${filter.maxHeightCm} cm")
                        if (filter.religion != "Any") add(filter.religion)
                        if (filter.motherTongue != "Any") add(filter.motherTongue)
                        if (filter.maritalStatus != "Any") add(filter.maritalStatus)
                        if (filter.diet != "Any") add(filter.diet)
                        if (filter.cityQuery.isNotBlank()) add(filter.cityQuery)
                        if (filter.educationQuery.isNotBlank()) add(filter.educationQuery)
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(activeChips) { label ->
                            SuggestionChip(
                                onClick = { showFilterSheet = true },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                        item {
                            TextButton(onClick = onResetFilters) {
                                Text("Clear all")
                            }
                        }
                    }
                }
            }

            // Content states
            when (profilesState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Search,
                            title = "Could not load profiles",
                            subtitle = profilesState.message
                        )
                    }
                }
                is UiState.Success -> {
                    val profiles = profilesState.data
                    if (profiles.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.FavoriteBorder,
                                title = stringResource(R.string.no_profiles_title),
                                subtitle = stringResource(R.string.no_profiles_subtitle),
                                actionLabel = if (activeFilterCount > 0 || filter.query.isNotBlank()) {
                                    "Clear filters"
                                } else {
                                    stringResource(R.string.invite_friends)
                                },
                                onAction = {
                                    if (activeFilterCount > 0 || filter.query.isNotBlank()) {
                                        onResetFilters()
                                    } else {
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareInviteText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Invite to Sangam"))
                                    }
                                }
                            )
                        }
                    } else {
                        items(profiles, key = { it.userId }) { profile ->
                            val sentInterest = interests.firstOrNull {
                                it.fromUid == myUid && it.toUid == profile.userId
                            }
                            val receivedInterest = interests.firstOrNull {
                                it.fromUid == profile.userId && it.toUid == myUid
                            }
                            val isAccepted = sentInterest?.parsedStatus == InterestStatus.ACCEPTED ||
                                receivedInterest?.parsedStatus == InterestStatus.ACCEPTED
                            val isPendingSent = sentInterest?.parsedStatus == InterestStatus.PENDING
                            val isShortlisted = shortlistedUids.contains(profile.userId)

                            ProfileDiscoveryCard(
                                profile = profile,
                                compatibility = profile.compatibilityWith(myProfile),
                                isShortlisted = isShortlisted,
                                isAccepted = isAccepted,
                                isPendingSent = isPendingSent,
                                hasReceivedPending = receivedInterest?.parsedStatus == InterestStatus.PENDING,
                                onClick = { onProfileClick(profile) },
                                onSendInterest = { onSendInterest(profile) },
                                onToggleShortlist = { onToggleShortlist(profile.userId) },
                                onMessage = { onOpenChatForUser(profile.userId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileDiscoveryCard(
    profile: MatrimonyProfile,
    compatibility: Int?,
    isShortlisted: Boolean,
    isAccepted: Boolean,
    isPendingSent: Boolean,
    hasReceivedPending: Boolean,
    onClick: () -> Unit,
    onSendInterest: () -> Unit,
    onToggleShortlist: () -> Unit,
    onMessage: () -> Unit
) {
    ElevatedCard(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_card_${profile.userId}")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ProfileAvatar(
                    fullName = profile.fullName,
                    photoDataUri = profile.photoDataUri,
                    size = 68.dp,
                    showGoldRing = isAccepted || (compatibility != null && compatibility >= 80)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.fullName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${profile.age} yrs • ${profile.formattedHeight()} • ${profile.maritalStatus}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onToggleShortlist,
                            modifier = Modifier.testTag("shortlist_btn_${profile.userId}")
                        ) {
                            Icon(
                                imageVector = if (isShortlisted) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = if (isShortlisted) "Remove shortlist" else "Shortlist",
                                tint = if (isShortlisted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (compatibility != null) {
                            CompatBadge(score = compatibility)
                        }
                        StatusPill(
                            label = "${profile.religion} • ${profile.motherTongue}",
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${profile.city}, ${profile.state}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = profile.occupation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.School,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${profile.education} • ${profile.diet}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (profile.about.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = profile.about,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (profile.hobbies.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    profile.hobbies.take(4).forEach { hobby ->
                        StatusPill(
                            label = hobby,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when {
                    isAccepted -> {
                        Button(
                            onClick = onMessage,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.ChatBubbleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.message))
                        }
                    }
                    isPendingSent -> {
                        FilledTonalButton(
                            onClick = onClick,
                            enabled = false,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.interest_sent))
                        }
                    }
                    hasReceivedPending -> {
                        Button(
                            onClick = onClick,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Respond to interest")
                        }
                    }
                    else -> {
                        Button(
                            onClick = onSendInterest,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("send_interest_btn_${profile.userId}")
                        ) {
                            Icon(
                                Icons.Rounded.Favorite,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.send_interest))
                        }
                    }
                }
                FilledTonalButton(
                    onClick = onClick,
                    modifier = Modifier.weight(0.75f)
                ) {
                    Text("View bio")
                }
            }
        }
    }
}
