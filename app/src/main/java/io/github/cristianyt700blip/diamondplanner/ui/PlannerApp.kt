package io.github.cristianyt700blip.diamondplanner.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.cristianyt700blip.diamondplanner.PlannerUiState
import io.github.cristianyt700blip.diamondplanner.PlannerViewModel
import io.github.cristianyt700blip.diamondplanner.R
import io.github.cristianyt700blip.diamondplanner.domain.AdvancedEventSource
import io.github.cristianyt700blip.diamondplanner.domain.CustomDailySource
import io.github.cristianyt700blip.diamondplanner.domain.CustomOneTimeSource
import io.github.cristianyt700blip.diamondplanner.domain.CustomWeeklySource
import io.github.cristianyt700blip.diamondplanner.domain.DailyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.DiamondSource
import io.github.cristianyt700blip.diamondplanner.domain.EventCategory
import io.github.cristianyt700blip.diamondplanner.domain.KnighthoodLoginSource
import io.github.cristianyt700blip.diamondplanner.domain.LoginCycleSource
import io.github.cristianyt700blip.diamondplanner.domain.LoginRewardSource
import io.github.cristianyt700blip.diamondplanner.domain.OneTimeEventSource
import io.github.cristianyt700blip.diamondplanner.domain.RecurrenceType
import io.github.cristianyt700blip.diamondplanner.domain.SourceIcon
import io.github.cristianyt700blip.diamondplanner.domain.SpecialLoginSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyCalculationMode
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyPvpSource
import java.time.LocalDate

private enum class Destination { FLOW, SOURCES, EVENTS, SETTINGS }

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
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = destination == Destination.FLOW, onClick = { destination = Destination.FLOW }, icon = { Icon(Icons.Default.Home, stringResource(R.string.flow_tab)) }, label = { Text(stringResource(R.string.flow_tab)) })
                NavigationBarItem(selected = destination == Destination.SOURCES, onClick = { destination = Destination.SOURCES }, icon = { Icon(Icons.Default.Star, stringResource(R.string.sources)) }, label = { Text(stringResource(R.string.sources)) })
                NavigationBarItem(selected = destination == Destination.EVENTS, onClick = { destination = Destination.EVENTS }, icon = { Icon(Icons.Default.Event, stringResource(R.string.events)) }, label = { Text(stringResource(R.string.events)) })
                NavigationBarItem(selected = destination == Destination.SETTINGS, onClick = { destination = Destination.SETTINGS }, icon = { Icon(Icons.Default.Settings, stringResource(R.string.settings)) }, label = { Text(stringResource(R.string.settings)) })
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Surface(Modifier.fillMaxSize().padding(padding)) {
            when (destination) {
                // The guided flow is the main screen; the other tabs stay available for advanced editing.
                Destination.FLOW -> GuidedFlowScreen(state, viewModel)
                Destination.SOURCES -> SourcesScreen(state, viewModel)
                Destination.EVENTS -> EventsScreen(state, viewModel)
                Destination.SETTINGS -> SettingsScreen(state, viewModel, context)
            }
        }
    }
}

/**
 * The tutorial.
 *
 * The content scrolls so it fits a small screen, and the navigation footer sits above the system
 * navigation bar, so "Omitir" and "Siguiente" are never hidden behind it. The last step says
 * "Empezar" instead of "Siguiente".
 */
@Composable
private fun TutorialScreen(state: PlannerUiState, onSkip: () -> Unit, onFinish: () -> Unit, onStep: (Int) -> Unit) {
    val step = state.tutorialStep
    val isLast = step >= 4
    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // The brand logo, at its natural square ratio, before the title and never behind text.
            Image(
                painter = painterResource(R.drawable.liones_gem_tool_logo),
                contentDescription = stringResource(R.string.logo_content_description),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(120.dp)
                    .align(Alignment.CenterHorizontally),
            )
            Text(stringResource(R.string.welcome_title), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.welcome_message), style = MaterialTheme.typography.bodyLarge)
            LinearProgressIndicator(progress = { (step + 1) / 5f }, modifier = Modifier.fillMaxWidth())
            Text(stringResource(R.string.tutorial_step, step + 1), style = MaterialTheme.typography.labelLarge)
            Text(stringResource(tutorialTitleRes(step)), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(tutorialTextRes(step)), style = MaterialTheme.typography.bodyLarge)
        }
        // A stable footer above the navigation bar and the keyboard.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onSkip) { Text(stringResource(R.string.skip)) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (step > 0) {
                    OutlinedButton(onClick = { onStep(step - 1) }) {
                        Icon(Icons.Default.ArrowBack, stringResource(R.string.back))
                        Text(stringResource(R.string.back))
                    }
                }
                Button(onClick = { if (isLast) onFinish() else onStep(step + 1) }) {
                    Text(stringResource(if (isLast) R.string.start else R.string.next))
                    Icon(Icons.Default.ArrowForward, stringResource(R.string.next))
                }
            }
        }
    }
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
