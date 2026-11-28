package com.nicnil.golfscorecard

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Vänsterställd topplist med rubrik och valfri underrubrik, som i alla appens vyer. */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AppTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = {
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        navigationIcon = { if (onBack != null) BackButton(onBack) },
        actions = actions
    )
}

@Composable
fun BackButton(onBack: () -> Unit) {
    FilledTonalIconButton(onClick = onBack) {
        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Tillbaka")
    }
}

@Composable
fun SectionHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.semantics { heading() }
    )
}

/** Gemensamma dialogtexter i samma storlekar som resten av appen. */
@Composable
fun DialogTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun DialogBodyText(text: String) {
    Text(text = text, fontSize = 18.sp, lineHeight = 26.sp)
}

@Composable
fun DialogTextButton(
    label: String,
    onClick: () -> Unit,
    color: Color = MaterialTheme.colorScheme.primary
) {
    TextButton(onClick = onClick) {
        Text(label, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

/** Knapp som stegar vid tryck och upprepar med större steg när den hålls in. */
@Composable
fun HandicapAdjustButton(
    onTapAdjust: () -> Unit,
    onHoldStepAdjust: () -> Unit,
    iconRes: Int,
    contentDescription: String,
    size: Dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var didAutoRepeat by remember { mutableStateOf(false) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            didAutoRepeat = false
            delay(400)
            while (isPressed) {
                didAutoRepeat = true
                onHoldStepAdjust()
                delay(400)
            }
        } else {
            didAutoRepeat = false
        }
    }

    FilledTonalButton(
        onClick = { if (!didAutoRepeat) onTapAdjust() },
        modifier = Modifier.size(size),
        contentPadding = PaddingValues(0.dp),
        interactionSource = interactionSource
    ) {
        Icon(painter = painterResource(id = iconRes), contentDescription = contentDescription)
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun pickerColors() = SegmentedButtonDefaults.colors(
    activeContainerColor = MaterialTheme.colorScheme.primary,
    activeContentColor = MaterialTheme.colorScheme.onPrimary,
    inactiveContainerColor = MaterialTheme.colorScheme.surface,
    inactiveContentColor = MaterialTheme.colorScheme.onSurface,
    disabledActiveContainerColor = MaterialTheme.colorScheme.primary,
    disabledActiveContentColor = MaterialTheme.colorScheme.onPrimary,
    disabledInactiveContainerColor = MaterialTheme.colorScheme.surface,
    disabledInactiveContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
    disabledInactiveBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
)

/** Text i segmentknappar: krymper inte, men får inte radbrytas vid stor systemtext. */
@Composable
private fun SegmentLabel(text: String) {
    Text(
        text = text,
        fontSize = 19.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun TeePicker(selectedTee: String, onTeeSelected: (String) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        TEE_OPTIONS.forEachIndexed { index, tee ->
            SegmentedButton(
                onClick = { onTeeSelected(tee) },
                selected = tee == selectedTee,
                icon = {},
                colors = pickerColors(),
                shape = SegmentedButtonDefaults.itemShape(index = index, count = TEE_OPTIONS.size),
                modifier = Modifier.semantics { contentDescription = "Tee $tee" }
            ) {
                SegmentLabel(tee)
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun CourseSectionedPicker(selectedCourseId: String, locked: Boolean, onCourseSelected: (String) -> Unit) {
    val grouped = COURSES.groupBy { it.categoryLabel }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("9 hål", "18 hål").forEach { section ->
            val sectionCourses = grouped[section].orEmpty()
            if (sectionCourses.isNotEmpty()) {
                Text(text = section, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    sectionCourses.forEachIndexed { index, course ->
                        val isSelected = selectedCourseId == course.id
                        SegmentedButton(
                            selected = isSelected,
                            // Låst slinga: bara den valda slingan visas som aktiv.
                            enabled = !locked || isSelected,
                            icon = {},
                            colors = pickerColors(),
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = sectionCourses.size),
                            onClick = { onCourseSelected(course.id) },
                            modifier = Modifier.semantics { contentDescription = "Slinga ${course.name}, $section" }
                        ) {
                            SegmentLabel(course.name)
                        }
                    }
                }
            }
        }
    }
}
