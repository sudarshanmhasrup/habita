package dev.habita.app.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.habita.app.core.Core
import dev.habita.app.core.theme.HabitaTheme
import dev.habita.app.core.ui.appear
import dev.habita.app.core.ui.Gap
import dev.habita.app.core.ui.LocalMascot
import dev.habita.app.core.ui.Pip
import dev.habita.app.core.ui.PipMood
import dev.habita.app.core.ui.PipProp
import androidx.compose.foundation.layout.size
import dev.habita.app.core.ui.HText
import dev.habita.app.core.ui.HabitaScreen
import dev.habita.app.core.ui.LabeledField
import dev.habita.app.core.ui.PrimaryButton

/** Email and password only. Shown whenever there is no login token. */
@Composable
fun LoginScreen(core: Core) {
    val viewModel = viewModel { LoginViewModel(AuthRepository(core)) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    LoginContent(
        state = state,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onLogin = viewModel::login,
    )
}

@Composable
private fun LoginContent(
    state: LoginState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLogin: () -> Unit,
) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    HabitaScreen {
        // The form sits at the bottom, near the thumb, and scrolls when the keyboard leaves no room.
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val minHeight = maxHeight
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = minHeight)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Bottom,
            ) {
                // The wordmark arrives first, then the form, one part after another.
                if (LocalMascot.current) {
                    Pip(
                        mood = if (state.error != null) PipMood.WORRIED else PipMood.HAPPY,
                        modifier = Modifier.size(width = 76.dp, height = 84.dp).appear(0),
                        prop = PipProp.WAVE,
                    )
                    Gap(8.dp)
                }
                HText("habita", type.wordmark, modifier = Modifier.appear(0))
                Gap(8.dp)
                HText("Your personal space.", type.body, color = colors.muted, modifier = Modifier.appear(1))
                Gap(40.dp)
                LabeledField(
                    modifier = Modifier.appear(2),
                    label = "Email",
                    value = state.email,
                    onValueChange = onEmailChange,
                    enabled = !state.loading,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                )
                Gap(20.dp)
                LabeledField(
                    modifier = Modifier.appear(3),
                    label = "Password",
                    value = state.password,
                    onValueChange = onPasswordChange,
                    enabled = !state.loading,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onLogin() }),
                )
                Gap(12.dp)
                HText(state.error ?: "", type.caption, color = colors.error)
                Gap(16.dp)
                PrimaryButton(
                    text = if (state.loading) "Logging in…" else "Log in",
                    onClick = onLogin,
                    enabled = state.canSubmit,
                    modifier = Modifier.fillMaxWidth().appear(4),
                )
                Gap(16.dp)
                HText(
                    "Only you can sign in",
                    type.caption,
                    color = colors.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}