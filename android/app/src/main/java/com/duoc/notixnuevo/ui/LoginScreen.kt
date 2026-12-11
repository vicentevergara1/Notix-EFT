package com.duoc.notixnuevo.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.duoc.notixnuevo.R
import com.duoc.notixnuevo.viewmodel.NotixViewModel

@Composable
fun LoginScreen(vm: NotixViewModel) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        BoxWithConstraints(Modifier.widthIn(max = 900.dp).fillMaxSize().padding(16.dp)) {
            val horizontal = maxWidth >= 640.dp
            val altura = maxHeight
            Box(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = altura),
                contentAlignment = Alignment.Center
            ) {
                Surface(color = Color.White, shape = RoundedCornerShape(24.dp)) {
                    if (horizontal) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Marca(Modifier.weight(1f))
                            FormularioCuenta(vm, Modifier.weight(1f))
                        }
                    } else {
                        Column {
                            Marca(Modifier.fillMaxWidth())
                            FormularioCuenta(vm, Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Marca(modifier: Modifier) {
    Column(
        modifier.background(Brush.linearGradient(listOf(TintaNotix, VerdeNotix))).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(color = Color.White, shape = RoundedCornerShape(14.dp)) {
            Image(
                painterResource(R.drawable.ic_notaria_logo), contentDescription = null,
                modifier = Modifier.size(54.dp).padding(7.dp)
            )
        }
        Text(
            "Notix",
            style = MaterialTheme.typography.displaySmall,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text("Tus trámites notariales en un solo lugar", color = Color(0xFFD8ECE1))
    }
}

@Composable
private fun FormularioCuenta(vm: NotixViewModel, modifier: Modifier) {
    var registro by rememberSaveable { mutableStateOf(false) }
    var nombre by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var mostrar by remember { mutableStateOf(false) }
    val estado = vm.estado
    val focus = LocalFocusManager.current

    fun enviar() {
        focus.clearFocus()
        if (registro) vm.registro(nombre, correo, password) else vm.login(correo, password)
    }

    Column(modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (registro) "Crea tu cuenta" else "Inicia sesión", style = MaterialTheme.typography.headlineSmall)
        if (registro) {
            OutlinedTextField(
                nombre, { nombre = it },
                label = { Text("Nombre completo") },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )
        }
        OutlinedTextField(
            correo, { correo = it },
            label = { Text("Correo electrónico") },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
        )
        OutlinedTextField(
            password, { password = it },
            label = { Text("Contraseña") },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { enviar() }),
            visualTransformation = if (mostrar) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = { TextButton(onClick = { mostrar = !mostrar }) { Text(if (mostrar) "Ocultar" else "Ver") } }
        )
        if (estado.cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (estado.mensaje.isNotBlank()) {
            Text(estado.mensaje, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        Button(
            onClick = ::enviar,
            enabled = !estado.cargando,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text(if (registro) "Crear cuenta" else "Ingresar") }
        TextButton(
            onClick = { registro = !registro; password = ""; mostrar = false; vm.limpiarMensaje() },
            enabled = !estado.cargando
        ) { Text(if (registro) "Ya tengo una cuenta" else "Crear una cuenta Persona") }
        Text("Demostración académica. Usa datos ficticios.", style = MaterialTheme.typography.bodySmall)
    }
}
