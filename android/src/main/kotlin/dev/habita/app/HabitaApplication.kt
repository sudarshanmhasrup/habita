package dev.habita.app

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import dev.habita.app.compose.HabitaApp
import dev.habita.app.core.AppConfig
import dev.habita.app.core.data.AndroidDatabaseFactory
import dev.habita.app.core.update.UpdateState
import dev.habita.app.feature.expense.ExpenseFeature
import dev.habita.app.feature.expense.android.ExpenseHost
import dev.habita.app.feature.expense.android.MoneyReminder
import dev.habita.app.feature.food.FoodFeature
import dev.habita.app.feature.food.android.FoodHost
import dev.habita.app.feature.food.android.RefillReminder
import dev.habita.app.feature.gym.GymFeature
import dev.habita.app.feature.gym.android.GymHost
import dev.habita.app.feature.gym.android.WaistReminder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HabitaApplication : Application(), ExpenseHost, GymHost, FoodHost {
    /** Created on first use and kept for the life of the process. */
    val app: HabitaApp by lazy {
        HabitaApp(
            config = AppConfig(
                serverUrl = BuildConfig.SERVER_URL,
                userName = BuildConfig.USER_NAME,
                loginEnabled = BuildConfig.LOGIN_ENABLED,
            ),
            databases = AndroidDatabaseFactory(this),
            installer = AndroidAppInstaller(this),
        )
    }

    override fun onCreate() {
        super.onCreate()
        WaistReminder.schedule(this)
        RefillReminder.schedule(this)
        MoneyReminder.schedule(this)
        UpdateNotifier.schedule(this)
        announceUpdatesInBackground()
        PushRegistration.start(app.core)
    }

    /**
     * The server says a new build is out while the app runs. With no screen open, that becomes a
     * notification; with one open, the update card already shows it.
     */
    private fun announceUpdatesInBackground() {
        var open = 0
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                open++
                UpdateNotifier.dismiss(this@HabitaApplication)
            }

            override fun onActivityStopped(activity: Activity) {
                open--
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            app.updates?.state?.collect { state ->
                if (state is UpdateState.Available && open == 0) UpdateNotifier.announce(this@HabitaApplication, state.release)
            }
        }
    }

    override val expense: ExpenseFeature get() = app.expense

    override val gym: GymFeature get() = app.gym

    override val food: FoodFeature get() = app.food

    override val notificationIcon: Int = R.drawable.ic_launcher_monochrome

    override fun launchIntent(context: Context): Intent =
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
}