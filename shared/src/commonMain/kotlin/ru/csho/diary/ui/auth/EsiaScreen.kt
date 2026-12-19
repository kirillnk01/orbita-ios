package ru.csho.diary.ui.auth

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.csho.diary.core.AppConfig
import ru.csho.diary.ui.AppViewModel
import ru.orbita.shared.platform.PlatformEsiaWebView

@Composable
fun EsiaScreen(
    vm: AppViewModel,
    onClose: () -> Unit,
    onFailed: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад")
            }
            Text("Вход через Госуслуги", style = MaterialTheme.typography.titleMedium)
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.padding(start = 12.dp).then(Modifier),
                    strokeWidth = 2.dp,
                )
            }
        }
        error?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            PlatformEsiaWebView(
                startUrl = AppConfig.ESIA_START_URL,
                fallbackUrl = AppConfig.ESIA_FALLBACK_URL,
                onSid = { sid ->
                    if (!busy && sid.isNotBlank()) {
                        busy = true
                        scope.launch {
                            val outcome = vm.loginWithSid(sid)
                            busy = false
                            if (outcome.account != null) {
                                onClose()
                            } else {
                                val message = outcome.error ?: "Портал отклонил вход. Попробуйте ещё раз."
                                error = message
                                onFailed(message)
                            }
                        }
                    }
                },
                onError = { message ->
                    error = message
                },
                onClose = onClose,
            )
        }
    }
}
