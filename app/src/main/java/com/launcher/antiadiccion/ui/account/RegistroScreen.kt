package com.launcher.antiadiccion.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.launcher.antiadiccion.R
import com.launcher.antiadiccion.domain.account.CampoRegistro
import com.launcher.antiadiccion.domain.account.Genero
import com.launcher.antiadiccion.presentation.account.RegistroEstado
import com.launcher.antiadiccion.presentation.account.RegistroUiState
import com.launcher.antiadiccion.presentation.account.UsernameEstado
import com.launcher.antiadiccion.ui.components.LauncherScreenHeader
import com.launcher.antiadiccion.ui.theme.LauncherTokens
import java.util.Locale

@Composable
fun RegistroScreen(
    state: RegistroUiState,
    onFieldChange: (CampoRegistro, String) -> Unit,
    onGenderSelected: (Genero) -> Unit,
    onCountrySelected: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onUsernameFocusLost: () -> Unit,
    onRegister: () -> Unit,
    onGoSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val loading = state.estado == RegistroEstado.CARGANDO
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = LauncherTokens.Spacing.standard)
            .padding(bottom = LauncherTokens.Spacing.large),
        verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small),
    ) {
        LauncherScreenHeader(
            title = stringResource(R.string.register_title),
            eyebrow = stringResource(R.string.register_eyebrow),
            subtitle = stringResource(R.string.register_subtitle),
        )
        AccountTextField(
            label = stringResource(R.string.register_first_name),
            value = state.nombre,
            onValueChange = { onFieldChange(CampoRegistro.NOMBRE, it) },
            error = state.errores[CampoRegistro.NOMBRE],
            enabled = !loading,
        )
        AccountTextField(
            label = stringResource(R.string.register_last_name),
            value = state.apellido,
            onValueChange = { onFieldChange(CampoRegistro.APELLIDO, it) },
            error = state.errores[CampoRegistro.APELLIDO],
            enabled = !loading,
        )
        AccountTextField(
            label = stringResource(R.string.register_username),
            value = state.username,
            onValueChange = { onFieldChange(CampoRegistro.USERNAME, it) },
            error = state.errores[CampoRegistro.USERNAME],
            supportingText = when (state.usernameEstado) {
                UsernameEstado.DISPONIBLE -> stringResource(R.string.register_username_available)
                UsernameEstado.COMPROBANDO -> stringResource(R.string.register_username_checking)
                else -> stringResource(R.string.register_username_hint)
            },
            enabled = !loading,
        )
        TextButton(
            onClick = onUsernameFocusLost,
            enabled = !loading && state.username.isNotBlank(),
        ) {
            Text(stringResource(R.string.register_username_check))
        }
        GenderSelector(state.genero, state.errores.containsKey(CampoRegistro.GENERO), !loading, onGenderSelected)
        CountrySelector(state.pais, state.errores.containsKey(CampoRegistro.PAIS), !loading, onCountrySelected)
        AccountTextField(
            label = stringResource(R.string.register_birth_date),
            value = state.fechaNacimiento,
            onValueChange = { onFieldChange(CampoRegistro.FECHA_NACIMIENTO, it) },
            error = state.errores[CampoRegistro.FECHA_NACIMIENTO],
            supportingText = stringResource(R.string.register_birth_date_hint),
            keyboardType = KeyboardType.Number,
            enabled = !loading,
        )
        AccountTextField(
            label = stringResource(R.string.account_email_label),
            value = state.correo,
            onValueChange = { onFieldChange(CampoRegistro.CORREO, it) },
            error = state.errores[CampoRegistro.CORREO],
            keyboardType = KeyboardType.Email,
            enabled = !loading,
        )
        AccountTextField(
            label = stringResource(R.string.account_password_label),
            value = state.contrasena,
            onValueChange = { onFieldChange(CampoRegistro.CONTRASENA, it) },
            error = state.errores[CampoRegistro.CONTRASENA],
            enabled = !loading,
            password = true,
            passwordVisible = state.contrasenaVisible,
            onTogglePasswordVisibility = onTogglePasswordVisibility,
        )
        AccountTextField(
            label = stringResource(R.string.account_confirm_password_label),
            value = state.confirmacion,
            onValueChange = { onFieldChange(CampoRegistro.CONFIRMACION, it) },
            error = state.errores[CampoRegistro.CONFIRMACION],
            imeAction = ImeAction.Done,
            enabled = !loading,
            password = true,
            passwordVisible = state.contrasenaVisible,
            onTogglePasswordVisibility = onTogglePasswordVisibility,
        )
        when (state.estado) {
            RegistroEstado.CARGANDO -> AccountLoadingRow(stringResource(R.string.register_loading))
            RegistroEstado.SIN_CONEXION -> AccountNotice(stringResource(R.string.account_offline_notice))
            RegistroEstado.ERROR -> AccountNotice(stringResource(R.string.register_error_generic))
            RegistroEstado.VACIO, RegistroEstado.CON_DATOS -> Unit
        }
        Button(onClick = onRegister, enabled = !loading, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.register_action))
        }
        TextButton(onClick = onGoSignIn, enabled = !loading, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.register_to_signin))
        }
    }
}

@Composable
private fun GenderSelector(
    selected: Genero?,
    hasError: Boolean,
    enabled: Boolean,
    onSelected: (Genero) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small)) {
        Text(stringResource(R.string.register_gender), style = MaterialTheme.typography.labelLarge)
        Genero.entries.forEach { gender ->
            FilterChip(
                selected = gender == selected,
                onClick = { onSelected(gender) },
                enabled = enabled,
                label = { Text(stringResource(gender.labelRes())) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (hasError) {
            Text(
                stringResource(R.string.field_error_required),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun CountrySelector(
    selectedCode: String,
    hasError: Boolean,
    enabled: Boolean,
    onSelected: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val countries = remember {
        @Suppress("DEPRECATION")
        Locale.getISOCountries()
            .map { code -> code to Locale("", code).getDisplayCountry() }
            .sortedBy { it.second }
    }
    val label = countries.firstOrNull { it.first == selectedCode }?.second
        ?: stringResource(R.string.register_country)
    Column(verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small)) {
        OutlinedButton(
            onClick = { expanded = true },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(label)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            countries.forEach { (code, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onSelected(code)
                        expanded = false
                    },
                )
            }
        }
        if (hasError) {
            Text(
                stringResource(R.string.field_error_required),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

private fun Genero.labelRes(): Int = when (this) {
    Genero.FEMENINO -> R.string.gender_female
    Genero.MASCULINO -> R.string.gender_male
    Genero.OTRO -> R.string.gender_other
    Genero.PREFIERO_NO_DECIR -> R.string.gender_prefer_not_to_say
}
