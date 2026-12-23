package dev.habita.app.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.habita.app.core.theme.HabitaTheme
import dev.habita.app.core.ui.HabitaScreen
import dev.habita.app.core.ui.LocalMascot
import dev.habita.app.core.ui.ScreenTransition
import dev.habita.app.core.update.UpdateState
import dev.habita.app.feature.auth.LoginScreen
import dev.habita.app.feature.expense.ExpenseScreen
import dev.habita.app.feature.food.FoodScreen
import dev.habita.app.feature.gym.GymScreen
import dev.habita.app.feature.routine.RoutineScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * The app: the login screen without a token (when login is on), otherwise home and the features
 * opened from it.
 * [onDarkThemeChange] lets the platform match its system bars to the theme.
 */
@Composable
fun ComposeApp(app: HabitaApp, onDarkThemeChange: (Boolean) -> Unit = {}) {
    val settings = app.core.settings
    val token by settings.token.collectAsStateWithLifecycle()
    val darkTheme by settings.darkTheme.collectAsStateWithLifecycle()
    val accent by settings.accent.collectAsStateWithLifecycle()
    val styleColour by settings.styleColour.collectAsStateWithLifecycle()
    val mascot by settings.mascot.collectAsStateWithLifecycle()
    val update by (app.updates?.state ?: noUpdates).collectAsStateWithLifecycle()
    val gymToday by app.gym.today.collectAsStateWithLifecycle(null)
    val expenseToday by app.expense.today.collectAsStateWithLifecycle(null)
    val routineToday by app.routine.today.collectAsStateWithLifecycle(null)
    val foodToday by app.food.today.collectAsStateWithLifecycle(null)
    val foodRequest by app.food.openRequest.collectAsStateWithLifecycle()
    val expenseRequest by app.expense.openRequest.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    // The greeting and date, checked every minute so an app left open moves on after midnight.
    val clock by produceState(currentHour() to todayLabel()) {
        while (true) {
            delay(60_000)
            value = currentHour() to todayLabel()
        }
    }
    val scope = rememberCoroutineScope()

    // Some styles are dark in light mode too, so the bars follow the page, not the mode.
    val darkPage = accent.palette(darkTheme).isDark
    LaunchedEffect(darkPage) { onDarkThemeChange(darkPage) }
    // Changes from other devices arrive live while the app is on screen, not in the background.
    LifecycleStartEffect(app.core.live) {
        app.core.live.setInUse(true)
        app.updates?.onForeground()
        onStopOrDispose { app.core.live.setInUse(false) }
    }
    val loggedOut = token == null && app.core.config.loginEnabled
    LaunchedEffect(loggedOut) { if (loggedOut) screen = Screen.Home }
    // A payment notification was tapped: the expense screen takes the request from here.
    LaunchedEffect(expenseRequest) { if (expenseRequest != null) screen = Screen.Expense }
    // The refill notification was tapped: food takes the request from here.
    LaunchedEffect(foodRequest) { if (foodRequest != null) screen = Screen.Food }

    HabitaTheme(darkTheme, accent, styleColour) {
        // Every screen's Pip checks this, so the one switch shows or hides Pip everywhere.
        CompositionLocalProvider(LocalMascot provides mascot) {
            // Home is the root: opening a feature slides forward, leaving it slides back.
            // The two screens fade through each other, so the theme's background sits behind them;
            // otherwise the window's white shows through and dark mode flashes on every switch.
            ScreenTransition(
                target = if (loggedOut) null else screen,
                isForward = { from, to -> from == null || (from == Screen.Home && to != null) },
                modifier = Modifier.fillMaxSize().background(HabitaTheme.colors.background),
            ) { current ->
                when (current) {
                    null -> LoginScreen(app.core)
                    Screen.Home -> HabitaScreen {
                        HomeScreen(
                            userName = app.core.config.userName,
                            hour = clock.first,
                            dateLabel = clock.second,
                            darkTheme = darkTheme,
                            accent = accent,
                            styleColour = styleColour,
                            mascot = mascot,
                            gym = gymToday,
                            expense = expenseToday,
                            routine = routineToday,
                            food = foodToday,
                            update = update,
                            onInstallUpdate = { app.updates?.install() },
                            onDarkTheme = settings::setDarkTheme,
                            onAccent = settings::setAccent,
                            onStyleColour = { settings.setStyleColour(accent, it) },
                            onMascot = settings::setMascot,
                            onStartWorkout = { workoutId ->
                                app.gym.requestOpen(workoutId)
                                screen = Screen.Gym
                            },
                            onOpenGym = { screen = Screen.Gym },
                            onOpenRoutine = { screen = Screen.Routine },
                            onOpenFood = { screen = Screen.Food },
                            onOpenRecipe = { mealId ->
                                app.food.requestOpen(mealId = mealId)
                                screen = Screen.Food
                            },
                            onFoodRefill = {
                                app.food.requestOpen(refill = true)
                                screen = Screen.Food
                            },
                            onRoutineDone = { taskId -> scope.launch { app.routine.markDone(taskId) } },
                            onOpenExpense = { screen = Screen.Expense },
                            onAddExpense = {
                                app.expense.requestAdd()
                                screen = Screen.Expense
                            },
                        )
                    }
                    Screen.Gym -> GymScreen(app.gym, onExit = { screen = Screen.Home })
                    Screen.Expense -> ExpenseScreen(app.expense, onExit = { screen = Screen.Home })
                    Screen.Routine -> RoutineScreen(app.routine, onExit = { screen = Screen.Home })
                    Screen.Food -> FoodScreen(app.food, onExit = { screen = Screen.Home })
                }
            }
        }
    }
}

private enum class Screen { Home, Gym, Expense, Routine, Food }

/** Platforms without an installer (iOS, desktop run from source) never have an update to show. */
private val noUpdates: StateFlow<UpdateState> = MutableStateFlow(UpdateState.None)