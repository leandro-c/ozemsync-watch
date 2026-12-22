package com.ozemsync.watch

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Picker
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.rememberPickerState
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val WEIGHT_STEP = 0.5
private const val MAX_WEIGHT = 400
private const val FIRST_WEIGHT = 20.0
private const val MAX_REPS = 60

private val number = DecimalFormat("0.#", DecimalFormatSymbols(Locale.forLanguageTag("es")))

@Composable
fun WatchApp(state: WatchState) {
    when (state) {
        WatchState.Loading -> Message("Cargando…")
        WatchState.NoSession -> Message("Empieza la sesión en el móvil y aparecerá aquí.")
        WatchState.Outdated -> Message("Actualiza OzemSync en el móvil y en el reloj.")
        WatchState.Failed -> Message("No se pudo leer la sesión. Vuelve a abrir la app.")
        is WatchState.Training -> Training(state.session)
    }
}

/** Relojes de 40 mm o menos. */
@Composable
private fun isSmall() = LocalConfiguration.current.screenWidthDp < 210

@Composable
private fun buttonHeight() = if (isSmall()) 42.dp else 52.dp

@Composable
private fun Screen(showTime: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    val scroll = rememberScrollState()
    val side = (LocalConfiguration.current.screenWidthDp * 0.1f).dp
    ScreenScaffold(scrollState = scroll, timeText = if (showTime) null else ({})) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = side, vertical = if (isSmall()) 22.dp else 28.dp),
            verticalArrangement = Arrangement.spacedBy(if (isSmall()) 3.dp else 6.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}

@Composable
private fun Message(text: String) = Screen {
    Image(painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.size(56.dp))
    Text(text, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun Training(session: Session) {
    val step = session.current
    val secondsLeft = secondsLeft(session.rest)
    when {
        step == null -> Message("Has hecho todas las series. Termina la sesión en el móvil.")
        session.rest != null && secondsLeft > 0 -> Resting(session, step, session.rest, secondsLeft)
        else -> Working(session, step)
    }
}

@Composable
private fun secondsLeft(rest: Rest?): Int {
    var now by remember(rest) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(rest) {
        while (rest != null && now < rest.endsAt) {
            delay(200)
            now = System.currentTimeMillis()
        }
    }
    return if (rest == null) 0 else ((rest.endsAt - now + 999) / 1000).coerceAtLeast(0).toInt()
}

@Composable
private fun Resting(session: Session, step: Step, rest: Rest, secondsLeft: Int) {
    val context = LocalContext.current.applicationContext
    val action = rememberAction()
    val total = remember(rest) { secondsLeft.coerceAtLeast(1) }
    Box(Modifier.fillMaxSize()) {
        CircularProgressIndicator(
            progress = { secondsLeft / total.toFloat() },
            modifier = Modifier.fillMaxSize().padding(4.dp),
        )
        // El aro ocupa el borde, donde iría la hora.
        Screen(showTime = false) {
            Text("Descanso", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            Text(
                "%d:%02d".format(secondsLeft / 60, secondsLeft % 60),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.displayLarge,
            )
            Text(
                "${session.exercises[step.exercise].name}\n${reps(step)}",
                maxLines = if (isSmall()) 2 else 3,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
            )
            FilledTonalButton(
                modifier = Modifier.height(buttonHeight()),
                enabled = !action.running,
                onClick = { action.run { PhoneLink.skipRest(context, session, rest) } },
            ) { Text("Saltar") }
            Failure(action)
        }
    }
}

private enum class Editing { Weight, Reps }

@Composable
private fun Working(session: Session, step: Step) {
    val context = LocalContext.current.applicationContext
    val action = rememberAction()
    val exercise = session.exercises[step.exercise]
    var weight by remember(session.key, step.exercise, exercise.weight) { mutableStateOf(exercise.weight) }
    var reps by remember(session.key, step) { mutableStateOf(step.repsMax) }
    var editing by remember(session.key, step) { mutableStateOf<Editing?>(null) }

    when (editing) {
        Editing.Weight -> NumberPicker(
            label = "Peso (kg)",
            count = (MAX_WEIGHT / WEIGHT_STEP).toInt() + 1,
            initial = ((weight ?: FIRST_WEIGHT) / WEIGHT_STEP).toInt(),
            text = { number.format(it * WEIGHT_STEP) },
            onClose = { editing = null },
            onPick = { weight = it * WEIGHT_STEP },
        )
        Editing.Reps -> NumberPicker(
            label = "Repeticiones",
            count = MAX_REPS + 1,
            initial = reps,
            text = { "$it" },
            onClose = { editing = null },
            onPick = { reps = it },
        )
        null -> Screen {
            Text(
                exercise.name,
                modifier = Modifier.padding(horizontal = 14.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                "${step.label} · ${reps(step)}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Value(weight?.let { "${number.format(it)} kg" } ?: "Peso", Modifier.weight(1.3f)) { editing = Editing.Weight }
                Value("× $reps", Modifier.weight(1f)) { editing = Editing.Reps }
            }
            val ready = weight
            Button(
                // Más estrecho que la fila de arriba: aquí la pantalla redonda ya se cierra.
                modifier = Modifier.fillMaxWidth(0.8f).height(buttonHeight()),
                enabled = !action.running,
                onClick = {
                    if (ready == null) {
                        editing = Editing.Weight
                    } else {
                        action.run { PhoneLink.mark(context, session, step, ready, reps) }
                    }
                },
            ) {
                Text(if (ready == null) "Pon el peso" else "Hecha", Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
            Failure(action)
        }
    }
}

@Composable
private fun Value(text: String, modifier: Modifier, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, modifier = modifier.height(buttonHeight())) {
        Text(text, Modifier.fillMaxWidth(), maxLines = 1, textAlign = TextAlign.Center)
    }
}

@Composable
private fun NumberPicker(
    label: String,
    count: Int,
    initial: Int,
    text: (Int) -> String,
    onClose: () -> Unit,
    onPick: (Int) -> Unit,
) {
    val state = rememberPickerState(count, initial.coerceIn(0, count - 1), shouldRepeatOptions = false)
    BackHandler(onBack = onClose)
    ScreenScaffold {
        Column(
            modifier = Modifier.fillMaxSize().padding(top = 28.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            Picker(
                state = state,
                contentDescription = { "$label: ${text(state.selectedOptionIndex)}" },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { option ->
                Text(
                    text(option),
                    color = if (option == state.selectedOptionIndex) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    style = MaterialTheme.typography.displaySmall,
                )
            }
            Spacer(Modifier.height(4.dp))
            Button(onClick = {
                onPick(state.selectedOptionIndex)
                onClose()
            }) { Text("Listo") }
        }
    }
}

private fun reps(step: Step) =
    if (step.repsMin == step.repsMax) "${step.repsMax}\u00A0reps" else "${step.repsMin}–${step.repsMax}\u00A0reps"

/** Una acción a la vez; si falla, se dice en pantalla en lugar de perder la serie sin avisar. */
private class Action(private val launch: (suspend () -> Unit) -> Unit) {
    var running by mutableStateOf(false)
    var failed by mutableStateOf(false)

    fun run(block: suspend () -> Unit) {
        if (running) return
        running = true
        failed = false
        launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failed = true
            } finally {
                running = false
            }
        }
    }
}

@Composable
private fun rememberAction(): Action {
    val scope = rememberCoroutineScope()
    return remember(scope) { Action { block -> scope.launch { block() } } }
}

@Composable
private fun Failure(action: Action) {
    if (action.failed) {
        Text("No se guardó. Prueba otra vez.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
}
