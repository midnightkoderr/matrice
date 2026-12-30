package com.matrice.ui.editor

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.matrice.R
import com.matrice.domain.model.OtpAlgorithm
import com.matrice.domain.model.OtpType
import com.matrice.domain.model.Symbology
import com.matrice.domain.model.WifiSecurity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun DataForm(form: QrForm, onChange: ((QrForm) -> QrForm) -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
    ) {
        if (!form.symbology.linear && form.type == QrType.WIFI) {
            Choice(WifiSecurity.entries, form.wifiSecurity, { it.label() }) { value ->
                onChange { it.copy(wifiSecurity = value) }
            }
        }
        if (!form.symbology.linear && form.type == QrType.OTP) {
            Choice(OtpType.entries, form.otpType, { it.label() }) { value -> onChange { it.copy(otpType = value) } }
        }
        form.visibleFields.forEach { field -> key(field) { FormTextField(field, form, onChange) } }
        when (form.type.takeUnless { form.symbology.linear }) {
            QrType.WIFI -> SwitchRow(R.string.wifi_hidden, form.wifiHidden) { value ->
                onChange { it.copy(wifiHidden = value) }
            }
            QrType.EVENT -> EventTimes(form, onChange)
            QrType.OTP -> {
                Text(stringResource(R.string.otp_algorithm), style = MaterialTheme.typography.labelLarge)
                Choice(OtpAlgorithm.entries, form.otpAlgorithm, { it.name }) { value ->
                    onChange { it.copy(otpAlgorithm = value) }
                }
                Text(stringResource(R.string.otp_digits), style = MaterialTheme.typography.labelLarge)
                Choice(listOf(6, 8), form.otpDigits, { it.toString() }) { value -> onChange { it.copy(otpDigits = value) } }
            }
            else -> Unit
        }
    }
}

@Composable
private fun FormTextField(field: FormField, form: QrForm, onChange: ((QrForm) -> QrForm) -> Unit) {
    // A local copy, because a value that comes back from the view model later would move the cursor
    var text by remember { mutableStateOf(form.text(field)) }
    val multiline = field in multilineFields
    val hint = when {
        form.isInvalid(field) -> field.errorText(form.symbology)
        form.isMissing(field) ->
            if (field == FormField.CONTACT_FIRST_NAME) R.string.hint_contact_name else R.string.hint_required
        else -> null
    }
    OutlinedTextField(
        value = text,
        onValueChange = { value ->
            text = value
            onChange { it.withText(field, value) }
        },
        label = { Text(stringResource(field.label)) },
        supportingText = hint?.let { { Text(stringResource(it)) } },
        isError = form.isInvalid(field),
        singleLine = !multiline,
        minLines = if (multiline) 3 else 1,
        maxLines = if (multiline) 6 else 1,
        keyboardOptions = field.keyboard(form.symbology),
        modifier = Modifier.fillMaxWidth(),
    )
}

private val multilineFields = setOf(
    FormField.TEXT,
    FormField.EMAIL_BODY,
    FormField.SMS_MESSAGE,
    FormField.CONTACT_NOTE,
    FormField.EVENT_DESCRIPTION,
)

@StringRes
private fun FormField.errorText(symbology: Symbology): Int = when (this) {
    FormField.BARCODE -> symbology.error
    FormField.URL -> R.string.error_url
    FormField.LATITUDE -> R.string.error_latitude
    FormField.LONGITUDE -> R.string.error_longitude
    FormField.OTP_SECRET -> R.string.error_secret
    else -> R.string.error_number
}

