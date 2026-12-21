package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.MatrimonyOptions
import com.example.data.MatrimonyProfile
import com.example.data.encodePhotoToDataUri
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.SangamDropdownField
import com.example.ui.components.SingleSelectChipRow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileEditorScreen(
    initialProfile: MatrimonyProfile?,
    defaultDisplayName: String,
    isExisting: Boolean,
    isSaving: Boolean,
    onSave: (MatrimonyProfile) -> Unit,
    onCancel: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 4

    var fullName by remember(initialProfile) { mutableStateOf(initialProfile?.fullName?.ifBlank { defaultDisplayName } ?: defaultDisplayName) }
    var gender by remember(initialProfile) { mutableStateOf(initialProfile?.gender ?: "Female") }
    var lookingFor by remember(initialProfile) { mutableStateOf(initialProfile?.lookingFor ?: "Male") }
    var age by remember(initialProfile) { mutableIntStateOf(initialProfile?.age ?: 26) }
    var heightCm by remember(initialProfile) { mutableIntStateOf(initialProfile?.heightCm ?: 165) }
    var maritalStatus by remember(initialProfile) { mutableStateOf(initialProfile?.maritalStatus ?: "Never Married") }

    var religion by remember(initialProfile) { mutableStateOf(initialProfile?.religion ?: "Hindu") }
    var motherTongue by remember(initialProfile) { mutableStateOf(initialProfile?.motherTongue ?: "Hindi") }
    var community by remember(initialProfile) { mutableStateOf(initialProfile?.community ?: "") }
    var city by remember(initialProfile) { mutableStateOf(initialProfile?.city ?: "") }
    var state by remember(initialProfile) { mutableStateOf(initialProfile?.state ?: "") }
    var country by remember(initialProfile) { mutableStateOf(initialProfile?.country ?: "India") }

    var education by remember(initialProfile) { mutableStateOf(initialProfile?.education ?: "B.Tech / B.E.") }
    var occupation by remember(initialProfile) { mutableStateOf(initialProfile?.occupation ?: "") }
    var annualIncome by remember(initialProfile) { mutableStateOf(initialProfile?.annualIncome ?: "Prefer not to say") }
    var diet by remember(initialProfile) { mutableStateOf(initialProfile?.diet ?: "Vegetarian") }
    var hobbies by remember(initialProfile) { mutableStateOf(initialProfile?.hobbies ?: emptyList()) }

    var about by remember(initialProfile) { mutableStateOf(initialProfile?.about ?: "") }
    var familyDetails by remember(initialProfile) { mutableStateOf(initialProfile?.familyDetails ?: "") }
    var prefMinAge by remember(initialProfile) { mutableIntStateOf(initialProfile?.prefMinAge ?: 23) }
    var prefMaxAge by remember(initialProfile) { mutableIntStateOf(initialProfile?.prefMaxAge ?: 34) }
    var prefReligion by remember(initialProfile) { mutableStateOf(initialProfile?.prefReligion ?: "Any") }
    var prefCity by remember(initialProfile) { mutableStateOf(initialProfile?.prefCity ?: "") }

    var photoDataUri by remember(initialProfile) { mutableStateOf(initialProfile?.photoDataUri ?: "") }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingPhoto = true
            scope.launch {
                val encoded = encodePhotoToDataUri(context, uri)
                isProcessingPhoto = false
                if (encoded != null) {
                    photoDataUri = encoded
                    validationError = null
                } else {
                    validationError = "Could not process that image. Please choose another photo."
                }
            }
        }
    }

    BackHandler(enabled = step > 0 || onCancel != null) {
        if (step > 0) {
            step -= 1
            validationError = null
        } else {
            onCancel?.invoke()
        }
    }

    val stepTitles = listOf("Basics & Photo", "Heritage & Home", "Career & Lifestyle", "Bio & Preferences")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    if (step > 0 || onCancel != null) {
                        IconButton(onClick = {
                            if (step > 0) {
                                step -= 1
                                validationError = null
                            } else {
                                onCancel?.invoke()
                            }
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (isExisting) "Edit Profile" else "Create Your Profile",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "Step ${step + 1} of $totalSteps • ${stepTitles[step]}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (!isExisting && onCancel != null) {
                        TextButton(onClick = onCancel) {
                            Text("Later")
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = {
                                step -= 1
                                validationError = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text("Back")
                        }
                    }
                    Button(
                        enabled = !isSaving && !isProcessingPhoto,
                        onClick = {
                            validationError = null
                            when (step) {
                                0 -> {
                                    if (fullName.trim().length < 2) {
                                        validationError = "Please enter your full name (at least 2 characters)."
                                        return@Button
                                    }
                                    step = 1
                                }
                                1 -> {
                                    if (city.trim().isEmpty()) {
                                        validationError = "Please enter your city."
                                        return@Button
                                    }
                                    if (state.trim().isEmpty()) {
                                        validationError = "Please enter your state or region."
                                        return@Button
                                    }
                                    if (country.trim().isEmpty()) {
                                        validationError = "Please enter your country."
                                        return@Button
                                    }
                                    step = 2
                                }
                                2 -> {
                                    if (occupation.trim().isEmpty()) {
                                        validationError = "Please enter your occupation or role."
                                        return@Button
                                    }
                                    step = 3
                                }
                                3 -> {
                                    val profile = MatrimonyProfile(
                                        userId = initialProfile?.userId.orEmpty(),
                                        fullName = fullName.trim(),
                                        gender = gender,
                                        lookingFor = lookingFor,
                                        age = age,
                                        heightCm = heightCm,
                                        maritalStatus = maritalStatus,
                                        religion = religion,
                                        motherTongue = motherTongue,
                                        community = community.trim(),
                                        education = education,
                                        occupation = occupation.trim(),
                                        annualIncome = annualIncome,
                                        city = city.trim(),
                                        state = state.trim(),
                                        country = country.trim(),
                                        diet = diet,
                                        about = about.trim(),
                                        familyDetails = familyDetails.trim(),
                                        hobbies = hobbies,
                                        photoDataUri = photoDataUri,
                                        prefMinAge = prefMinAge,
                                        prefMaxAge = prefMaxAge,
                                        prefReligion = prefReligion,
                                        prefCity = prefCity.trim(),
                                        active = initialProfile?.active ?: true
                                    )
                                    onSave(profile)
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(if (step > 0) 1.6f else 1f)
                            .height(50.dp)
                            .testTag(if (step == totalSteps - 1) "save_profile_button" else "next_step_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(if (step == totalSteps - 1) "Save Profile" else "Continue")
                            if (step < totalSteps - 1) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                LinearProgressIndicator(
                    progress = { (step + 1).toFloat() / totalSteps.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (validationError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                    ) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                AnimatedContent(
                    targetState = step,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "profile_step"
                ) { currentStep ->
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        when (currentStep) {
                            0 -> {
                                // Photo upload card
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        ProfileAvatar(
                                            fullName = fullName.ifBlank { "Sangam" },
                                            photoDataUri = photoDataUri,
                                            size = 76.dp,
                                            showGoldRing = true
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Profile photo",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = "A warm portrait helps build trust. Stored safely as a compact thumbnail.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(
                                                    onClick = {
                                                        photoPickerLauncher.launch(
                                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                        )
                                                    },
                                                    enabled = !isProcessingPhoto,
                                                    modifier = Modifier.testTag("pick_photo_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.AddAPhoto,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(if (isProcessingPhoto) "Processing…" else if (photoDataUri.isBlank()) "Choose" else "Change")
                                                }
                                                if (photoDataUri.isNotBlank()) {
                                                    IconButton(onClick = { photoDataUri = "" }) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.DeleteOutline,
                                                            contentDescription = "Remove photo",
                                                            tint = MaterialTheme.colorScheme.error
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = fullName,
                                    onValueChange = { if (it.length <= 60) fullName = it },
                                    label = { Text("Full name *") },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("profile_name_input")
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("I am", style = MaterialTheme.typography.titleSmall)
                                    SingleSelectChipRow(
                                        options = MatrimonyOptions.genders,
                                        selected = gender,
                                        onSelected = { gender = it }
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Looking for", style = MaterialTheme.typography.titleSmall)
                                    SingleSelectChipRow(
                                        options = MatrimonyOptions.lookingFor,
                                        selected = lookingFor,
                                        onSelected = { lookingFor = it }
                                    )
                                }

                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Age", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "$age years",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Slider(
                                        value = age.toFloat(),
                                        onValueChange = { age = it.roundToInt() },
                                        valueRange = 18f..75f
                                    )
                                }

                                Column {
                                    val feet = ((heightCm / 2.54).toInt()) / 12
                                    val inches = ((heightCm / 2.54).toInt()) % 12
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Height", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "$feet'$inches\" ($heightCm cm)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Slider(
                                        value = heightCm.toFloat(),
                                        onValueChange = { heightCm = it.roundToInt() },
                                        valueRange = 135f..215f
                                    )
                                }

                                SangamDropdownField(
                                    label = "Marital status",
                                    value = maritalStatus,
                                    options = MatrimonyOptions.maritalStatuses,
                                    onSelected = { maritalStatus = it }
                                )
                            }

                            1 -> {
                                SangamDropdownField(
                                    label = "Religion / Faith",
                                    value = religion,
                                    options = MatrimonyOptions.religions,
                                    onSelected = { religion = it }
                                )
                                SangamDropdownField(
                                    label = "Mother tongue",
                                    value = motherTongue,
                                    options = MatrimonyOptions.motherTongues,
                                    onSelected = { motherTongue = it }
                                )
                                OutlinedTextField(
                                    value = community,
                                    onValueChange = { if (it.length <= 60) community = it },
                                    label = { Text("Community / Sect (optional)") },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = city,
                                    onValueChange = { if (it.length <= 60) city = it },
                                    label = { Text("Current city *") },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("profile_city_input")
                                )
                                OutlinedTextField(
                                    value = state,
                                    onValueChange = { if (it.length <= 60) state = it },
                                    label = { Text("State / Province *") },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("profile_state_input")
                                )
                                OutlinedTextField(
                                    value = country,
                                    onValueChange = { if (it.length <= 60) country = it },
                                    label = { Text("Country *") },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            2 -> {
                                SangamDropdownField(
                                    label = "Highest education",
                                    value = education,
                                    options = MatrimonyOptions.educationLevels,
                                    onSelected = { education = it }
                                )
                                OutlinedTextField(
                                    value = occupation,
                                    onValueChange = { if (it.length <= 80) occupation = it },
                                    label = { Text("Occupation / Profession *") },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("profile_occupation_input")
                                )
                                SangamDropdownField(
                                    label = "Annual income (optional)",
                                    value = annualIncome.ifBlank { "Prefer not to say" },
                                    options = MatrimonyOptions.incomes,
                                    onSelected = { annualIncome = it }
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Dietary preference", style = MaterialTheme.typography.titleSmall)
                                    SingleSelectChipRow(
                                        options = MatrimonyOptions.diets,
                                        selected = diet,
                                        onSelected = { diet = it }
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        "Interests & hobbies (${hobbies.size}/8)",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        MatrimonyOptions.hobbySuggestions.forEach { hobby ->
                                            val selected = hobbies.contains(hobby)
                                            FilterChip(
                                                selected = selected,
                                                onClick = {
                                                    hobbies = when {
                                                        selected -> hobbies - hobby
                                                        hobbies.size < 8 -> hobbies + hobby
                                                        else -> hobbies
                                                    }
                                                },
                                                label = { Text(hobby, style = MaterialTheme.typography.labelMedium) },
                                                leadingIcon = if (selected) {
                                                    {
                                                        Icon(
                                                            Icons.Rounded.Check,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                } else null,
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            3 -> {
                                OutlinedTextField(
                                    value = about,
                                    onValueChange = { if (it.length <= 500) about = it },
                                    label = { Text("About yourself") },
                                    placeholder = { Text("Share your values, lifestyle, and what brings you joy…") },
                                    minLines = 3,
                                    maxLines = 6,
                                    supportingText = { Text("${about.length}/500") },
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("profile_about_input")
                                )
                                OutlinedTextField(
                                    value = familyDetails,
                                    onValueChange = { if (it.length <= 300) familyDetails = it },
                                    label = { Text("Family background (optional)") },
                                    placeholder = { Text("Parents, siblings, family values…") },
                                    minLines = 2,
                                    maxLines = 4,
                                    supportingText = { Text("${familyDetails.length}/300") },
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "Partner Preferences",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Preferred age range", style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    "$prefMinAge – $prefMaxAge yrs",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            RangeSlider(
                                                value = prefMinAge.toFloat()..prefMaxAge.toFloat(),
                                                onValueChange = { range ->
                                                    prefMinAge = range.start.roundToInt()
                                                    prefMaxAge = range.endInclusive.roundToInt()
                                                        .coerceAtLeast(prefMinAge)
                                                },
                                                valueRange = 18f..75f
                                            )
                                        }
                                        SangamDropdownField(
                                            label = "Preferred religion",
                                            value = prefReligion,
                                            options = listOf("Any") + MatrimonyOptions.religions,
                                            onSelected = { prefReligion = it }
                                        )
                                        OutlinedTextField(
                                            value = prefCity,
                                            onValueChange = { if (it.length <= 60) prefCity = it },
                                            label = { Text("Preferred city (optional)") },
                                            singleLine = true,
                                            shape = MaterialTheme.shapes.medium,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
