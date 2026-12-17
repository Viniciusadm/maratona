package com.archieapps.maratona.ui.feature.login

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.archieapps.maratona.ui.design.Blush
import com.archieapps.maratona.ui.design.DangerRed
import com.archieapps.maratona.ui.design.Splash
import com.archieapps.maratona.ui.design.SplashGlow
import com.archieapps.maratona.ui.design.StoryBodyStyle
import com.archieapps.maratona.ui.design.StoryTitleStyle
import com.archieapps.maratona.ui.design.VioletInk
import com.archieapps.maratona.ui.design.VioletLight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.archieapps.maratona.R
import com.archieapps.maratona.core.data.AuthRepository
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.maratonaViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginState(
    val cookie: String = "",
    val sending: Boolean = false,
    val message: String? = null,
)

class LoginViewModel(private val auth: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(LoginState())
    val state: StateFlow<LoginState> = _state.asStateFlow()

    fun onCookie(value: String) = _state.update { it.copy(cookie = value, message = null) }

    fun signIn() {
        val raw = _state.value.cookie
        if (_state.value.sending || raw.isBlank()) return
        _state.update { it.copy(sending = true, message = null) }
        viewModelScope.launch {
            val ok = runCatching { auth.signInWithCookie(raw) }.getOrDefault(false)
            _state.update {
                it.copy(sending = false, message = if (ok) null else "Essa sessão não é válida. Entre de novo no site e copie o cookie outra vez.")
            }
        }
    }
}

@Composable
fun LoginScreen(modifier: Modifier = Modifier) {
    val viewModel = maratonaViewModel { LoginViewModel(it.auth) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val glass = Color.White.copy(alpha = 0.06f)
    val glassBorder = Color.White.copy(alpha = 0.12f)
    val soft = VioletInk.copy(alpha = 0.85f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(SplashGlow, Splash, Splash))),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.space24, vertical = Dimens.space32),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.space16),
        ) {
            Image(
                painter = painterResource(R.drawable.logo_maratona),
                contentDescription = "Maratona",
                modifier = Modifier.padding(top = Dimens.space32).width(176.dp),
            )
            Text(
                "sua estante, sem complicação",
                style = StoryTitleStyle,
                color = Blush,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = Dimens.space16),
            )
            Text(
                "Entre com a sessão da sua conta do maratona.app e continue de onde parou.",
                style = StoryBodyStyle,
                color = soft,
                textAlign = TextAlign.Center,
            )
            Column(
                modifier = Modifier
                    .padding(top = Dimens.space16)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(glass)
                    .border(1.dp, glassBorder, RoundedCornerShape(16.dp))
                    .padding(Dimens.space16),
                verticalArrangement = Arrangement.spacedBy(Dimens.space12),
            ) {
                Text(
                    "No navegador do computador, com o maratona.app aberto e logado, copie o valor do cookie ${AuthRepository.SESSION_COOKIE} (DevTools → Aplicativo → Cookies).",
                    style = MaterialTheme.typography.bodySmall,
                    color = soft,
                )
                OutlinedTextField(
                    value = state.cookie,
                    onValueChange = viewModel::onCookie,
                    placeholder = { Text("Cole o cookie aqui") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VioletLight,
                        unfocusedBorderColor = glassBorder,
                        cursorColor = VioletLight,
                        focusedContainerColor = Color.Black.copy(alpha = 0.18f),
                        unfocusedContainerColor = Color.Black.copy(alpha = 0.18f),
                        focusedTextColor = Blush,
                        unfocusedTextColor = Blush,
                        focusedPlaceholderColor = soft.copy(alpha = 0.6f),
                        unfocusedPlaceholderColor = soft.copy(alpha = 0.6f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = viewModel::signIn,
                    enabled = state.cookie.isNotBlank() && !state.sending,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Blush,
                        contentColor = Splash,
                        disabledContainerColor = Color.White.copy(alpha = 0.12f),
                        disabledContentColor = soft.copy(alpha = 0.6f),
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    if (state.sending) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Splash)
                    else Text("Entrar", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
                state.message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = DangerRed) }
            }
        }
    }
}
