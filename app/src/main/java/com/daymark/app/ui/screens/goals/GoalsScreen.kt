package com.daymark.app.ui.screens.goals

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.daymark.app.data.local.entity.ResolutionMilestoneEntity
import com.daymark.app.data.local.entity.ResolutionType
import com.daymark.app.data.repository.PacingStatus
import com.daymark.app.ui.theme.AmberAccent
import com.daymark.app.ui.theme.AmberContainer
import com.daymark.app.ui.theme.CharcoalBackground
import com.daymark.app.ui.theme.EmeraldContainer
import com.daymark.app.ui.theme.EmeraldPrimary
import com.daymark.app.ui.theme.HairlineBorder
import com.daymark.app.ui.theme.MutedSlate
import com.daymark.app.ui.theme.SlateSurface
import com.daymark.app.ui.theme.SlateSurfaceHigh
import com.daymark.app.ui.theme.TabularTextStyle
import com.daymark.app.ui.theme.TextPrimary
import com.daymark.app.ui.theme.TextSecondary

@Composable
fun GoalsScreen(
    viewModel: GoalsViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showArchiveConfirm by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CharcoalBackground,
        floatingActionButton = {
            if (!uiState.isYearArchived) {
                FloatingActionButton(
                    onClick = viewModel::openCreateSheet,
                    containerColor = EmeraldPrimary,
                    contentColor = CharcoalBackground,
                    shape = RoundedCornerShape(18.dp),
                    elevation = FloatingActionButtonDefaults.elevation(2.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add yearly goal")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(CharcoalBackground)
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Year Selector
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Goals",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = if (uiState.isYearArchived) "Archived • Read-only" else "Yearly resolutions",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = if (uiState.isYearArchived) MutedSlate else TextSecondary
                            )
                        )
                    }

                    Surface(
                        color = SlateSurface,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            IconButton(
                                onClick = { viewModel.changeYear(-1) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous year", tint = TextSecondary)
                            }
                            Text(
                                text = uiState.selectedYear.toString(),
                                style = TabularTextStyle.copy(
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                ),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(
                                onClick = { viewModel.changeYear(1) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next year", tint = TextSecondary)
                            }
                        }
                    }
                }
            }

            // Year-End Resolution Score + Q1-Q4 Pacing Card
            item(key = "score_card") {
                val animatedScore by animateFloatAsState(
                    targetValue = (uiState.yearEndScore / 100f).coerceIn(0f, 1f),
                    animationSpec = tween(500),
                    label = "year_score_bar"
                )
                Surface(
                    color = SlateSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${uiState.selectedYear} RESOLUTION SCORE",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = TextSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${uiState.yearEndScore}%",
                                    style = TabularTextStyle.copy(
                                        fontSize = 34.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (uiState.yearEndScore >= 80) EmeraldPrimary else TextPrimary
                                    )
                                )
                            }

                            if (!uiState.isYearArchived && uiState.items.isNotEmpty()) {
                                Surface(
                                    color = SlateSurfaceHigh,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, HairlineBorder),
                                    modifier = Modifier.clickable { showArchiveConfirm = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Archive,
                                            contentDescription = null,
                                            tint = MutedSlate,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Archive",
                                            style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary)
                                        )
                                    }
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { animatedScore },
                            color = EmeraldPrimary,
                            trackColor = HairlineBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )

                        // Q1 - Q4 Pacing Markers
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            (1..4).forEach { q ->
                                val isCurrent = q == uiState.currentQuarter
                                val isPast = q < uiState.currentQuarter
                                Surface(
                                    color = when {
                                        isCurrent -> EmeraldContainer
                                        isPast -> SlateSurfaceHigh
                                        else -> CharcoalBackground
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isCurrent) EmeraldPrimary.copy(alpha = 0.5f) else HairlineBorder
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "Q$q • ${q * 25}%",
                                        style = TabularTextStyle.copy(
                                            fontSize = 11.sp,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isCurrent) EmeraldPrimary else MutedSlate
                                        ),
                                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.items.isEmpty()) {
                item(key = "empty") {
                    Surface(
                        color = SlateSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No goals for ${uiState.selectedYear}",
                                style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap + to add a linked habit, counter, or milestone goal.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                            )
                        }
                    }
                }
            } else {
                items(uiState.items, key = { it.entity.id }) { item ->
                    ResolutionCard(
                        item = item,
                        readOnly = uiState.isYearArchived || item.entity.isArchived,
                        onEdit = { viewModel.openEditSheet(item.entity) },
                        onAdjustCount = { delta -> viewModel.adjustCount(item.entity.id, delta) },
                        onAddMilestone = { title -> viewModel.addMilestone(item.entity.id, title) },
                        onToggleMilestone = viewModel::toggleMilestone,
                        onDeleteMilestone = viewModel::deleteMilestone
                    )
                }
            }
        }
    }

    ResolutionEditorSheet(
        mode = uiState.sheetMode,
        year = uiState.selectedYear,
        onDismiss = viewModel::dismissSheet,
        onSave = viewModel::saveResolution,
        onDelete = viewModel::deleteResolution
    )

    if (showArchiveConfirm) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirm = false },
            containerColor = SlateSurface,
            title = { Text("Archive ${uiState.selectedYear}?", color = TextPrimary) },
            text = {
                Text(
                    "Archived years become read-only snapshots to protect your history.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.archiveSelectedYear()
                        showArchiveConfirm = false
                    }
                ) {
                    Text("Archive", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveConfirm = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ResolutionCard(
    item: ResolutionCardItem,
    readOnly: Boolean,
    onEdit: () -> Unit,
    onAdjustCount: (Int) -> Unit,
    onAddMilestone: (String) -> Unit,
    onToggleMilestone: (ResolutionMilestoneEntity) -> Unit,
    onDeleteMilestone: (ResolutionMilestoneEntity) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var newMilestoneText by remember(item.entity.id) { mutableStateOf("") }
    var showCustomAmountDialog by remember(item.entity.id) { mutableStateOf(false) }
    val numberFormat = remember { NumberFormat.getIntegerInstance() }

    val (pacingLabel, pacingBg, pacingColor) = when (item.pacing) {
        PacingStatus.COMPLETED -> Triple("Completed", EmeraldContainer, EmeraldPrimary)
        PacingStatus.ON_TRACK -> Triple("On Track", EmeraldContainer, EmeraldPrimary)
        PacingStatus.BEHIND -> Triple("Behind", AmberContainer, AmberAccent)
    }

    val typeLabel = when (item.entity.type) {
        ResolutionType.LINKED_HABIT -> "AUTO-HABIT"
        ResolutionType.COUNT -> "COUNTER"
        ResolutionType.MILESTONE -> "MILESTONE"
    }

    val animatedProgress by animateFloatAsState(
        targetValue = item.progressFraction,
        animationSpec = tween(420),
        label = "goal_progress"
    )

    Surface(
        color = SlateSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !readOnly, onClick = onEdit)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top badge row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = SlateSurfaceHigh,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = typeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = TextSecondary,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Surface(
                    color = pacingBg,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = pacingLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = pacingColor,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            // Title + Progress Summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.entity.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.entity.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.entity.description,
                            style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = "${numberFormat.format(item.currentProgress)} / ${numberFormat.format(item.effectiveTarget)}",
                    style = TabularTextStyle.copy(
                        color = if (item.pacing == PacingStatus.COMPLETED) EmeraldPrimary else TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                )
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = if (item.pacing == PacingStatus.BEHIND) AmberAccent else EmeraldPrimary,
                trackColor = HairlineBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp))
            )

            // Type-specific controls
            when (item.entity.type) {
                ResolutionType.COUNT -> {
                    if (!readOnly) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = SlateSurfaceHigh,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier
                                    .size(40.dp)
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAdjustCount(-1)
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrement by 1", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                            Surface(
                                color = EmeraldContainer,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .height(40.dp)
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onAdjustCount(+1)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "+1",
                                        style = TabularTextStyle.copy(
                                            color = EmeraldPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    )
                                }
                            }
                            Surface(
                                color = SlateSurfaceHigh,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier
                                    .height(40.dp)
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showCustomAmountDialog = true
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "+ Amount",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = TextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp
                                        )
                                    )
                                }
                            }
                        }

                        if (showCustomAmountDialog) {
                            CustomAmountDialog(
                                title = item.entity.title,
                                currentFormatted = numberFormat.format(item.currentProgress),
                                targetFormatted = numberFormat.format(item.effectiveTarget),
                                onDismiss = { showCustomAmountDialog = false },
                                onConfirm = { delta ->
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onAdjustCount(delta)
                                    showCustomAmountDialog = false
                                }
                            )
                        }
                    }
                }

                ResolutionType.LINKED_HABIT -> {
                    Text(
                        text = "Auto-counted whenever linked daily tasks are marked Done.",
                        style = MaterialTheme.typography.labelSmall.copy(color = MutedSlate)
                    )
                }

                ResolutionType.MILESTONE -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item.milestones.forEach { ms ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !readOnly) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleMilestone(ms)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (ms.isCompleted) EmeraldPrimary else Color.Transparent)
                                        .border(
                                            1.5.dp,
                                            if (ms.isCompleted) EmeraldPrimary else MutedSlate,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (ms.isCompleted) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = CharcoalBackground,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = ms.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = if (ms.isCompleted) MutedSlate else TextPrimary,
                                        textDecoration = if (ms.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                if (!readOnly) {
                                    IconButton(
                                        onClick = { onDeleteMilestone(ms) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Remove milestone",
                                            tint = MutedSlate,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (!readOnly) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = newMilestoneText,
                                    onValueChange = { newMilestoneText = it },
                                    placeholder = { Text("Add milestone…", fontSize = 13.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = EmeraldPrimary,
                                        unfocusedBorderColor = HairlineBorder,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        cursorColor = EmeraldPrimary
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = if (newMilestoneText.isNotBlank()) EmeraldContainer else SlateSurfaceHigh,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, HairlineBorder),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clickable(enabled = newMilestoneText.isNotBlank()) {
                                            onAddMilestone(newMilestoneText)
                                            newMilestoneText = ""
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Add,
                                            contentDescription = "Add milestone",
                                            tint = if (newMilestoneText.isNotBlank()) EmeraldPrimary else MutedSlate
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
private fun CustomAmountDialog(
    title: String,
    currentFormatted: String,
    targetFormatted: String,
    onDismiss: () -> Unit,
    onConfirm: (delta: Int) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var isSubtract by remember { mutableStateOf(false) }
    val parsedAmount = amountText.toIntOrNull()?.takeIf { it > 0 }
    val presets = listOf(10, 100, 500, 1000, 5000)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface,
        title = {
            Column {
                Text(
                    text = "Update Progress",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$title ($currentFormatted / $targetFormatted)",
                    color = TextSecondary,
                    style = TabularTextStyle.copy(fontSize = 12.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Add / Subtract Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(false to "Add (+)", true to "Subtract (−)").forEach { (subtract, label) ->
                        val selected = isSubtract == subtract
                        Surface(
                            color = if (selected) {
                                if (subtract) AmberContainer else EmeraldContainer
                            } else {
                                SlateSurfaceHigh
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selected) {
                                    (if (subtract) AmberAccent else EmeraldPrimary).copy(alpha = 0.6f)
                                } else {
                                    HairlineBorder
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clickable { isSubtract = subtract }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = if (selected) {
                                            if (subtract) AmberAccent else EmeraldPrimary
                                        } else {
                                            TextSecondary
                                        },
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                )
                            }
                        }
                    }
                }

                // Custom Numeric Input (supports up to 9 digits — e.g. ₹1,00,000+)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input -> amountText = input.filter { it.isDigit() }.take(9) },
                    label = { Text("Amount") },
                    placeholder = { Text("e.g., 5000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (isSubtract) AmberAccent else EmeraldPrimary,
                        unfocusedBorderColor = HairlineBorder,
                        focusedLabelColor = if (isSubtract) AmberAccent else EmeraldPrimary,
                        unfocusedLabelColor = TextSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = EmeraldPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Quick Preset Chips (row wrap into 2 compact rows)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.take(3).forEach { value ->
                        Surface(
                            color = SlateSurfaceHigh,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { amountText = value.toString() }
                        ) {
                            Text(
                                text = (if (isSubtract) "−" else "+") + value.toString(),
                                style = TabularTextStyle.copy(
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 7.dp, horizontal = 6.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.drop(3).forEach { value ->
                        Surface(
                            color = SlateSurfaceHigh,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { amountText = value.toString() }
                        ) {
                            Text(
                                text = (if (isSubtract) "−" else "+") + NumberFormat.getIntegerInstance().format(value),
                                style = TabularTextStyle.copy(
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 7.dp, horizontal = 6.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = parsedAmount != null,
                onClick = {
                    parsedAmount?.let { amount ->
                        onConfirm(if (isSubtract) -amount else amount)
                    }
                }
            ) {
                Text(
                    text = if (isSubtract) "Subtract" else "Add",
                    color = when {
                        parsedAmount == null -> MutedSlate
                        isSubtract -> AmberAccent
                        else -> EmeraldPrimary
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
