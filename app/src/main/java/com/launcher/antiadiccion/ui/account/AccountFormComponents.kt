package com.launcher.antiadiccion.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.launcher.antiadiccion.R
import com.launcher.antiadiccion.domain.account.ErrorCampo
import com.launcher.antiadiccion.ui.theme.LauncherTokens

fun ErrorCampo.messageRes(): Int = when (this) {
    ErrorCampo.VACIO -> R.string.field_error_required
    ErrorCampo.USERNAME_FORMATO -> R.string.field_error_username_format
    ErrorCampo.USERNAME_NO_DISPONIBLE -> R.string.field_error_username_taken
    ErrorCampo.CORREO_INVALIDO -> R.string.field_error_email
    ErrorCampo.CONTRASENA_DEBIL -> R.string.field_error_password_weak
    ErrorCampo.CONFIRMACION_DISTINTA -> R.string.field_error_password_mismatch
    ErrorCampo.FECHA_INVALIDA -> R.string.field_error_birth_invalid
    ErrorCampo.EDAD_FUERA_DE_RANGO -> R.string.field_error_age_range
}

/** Campo de formulario con el error junto al campo, teclado adecuado y mostrar/ocultar contraseña. */
@Composable
fun AccountTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: ErrorCampo? = null,
    supportingText: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    enabled: Boolean = true,
    password: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePasswordVisibility: (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = LauncherTokens.Spacing.touchTarget),
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        isError = error != null,
        supportingText = {
            val text = error?.let { stringResource(it.messageRes()) } ?: supportingText
            if (text != null) Text(text)
        },
        visualTransformation = if (password && !passwordVisible) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = if (password) KeyboardType.Password else keyboardType,
            imeAction = imeAction,
        ),
        trailingIcon = if (password && onTogglePasswordVisibility != null) {
            {
                val fullDescription = stringResource(
                    if (passwordVisible) R.string.account_hide_password else R.string.account_show_password,
                )
                TextButton(
                    onClick = onTogglePasswordVisibility,
                    enabled = enabled,
                    modifier = Modifier.semantics { contentDescription = fullDescription },
                ) {
                    // Texto corto para no quitarle ancho a la etiqueta con fuentes grandes.
                    Text(
                        stringResource(
                            if (passwordVisible) R.string.account_hide_password_short else R.string.account_show_password_short,
                        ),
                    )
                }
            }
        } else {
            null
        },
    )
}

@Composable
fun AccountNotice(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = LauncherTokens.Spacing.small),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
    )
}

@Composable
fun AccountInfo(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = LauncherTokens.Spacing.small),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun AccountLoadingRow(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small),
    ) {
        androidx.compose.material3.CircularProgressIndicator()
        Text(text)
    }
}
