package com.attendance.tracker.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.attendance.tracker.domain.AcademicRules
import com.attendance.tracker.ui.components.Animations
import com.attendance.tracker.ui.components.BranchAutocompleteField
import com.attendance.tracker.ui.components.Defaults
import com.attendance.tracker.ui.components.contentColumn
import com.attendance.tracker.ui.components.pressScale
import com.attendance.tracker.ui.components.rememberHapticClick
import com.attendance.tracker.ui.theme.appearanceTokens
import com.attendance.tracker.ui.theme.attendanceColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    email: String?,
    state: OnboardingFormState,
    isSigningOut: Boolean,
    onNameChange: (String) -> Unit,
    onHouseSelect: (String) -> Unit,
    onSemesterSelect: (Int) -> Unit,
    onBranchChange: (String) -> Unit,
    onRetryHouses: () -> Unit,
    onSubmit: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = MaterialTheme.attendanceColors
    val tokens = MaterialTheme.appearanceTokens
    val focusManager = LocalFocusManager.current
    val isGift = remember(email) { AcademicRules.isGiftEmail(email) }

    var houseMenuExpanded by remember { mutableStateOf(false) }
    var semesterMenuExpanded by remember { mutableStateOf(false) }

    val canSubmit = !state.isSubmitting &&
        state.name.isNotBlank() &&
        state.semester != null &&
        state.branch.isNotBlank() &&
        (!isGift || state.selectedHouse.isNotBlank())

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Defaults.SpaceExtraLarge, vertical = Defaults.SpaceExtraLarge),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .contentColumn(maxWidth = 420.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Defaults.SpaceExtraLarge)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Complete Profile",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Personalize your college attendance tracker.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Defaults.SpaceLarge)
            ) {
                // Full Name
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Full Name",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = state.name,
                        onValueChange = onNameChange,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isSubmitting,
                        singleLine = true,
                        placeholder = { Text("e.g. Alex Johnson", color = semantic.mutedText) },
                        shape = RoundedCornerShape(tokens.controlRadius),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = semantic.inputBackground,
                            unfocusedContainerColor = semantic.inputBackground,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = semantic.cardBorder
                        ),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        )
                    )
                }

                // House (GIFT accounts only)
                if (isGift) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "House",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ExposedDropdownMenuBox(
                            expanded = houseMenuExpanded,
                            onExpandedChange = {
                                if (!state.isSubmitting && state.houses.isNotEmpty()) {
                                    houseMenuExpanded = it
                                }
                            }
                        ) {
                            OutlinedTextField(
                                value = state.selectedHouse,
                                onValueChange = {},
                                readOnly = true,
                                enabled = !state.isSubmitting,
                                placeholder = { Text("Select your House", color = semantic.mutedText) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = semantic.mutedText
                                    )
                                },
                                shape = RoundedCornerShape(tokens.controlRadius),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = semantic.inputBackground,
                                    unfocusedContainerColor = semantic.inputBackground,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = semantic.cardBorder
                                ),
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = houseMenuExpanded,
                                onDismissRequest = { houseMenuExpanded = false }
                            ) {
                                state.houses.forEach { house ->
                                    DropdownMenuItem(
                                        text = { Text(house.name) },
                                        onClick = {
                                            onHouseSelect(house.name)
                                            houseMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        if (state.housesError != null) {
                            TextButton(
                                onClick = onRetryHouses,
                                enabled = !state.isLoadingHouses
                            ) {
                                Text(
                                    text = "${state.housesError} Tap to retry",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.warningText
                                )
                            }
                        } else if (state.houses.isEmpty() && !state.isLoadingHouses) {
                            Text(
                                text = "No houses available. Please ask admin to add them.",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.warningText
                            )
                        }
                    }
                }

                // Semester (1..10)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Semester",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ExposedDropdownMenuBox(
                        expanded = semesterMenuExpanded,
                        onExpandedChange = { if (!state.isSubmitting) semesterMenuExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = state.semester?.let { "Semester $it" }.orEmpty(),
                            onValueChange = {},
                            readOnly = true,
                            enabled = !state.isSubmitting,
                            placeholder = { Text("Select your current semester", color = semantic.mutedText) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = semantic.mutedText
                                )
                            },
                            shape = RoundedCornerShape(tokens.controlRadius),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = semantic.inputBackground,
                                unfocusedContainerColor = semantic.inputBackground,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = semantic.cardBorder
                            ),
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = semesterMenuExpanded,
                            onDismissRequest = { semesterMenuExpanded = false }
                        ) {
                            AcademicRules.SEMESTERS.forEach { sem ->
                                DropdownMenuItem(
                                    text = { Text("Semester $sem") },
                                    onClick = {
                                        onSemesterSelect(sem)
                                        semesterMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Branch with autocomplete suggestions
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Branch",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    BranchAutocompleteField(
                        value = state.branch,
                        onValueChange = onBranchChange,
                        enabled = !state.isSubmitting,
                        onDone = {
                            focusManager.clearFocus()
                            if (canSubmit) onSubmit()
                        }
                    )
                    Text(
                        text = "Start typing for suggestions, or enter your own branch name.",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.mutedText
                    )
                }

                AnimatedVisibility(
                    visible = state.errorMessage != null,
                    enter = Animations.expandTopFadeIn,
                    exit = Animations.shrinkTopFadeOut
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = semantic.warningContainer,
                        border = BorderStroke(1.dp, semantic.warningBorder)
                    ) {
                        Text(
                            text = state.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = semantic.warningText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                }

                val submitInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = rememberHapticClick {
                        focusManager.clearFocus()
                        onSubmit()
                    },
                    enabled = canSubmit,
                    interactionSource = submitInteraction,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                        disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        disabledContentColor = Color.White.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(Defaults.ButtonHeight)
                        .pressScale(submitInteraction, enabled = canSubmit)
                ) {
                    if (state.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = "Complete Setup",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            TextButton(
                onClick = onSignOut,
                enabled = !state.isSubmitting && !isSigningOut
            ) {
                Text(
                    text = if (isSigningOut) "Signing out..." else "Sign Out",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.mutedText
                )
            }
        }
    }
}