private fun FormField.keyboard(symbology: Symbology): KeyboardOptions = when (this) {
    FormField.BARCODE -> when (symbology) {
        Symbology.CODE_128, Symbology.CODE_93 -> KeyboardOptions(autoCorrectEnabled = false)
        Symbology.CODE_39, Symbology.CODABAR ->
            KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false)
        else -> KeyboardOptions(keyboardType = KeyboardType.Number)
    }
    FormField.URL, FormField.CONTACT_WEBSITE -> KeyboardOptions(keyboardType = KeyboardType.Uri)
    FormField.EMAIL_ADDRESS, FormField.CONTACT_EMAIL -> KeyboardOptions(keyboardType = KeyboardType.Email)
    FormField.PHONE_NUMBER, FormField.SMS_NUMBER, FormField.CONTACT_PHONE ->
        KeyboardOptions(keyboardType = KeyboardType.Phone)
    FormField.OTP_PERIOD, FormField.OTP_COUNTER -> KeyboardOptions(keyboardType = KeyboardType.Number)
    // Keeps the keyboard from learning secrets
    FormField.WIFI_PASSWORD, FormField.OTP_SECRET -> KeyboardOptions(keyboardType = KeyboardType.Password)
    // Number keyboards often have no minus sign, which southern and western places need
    FormField.LATITUDE, FormField.LONGITUDE, FormField.WIFI_SSID, FormField.OTP_ACCOUNT ->
        KeyboardOptions(autoCorrectEnabled = false)
    FormField.CONTACT_FIRST_NAME, FormField.CONTACT_LAST_NAME, FormField.CONTACT_ORGANIZATION,
    FormField.CONTACT_ADDRESS, FormField.LOCATION_LABEL,
    -> KeyboardOptions(capitalization = KeyboardCapitalization.Words)
    else -> KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
}

@Composable
private fun WifiSecurity.label(): String = when (this) {
    WifiSecurity.WPA -> "WPA"
    WifiSecurity.WEP -> "WEP"
    WifiSecurity.SAE -> "WPA3"
    WifiSecurity.NONE -> stringResource(R.string.wifi_open)
}

@Composable
private fun OtpType.label(): String =
    stringResource(if (this == OtpType.TOTP) R.string.otp_time_based else R.string.otp_counter_based)

@Composable
private fun <T> Choice(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(label(option)) },
            )
        }
    }
}

@Composable
private fun SwitchRow(@StringRes label: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 8.dp),
    ) {
        Text(stringResource(label), modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun EventTimes(form: QrForm, onChange: ((QrForm) -> QrForm) -> Unit) {
    SwitchRow(R.string.event_all_day, form.eventAllDay) { value -> onChange { it.copy(eventAllDay = value) } }
    DateTimeRow(R.string.event_start, form.eventStart, showTime = !form.eventAllDay) { value ->
        onChange { it.withEventStart(value) }
    }
    DateTimeRow(R.string.event_end, form.eventEnd, showTime = !form.eventAllDay) { value ->
        onChange { it.copy(eventEnd = value) }
    }
    if (form.eventEndsBeforeStart) {
        Text(
            text = stringResource(R.string.error_event_end),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun DateTimeRow(
    @StringRes label: Int,
    value: LocalDateTime,
    showTime: Boolean,
    onChange: (LocalDateTime) -> Unit,
) {
    var pickingDate by remember { mutableStateOf(false) }
    var pickingTime by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(label), modifier = Modifier.weight(1f))
        FilledTonalButton(onClick = { pickingDate = true }) {
            Text(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(value))
        }
        if (showTime) {
            FilledTonalButton(onClick = { pickingTime = true }) {
                Text(DateTimeFormatter.ofPattern(timePattern()).format(value))
            }
        }
    }
    if (pickingDate) {
        DateDialog(value.toLocalDate(), onDismiss = { pickingDate = false }) { onChange(it.atTime(value.toLocalTime())) }
    }
    if (pickingTime) {
        TimeDialog(value.toLocalTime(), onDismiss = { pickingTime = false }) { onChange(value.toLocalDate().atTime(it)) }
    }
}

/** Follows the 24-hour setting of the device, which the locale formats don't. */
@Composable
private fun timePattern(): String =
    if (android.text.format.DateFormat.is24HourFormat(LocalContext.current)) "HH:mm" else "h:mm a"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateDialog(date: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    // The picker counts in UTC
    val state = rememberDatePickerState(
        initialSelectedDateMillis = date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let {
                        onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    onDismiss()
                },
            ) {
                Text(stringResource(R.string.action_ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(time: LocalTime, onDismiss: () -> Unit, onPick: (LocalTime) -> Unit) {
    val state = rememberTimePickerState(initialHour = time.hour, initialMinute = time.minute)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onPick(LocalTime.of(state.hour, state.minute))
                    onDismiss()
                },
            ) {
                Text(stringResource(R.string.action_ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
        text = { TimePicker(state = state) },
    )
}
