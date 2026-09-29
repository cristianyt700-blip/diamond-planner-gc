package io.github.cristianyt700blip.diamondplanner.ui

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.cristianyt700blip.diamondplanner.PlannerUiState
import io.github.cristianyt700blip.diamondplanner.PlannerViewModel
import io.github.cristianyt700blip.diamondplanner.R
import io.github.cristianyt700blip.diamondplanner.ui.components.AnimatedProgressBar
import io.github.cristianyt700blip.diamondplanner.ui.components.BrandCard
import io.github.cristianyt700blip.diamondplanner.ui.components.IconBadge
import io.github.cristianyt700blip.diamondplanner.ui.components.PrimaryButton
import io.github.cristianyt700blip.diamondplanner.ui.components.SecondaryButton
import io.github.cristianyt700blip.diamondplanner.ui.components.StatusChip
import io.github.cristianyt700blip.diamondplanner.ui.components.Tone
import io.github.cristianyt700blip.diamondplanner.ui.theme.Motion
import io.github.cristianyt700blip.diamondplanner.ui.theme.Sizes
import io.github.cristianyt700blip.diamondplanner.ui.theme.Spacing

private enum class Destination { FLOW, SOURCES, EVENTS, SETTINGS }

private data class DestinationSpec(val destination: Destination, val label: Int, val icon: ImageVector)

