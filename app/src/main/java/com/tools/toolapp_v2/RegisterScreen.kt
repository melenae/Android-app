package com.tools.toolapp_v2

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun RegisterScreen(
    onRegistered: (Users, accessToken: String?) -> Unit,
    onBackToLogin: () -> Unit = {}
) {
    val context = LocalContext.current
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var serverResponse by rememberSaveable { mutableStateOf("") }
    var info by rememberSaveable { mutableStateOf<String?>(null) }
    var loading by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = "Регистрация", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(24.dp))
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it; error = null; info = null; serverResponse = "" },
                label = { Text("Имя") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it; error = null; info = null; serverResponse = "" },
                label = { Text("Email") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; error = null; info = null; serverResponse = "" },
                label = { Text("Пароль") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it; error = null; info = null; serverResponse = "" },
                label = { Text("Повторите пароль") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            info?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    if (loading) return@Button
                    val n = displayName.trim()
                    val e = email.trim()
                    when {
                        n.isBlank() -> { error = "Введите имя."; return@Button }
                        e.isBlank() -> { error = "Введите email."; return@Button }
                        password.length < 6 -> { error = "Пароль должен содержать минимум 6 символов."; return@Button }
                        password != confirmPassword -> { error = "Пароли не совпадают."; return@Button }
                    }
                    error = null
                    info = null
                    serverResponse = ""
                    loading = true
                    scope.launch {
                        FileDebugLog.d(context, "SignUp attempt for=$e name=$n")
                        val result = SupabaseAuth.signUp(e, password, displayName = n)
                        loading = false
                        result.fold(
                            onSuccess = { signUpResult ->
                                FileDebugLog.d(context, "SignUp success for=${signUpResult.userEmail ?: e}")
                                serverResponse = if (BuildConfig.DEBUG) signUpResult.rawJson else "Регистрация выполнена."
                                val userEmail = signUpResult.userEmail ?: e
                                val userId = signUpResult.userId ?: userDisplayId(n, userEmail)
                                val user = Users(id = userId, login = userEmail, password = "", displayName = n, email = userEmail)
                                if (signUpResult.accessToken.isNullOrBlank() || signUpResult.requiresEmailConfirmation) {
                                    info = "Аккаунт создан. Подтвердите email и затем войдите."
                                } else {
                                    info = "Регистрация успешна. Вход выполнен автоматически."
                                    onRegistered(user, signUpResult.accessToken)
                                }
                            },
                            onFailure = { ex ->
                                FileDebugLog.d(context, "SignUp failure for=$e", ex)
                                val body = (ex as? SupabaseAuthException)?.responseBody
                                val details = if (BuildConfig.DEBUG) body?.takeIf { it.isNotBlank() } ?: (ex.message ?: "Ошибка регистрации") else ex.message ?: "Ошибка регистрации"
                                error = details
                                serverResponse = details
                            }
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !loading
            ) {
                if (loading) CircularProgressIndicator(Modifier.padding(8.dp)) else Text("Зарегистрироваться")
            }
            TextButton(onClick = onBackToLogin, enabled = !loading) { Text("Уже есть аккаунт? Войти") }
            if (serverResponse.isNotBlank()) {
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = serverResponse,
                    onValueChange = {},
                    label = { Text("Ответ сервера") },
                    readOnly = true,
                    minLines = 6,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp)
                )
            }
        }
    }
}
