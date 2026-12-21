package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.MatrimonyOptions
import com.example.data.PartnerFilter
import com.example.ui.components.SangamDropdownField
import com.example.ui.components.SingleSelectChipRow
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterBottomSheet(
    currentFilter: PartnerFilter,
    onApply: (PartnerFilter) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var gender by remember(currentFilter) { mutableStateOf(currentFilter.gender) }
    var minAge by remember(currentFilter) { mutableIntStateOf(currentFilter.minAge) }
    var maxAge by remember(currentFilter) { mutableIntStateOf(currentFilter.maxAge) }
    var minHeight by remember(currentFilter) { mutableIntStateOf(currentFilter.minHeightCm) }
    var maxHeight by remember(currentFilter) { mutableIntStateOf(currentFilter.maxHeightCm) }
    var religion by remember(currentFilter) { mutableStateOf(currentFilter.religion) }
    var motherTongue by remember(currentFilter) { mutableStateOf(currentFilter.motherTongue) }
    var maritalStatus by remember(currentFilter) { mutableStateOf(currentFilter.maritalStatus) }
    var diet by remember(currentFilter) { mutableStateOf(currentFilter.diet) }
    var cityQuery by remember(currentFilter) { mutableStateOf(currentFilter.cityQuery) }
    var educationQuery by remember(currentFilter) { mutableStateOf(currentFilter.educationQuery) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Partner Filters",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = {
                        onReset()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("reset_filters_button")
                ) {
                    Text("Reset all")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Looking for", style = MaterialTheme.typography.titleSmall)
                SingleSelectChipRow(
                    options = listOf("Any", "Female", "Male", "Other"),
                    selected = gender,
                    onSelected = { gender = it }
                )
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Age range", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "$minAge – $maxAge yrs",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                RangeSlider(
                    value = minAge.toFloat()..maxAge.toFloat(),
                    onValueChange = { r ->
                        minAge = r.start.roundToInt()
                        maxAge = r.endInclusive.roundToInt().coerceAtLeast(minAge)
                    },
                    valueRange = 18f..65f
                )
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Height range", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "$minHeight – $maxHeight cm",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                RangeSlider(
                    value = minHeight.toFloat()..maxHeight.toFloat(),
                    onValueChange = { r ->
                        minHeight = r.start.roundToInt()
                        maxHeight = r.endInclusive.roundToInt().coerceAtLeast(minHeight)
                    },
                    valueRange = 135f..215f
                )
            }

            SangamDropdownField(
                label = "Religion",
                value = religion,
                options = listOf("Any") + MatrimonyOptions.religions,
                onSelected = { religion = it }
            )

            SangamDropdownField(
                label = "Mother tongue",
                value = motherTongue,
                options = listOf("Any") + MatrimonyOptions.motherTongues,
                onSelected = { motherTongue = it }
            )

            SangamDropdownField(
                label = "Marital status",
                value = maritalStatus,
                options = listOf("Any") + MatrimonyOptions.maritalStatuses,
                onSelected = { maritalStatus = it }
            )

            SangamDropdownField(
                label = "Diet",
                value = diet,
                options = listOf("Any") + MatrimonyOptions.diets,
                onSelected = { diet = it }
            )

            OutlinedTextField(
                value = cityQuery,
                onValueChange = { cityQuery = it },
                label = { Text("City, state, or country") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = educationQuery,
                onValueChange = { educationQuery = it },
                label = { Text("Education keyword") },
                placeholder = { Text("e.g., MBA, B.Tech, MBBS") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onApply(
                            currentFilter.copy(
                                gender = gender,
                                minAge = minAge,
                                maxAge = maxAge,
                                minHeightCm = minHeight,
                                maxHeightCm = maxHeight,
                                religion = religion,
                                motherTongue = motherTongue,
                                maritalStatus = maritalStatus,
                                diet = diet,
                                cityQuery = cityQuery.trim(),
                                educationQuery = educationQuery.trim()
                            )
                        )
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1.5f)
                        .height(50.dp)
                        .testTag("apply_filters_button")
                ) {
                    Text("Apply Filters")
                }
            }
        }
    }
}