private val destinations = listOf(
    DestinationSpec(Destination.FLOW, R.string.flow_tab, Icons.Filled.Calculate),
    DestinationSpec(Destination.SOURCES, R.string.sources, Icons.Filled.Tune),
    DestinationSpec(Destination.EVENTS, R.string.events, Icons.Filled.Event),
    DestinationSpec(Destination.SETTINGS, R.string.settings, Icons.Filled.Settings),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannerApp(viewModel: PlannerViewModel) {
    val state by viewModel.uiState.collectAsState()
    var destination by rememberSaveable { mutableStateOf(Destination.FLOW) }
    val showTutorial = !state.isLoading && !state.tutorialCompleted
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(state.errorMessage, state.statusMessage) {
        val key = state.errorMessage ?: state.statusMessage ?: return@LaunchedEffect
        snackbar.showSnackbar(context.messageFor(key))
    }

    // Entering the Calculate tab re-reads the stored configuration, so the flow never works with the
    // snapshot taken when the app was opened and an edit made in Fuentes is always picked up.
    LaunchedEffect(destination) {
        if (destination == Destination.FLOW) viewModel.refreshFromRepository()
    }

    if (showTutorial) {
        TutorialScreen(state, onSkip = viewModel::finishTutorial, onFinish = viewModel::finishTutorial, onStep = viewModel::setTutorialStep)
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Decorative next to the app name, so it is not announced twice.
                        Image(
                            painter = painterResource(R.drawable.liones_gem_tool_logo),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(Sizes.logoTopBar).clip(CircleShape),
                        )
                        Spacer(Modifier.width(Spacing.sm))
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, maxLines = 1)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                destinations.forEach { spec ->
                    NavigationBarItem(
                        selected = destination == spec.destination,
                        onClick = { destination = spec.destination },
                        // The label below already names the tab, so the icon stays decorative.
                        icon = { Icon(spec.icon, contentDescription = null) },
                        label = { Text(stringResource(spec.label), maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Surface(Modifier.fillMaxSize().padding(padding), color = MaterialTheme.colorScheme.background) {
            // A short cross fade between tabs; the flow keeps its own position in the view model.
            AnimatedContent(
                targetState = destination,
                transitionSpec = { fadeIn(tween(Motion.MEDIUM)) togetherWith fadeOut(tween(Motion.SHORT)) },
                label = "destination",
            ) { shown ->
                when (shown) {
                    // The guided flow is the main screen; the other tabs stay available for advanced editing.
                    Destination.FLOW -> GuidedFlowScreen(state, viewModel)
                    Destination.SOURCES -> SourcesScreen(state, viewModel)
                    Destination.EVENTS -> EventsScreen(state, viewModel)
                    Destination.SETTINGS -> SettingsScreen(state, viewModel, context)
                }
            }
        }
    }
}

/** Fades and scales the logo in once, in 300 ms. Purely visual, never delays the content. */
@Composable
internal fun rememberLogoEntrance(): Animatable<Float, *> {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(Motion.LONG, easing = FastOutSlowInEasing)) }
    return progress
}

/**
 * The tutorial.
 *
 * The navigation footer is fixed above the system navigation bar, so "Omitir", "Atrás" and
 * "Siguiente" are always visible and never pushed below long content. A segmented progress bar and
 * "Paso X de 5" show where the player is, and each step has a single card with its own icon. The
 * last step says "Empezar" instead of "Siguiente".
 */
@Composable
private fun TutorialScreen(state: PlannerUiState, onSkip: () -> Unit, onFinish: () -> Unit, onStep: (Int) -> Unit) {
    val step = state.tutorialStep
    val isLast = step >= 4
    val logo = rememberLogoEntrance()
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.tutorial_step, step + 1),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                if (!isLast) TextButton(onClick = onSkip) { Text(stringResource(R.string.skip)) }
            }
            AnimatedProgressBar(
                progress = (step + 1) / 5f,
                modifier = Modifier.padding(horizontal = Spacing.lg),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // The brand logo, at its natural square ratio, before the title and never behind text.
                Image(
                    painter = painterResource(R.drawable.liones_gem_tool_logo),
                    contentDescription = stringResource(R.string.logo_content_description),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(Sizes.logoLarge)
                        .graphicsLayer {
                            alpha = logo.value
                            val scale = 0.9f + 0.1f * logo.value
                            scaleX = scale
                            scaleY = scale
                        },
                )
                Text(
                    stringResource(R.string.welcome_title),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    stringResource(R.string.welcome_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                AnimatedContent(
                    targetState = step,
                    transitionSpec = { fadeIn(tween(Motion.MEDIUM)) togetherWith fadeOut(tween(Motion.SHORT)) },
                    label = "tutorialStep",
                ) { shown ->
                    BrandCard(tone = Tone.NEUTRAL) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            IconBadge(tutorialIcon(shown), tone = if (shown == 4) Tone.GOLD else Tone.ACCENT)
                            Text(stringResource(tutorialTitleRes(shown)), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        }
                        Text(stringResource(tutorialTextRes(shown)), style = MaterialTheme.typography.bodyLarge)
                    }
                }
                StatusChip(stringResource(R.string.offline_badge), tone = Tone.INFO, icon = Icons.Filled.CheckCircle)
            }
            // A stable footer above the navigation bar and the keyboard.
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, tonalElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (step > 0) {
                        SecondaryButton(
                            text = stringResource(R.string.back),
                            onClick = { onStep(step - 1) },
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    PrimaryButton(
                        text = stringResource(if (isLast) R.string.start else R.string.next),
                        onClick = { if (isLast) onFinish() else onStep(step + 1) },
                        icon = if (isLast) Icons.Filled.CheckCircle else Icons.AutoMirrored.Filled.ArrowForward,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private fun tutorialIcon(step: Int): ImageVector = when (step) {
    0 -> Icons.Filled.Diamond
    1 -> Icons.Filled.Flag
    2 -> Icons.Filled.Tune
    3 -> Icons.Filled.Event
    else -> Icons.Filled.Insights
}


private fun Context.messageFor(key: String): String = when (key) {
    "saved" -> getString(R.string.saved)
    "calculated" -> getString(R.string.calculated)
    "saving" -> getString(R.string.saving)
    "invalid_amount" -> getString(R.string.invalid_input)
    "save_error" -> getString(R.string.save_error)
    "source_exists" -> getString(R.string.source_exists)
    "INVALID_DATE_RANGE" -> getString(R.string.invalid_date_range_error)
    "NEGATIVE_CURRENT_DIAMONDS", "NEGATIVE_TARGET_DIAMONDS", "NEGATIVE_AMOUNT",
    "DUPLICATE_SOURCE_ID", "INVALID_SOURCE_ID", "INVALID_LOGIN_CYCLE", "INVALID_EVENT",
    "OVERFLOW", "INVALID_INPUT" -> getString(R.string.invalid_input)
    else -> getString(R.string.save_error)
}

private fun tutorialTitleRes(step: Int): Int = when (step) {
    0 -> R.string.tutorial_1_title
    1 -> R.string.tutorial_2_title
    2 -> R.string.tutorial_3_title
    3 -> R.string.tutorial_4_title
    else -> R.string.tutorial_5_title
}

private fun tutorialTextRes(step: Int): Int = when (step) {
    0 -> R.string.tutorial_1_text
    1 -> R.string.tutorial_2_text
    2 -> R.string.tutorial_3_text
    3 -> R.string.tutorial_4_text
    else -> R.string.tutorial_5_text
}
