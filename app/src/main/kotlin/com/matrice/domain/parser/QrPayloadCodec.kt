package com.matrice.domain.parser

import com.matrice.domain.model.OtpAlgorithm
import com.matrice.domain.model.OtpType
import com.matrice.domain.model.QrPayload
import com.matrice.domain.model.Symbology
import com.matrice.domain.model.WifiSecurity
import java.math.BigDecimal
import java.net.URLDecoder
import java.net.URLEncoder
import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Converts between [QrPayload] and the text stored in a QR code. */
object QrPayloadCodec {
    private val hasScheme = Regex("^[a-z][a-z0-9+.-]*://", RegexOption.IGNORE_CASE)
    private val dateFormat = DateTimeFormatter.ofPattern("yyyyMMdd")
    private val dateTimeFormat = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")

    fun encode(payload: QrPayload): String = when (payload) {
        is QrPayload.Url -> payload.url.trim().let { if (it.isEmpty() || hasScheme.containsMatchIn(it)) it else "https://$it" }
        is QrPayload.Text -> payload.text
        is QrPayload.Wifi -> encodeWifi(payload)
        is QrPayload.Email -> "mailto:" + percentEncode(payload.address).replace("%40", "@") +
            query("subject" to payload.subject, "body" to payload.body)
        is QrPayload.Phone -> "tel:${payload.number}"
        is QrPayload.Sms -> "smsto:${payload.number}" + if (payload.message.isEmpty()) "" else ":${payload.message}"
        is QrPayload.Contact -> encodeContact(payload)
        is QrPayload.Location -> encodeLocation(payload)
        is QrPayload.Event -> encodeEvent(payload)
        is QrPayload.OtpAuth -> encodeOtp(payload)
    }

    /** Like [decode], but a linear barcode is always plain text. */
    fun decodeCode(raw: String, symbology: Symbology): QrPayload =
        if (symbology.linear) QrPayload.Text(raw) else decode(raw)

    /**
     * Never fails: anything that isn't a complete known format is returned as [QrPayload.Text].
     * Event times given in UTC are converted to [zone].
     */
    fun decode(raw: String, zone: ZoneId = ZoneId.systemDefault()): QrPayload {
        val text = raw.trim()
        val parsed = when (text.substringBefore(':').uppercase()) {
            "HTTP", "HTTPS" -> QrPayload.Url(text).takeIf { hasScheme.containsMatchIn(text) }
            "WIFI" -> decodeWifi(text)
            "MAILTO" -> decodeMailto(text)
            "MATMSG" -> decodeMatmsg(text)
            "TEL" -> text.substring(4).takeIf { it.isNotBlank() }?.let { QrPayload.Phone(percentDecode(it)) }
            "SMS", "SMSTO" -> decodeSms(text)
            "GEO" -> decodeLocation(text)
            "OTPAUTH" -> decodeOtp(text)
            "MECARD" -> decodeMecard(text)
            "BEGIN" -> decodeContact(text) ?: decodeEvent(text, zone)
            else -> null
        }
        return parsed ?: QrPayload.Text(raw)
    }

    // Wi-Fi, MATMSG and MECARD: "NAME:key:value;key:value;;" with backslash escapes

    private fun encodeWifi(wifi: QrPayload.Wifi): String = buildString {
        val type = if (wifi.security == WifiSecurity.NONE) "nopass" else wifi.security.name
        append("WIFI:T:").append(type).append(";S:").append(escapeFields(wifi.ssid)).append(';')
        if (wifi.security != WifiSecurity.NONE) append("P:").append(escapeFields(wifi.password)).append(';')
        if (wifi.hidden) append("H:true;")
        append(';')
    }

    private fun decodeWifi(text: String): QrPayload? {
        val fields = parseFields(text)
        val ssid = fields["S"]?.takeIf { it.isNotEmpty() } ?: return null
        val password = fields["P"].orEmpty()
        val security = when (fields["T"].orEmpty().uppercase()) {
            "WEP" -> WifiSecurity.WEP
            "SAE" -> WifiSecurity.SAE
            "NOPASS" -> WifiSecurity.NONE
            "" -> if (password.isEmpty()) WifiSecurity.NONE else WifiSecurity.WPA
            else -> WifiSecurity.WPA
        }
        return QrPayload.Wifi(ssid, password, security, fields["H"].equals("true", ignoreCase = true))
    }

    private fun decodeMatmsg(text: String): QrPayload? {
        val fields = parseFields(text)
        val address = fields["TO"]?.takeIf { it.isNotEmpty() } ?: return null
        return QrPayload.Email(address, fields["SUB"].orEmpty(), fields["BODY"].orEmpty())
    }

    private fun decodeMecard(text: String): QrPayload? {
        val fields = parseFields(text)
        val name = fields["N"].orEmpty()
        val contact = QrPayload.Contact(
            firstName = if (',' in name) name.substringAfter(',').trim() else name,
            lastName = if (',' in name) name.substringBefore(',').trim() else "",
            phone = fields["TEL"].orEmpty(),
            email = fields["EMAIL"].orEmpty(),
            organization = fields["ORG"].orEmpty(),
            address = fields["ADR"].orEmpty(),
            website = fields["URL"].orEmpty(),
            note = fields["NOTE"].orEmpty(),
        )
        return contact.takeIf { it != QrPayload.Contact() }
    }

    private fun escapeFields(value: String): String = buildString {
        value.forEach { c ->
            if (c in "\\;,:\"") append('\\')
            append(c)
        }
    }

    /** Keeps the first value of each key. */
    private fun parseFields(text: String): Map<String, String> {
        val fields = mutableMapOf<String, String>()
        splitUnescaped(text.substringAfter(':'), ';').forEach { field ->
            val key = field.substringBefore(':', "").trim().uppercase()
            if (key.isNotEmpty()) fields.putIfAbsent(key, unescape(field.substringAfter(':')))
        }
        return fields
    }

    private fun splitUnescaped(text: String, separator: Char): List<String> {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (c == '\\' && i + 1 < text.length) {
                current.append(c).append(text[++i])
            } else if (c == separator) {
                parts += current.toString()
                current.clear()
            } else {
                current.append(c)
            }
            i++
        }
        parts += current.toString()
        return parts
    }

    private fun unescape(text: String, newlines: Boolean = false): String = buildString {
        var i = 0
        while (i < text.length) {
            var c = text[i]
            if (c == '\\' && i + 1 < text.length) {
                c = text[++i]
                if (newlines && (c == 'n' || c == 'N')) c = '\n'
            }
            append(c)
            i++
        }
    }

    // URI formats

    private fun decodeMailto(text: String): QrPayload? {
        val address = percentDecode(text.substring(7).substringBefore('?'))
        val params = parseQuery(text)
        return QrPayload.Email(
            address = address.ifEmpty { params["to"].orEmpty() },
            subject = params["subject"].orEmpty(),
            body = params["body"].orEmpty(),
        ).takeIf { it.address.isNotEmpty() }
    }

    private fun decodeSms(text: String): QrPayload? {
        val rest = text.substringAfter(':')
        val number = rest.substringBefore('?').substringBefore(':')
        // A message after a colon is plain text and may itself contain a question mark
        val colon = rest.indexOf(':')
        val question = rest.indexOf('?')
        val message = if (colon >= 0 && (question < 0 || colon < question)) {
            rest.substring(colon + 1)
        } else {
            parseQuery(rest)["body"].orEmpty()
        }
        return QrPayload.Sms(percentDecode(number), message).takeIf { it.number.isNotEmpty() }
    }

    private fun encodeLocation(location: QrPayload.Location): String {
        val point = "${plain(location.latitude)},${plain(location.longitude)}"
        return "geo:$point" + if (location.label.isEmpty()) "" else "?q=$point(${percentEncode(location.label)})"
    }

    private fun decodeLocation(text: String): QrPayload? {
        val parts = text.substring(4).substringBefore('?').substringBefore(';').split(',')
        val latitude = parts[0].trim().toDoubleOrNull() ?: return null
        val longitude = parts.getOrNull(1)?.trim()?.toDoubleOrNull() ?: return null
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return null
        val label = parseQuery(text)["q"].orEmpty().substringAfter('(', "").removeSuffix(")")
        return QrPayload.Location(latitude, longitude, label)
    }

    private fun plain(value: Double): String = BigDecimal(value.toString()).toPlainString()

    private fun encodeOtp(otp: QrPayload.OtpAuth): String = buildString {
        append("otpauth://").append(otp.type.name.lowercase()).append('/')
        if (otp.issuer.isNotEmpty()) append(percentEncode(otp.issuer)).append(':')
        append(percentEncode(otp.account))
        append(
            query(
                "secret" to otp.secret.filterNot { it.isWhitespace() }.uppercase(),
                "issuer" to otp.issuer,
                "algorithm" to otp.algorithm.name,
                "digits" to otp.digits.toString(),
                if (otp.type == OtpType.TOTP) "period" to otp.period.toString() else "counter" to otp.counter.toString(),
            ),
        )
    }

    private fun decodeOtp(text: String): QrPayload? {
        if (!hasScheme.containsMatchIn(text)) return null
        val path = text.substringAfter("://").substringBefore('?')
        val type = OtpType.entries.find { it.name.equals(path.substringBefore('/'), ignoreCase = true) } ?: return null
        val params = parseQuery(text)
        val secret = params["secret"]?.takeIf { it.isNotEmpty() } ?: return null
        val label = percentDecode(path.substringAfter('/', ""))
        return QrPayload.OtpAuth(
            secret = secret,
            account = label.substringAfter(':').trim(),
            issuer = params["issuer"] ?: label.substringBefore(':', ""),
            type = type,
            algorithm = OtpAlgorithm.entries.find { it.name.equals(params["algorithm"], ignoreCase = true) }
                ?: OtpAlgorithm.SHA1,
            digits = params["digits"]?.toIntOrNull() ?: 6,
            period = params["period"]?.toIntOrNull() ?: 30,
            counter = params["counter"]?.toLongOrNull() ?: 0,
        )
    }

    /** Leaves out empty values. */
    private fun query(vararg params: Pair<String, String>): String {
        val used = params.filter { it.second.isNotEmpty() }
        return if (used.isEmpty()) "" else used.joinToString("&", "?") { (key, value) -> "$key=${percentEncode(value)}" }
    }

    private fun parseQuery(uri: String): Map<String, String> =
        uri.substringAfter('?', "").split('&').filter { it.isNotEmpty() }.associate {
            it.substringBefore('=').lowercase() to percentDecode(it.substringAfter('=', ""))
        }

    private fun percentEncode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun percentDecode(value: String): String = try {
        // A plus sign is literal here: it starts international phone numbers
        URLDecoder.decode(value.replace("+", "%2B"), "UTF-8")
    } catch (_: IllegalArgumentException) {
        value
    }

    // vCard and iCalendar: one "NAME;param=x:value" property per line

    private fun encodeContact(contact: QrPayload.Contact): String = buildList {
        add("BEGIN:VCARD")
        add("VERSION:3.0")
        add("N:${escapeText(contact.lastName)};${escapeText(contact.firstName)};;;")
        add("FN:${escapeText(contact.fullName.ifEmpty { contact.organization })}")
        addProperty("ORG", contact.organization)
        addProperty("TITLE", contact.title)
        addProperty("TEL", contact.phone)
        addProperty("EMAIL", contact.email)
        if (contact.address.isNotEmpty()) add("ADR:;;${escapeText(contact.address)};;;;")
        // URLs are not escaped
        if (contact.website.isNotEmpty()) add("URL:${contact.website}")
        addProperty("NOTE", contact.note)
        add("END:VCARD")
    }.joinToString("\r\n")

    private fun decodeContact(text: String): QrPayload? {
        if (!text.startsWith("BEGIN:VCARD", ignoreCase = true)) return null
        val properties = parseProperties(text)
        fun value(name: String) = properties[name]?.let { unescape(it, newlines = true) }.orEmpty()
        fun parts(name: String) =
            properties[name]?.let { splitUnescaped(it, ';') }.orEmpty().map { unescape(it, newlines = true).trim() }

        val name = parts("N")
        val hasName = name.any { it.isNotEmpty() }
        val organization = parts("ORG").filter { it.isNotEmpty() }.joinToString(", ")
        // Companies have no name of their own, only a display name equal to the organization
        val displayName = value("FN").takeIf { it != organization }.orEmpty()
        return QrPayload.Contact(
            firstName = if (hasName) name.getOrElse(1) { "" } else displayName,
            lastName = if (hasName) name[0] else "",
            phone = value("TEL").removePrefix("tel:"),
            email = value("EMAIL"),
            organization = organization,
            title = value("TITLE"),
            address = parts("ADR").filter { it.isNotEmpty() }.joinToString(", "),
            website = value("URL"),
            note = value("NOTE"),
        ).takeIf { it != QrPayload.Contact() }
    }

    private fun encodeEvent(event: QrPayload.Event): String = buildList {
        add("BEGIN:VCALENDAR")
        add("VERSION:2.0")
        add("BEGIN:VEVENT")
        add("SUMMARY:${escapeText(event.title)}")
        if (event.allDay) {
            // The end date in the file is exclusive
            val lastDay = (event.end ?: event.start).toLocalDate()
            add("DTSTART;VALUE=DATE:${dateFormat.format(event.start)}")
            add("DTEND;VALUE=DATE:${dateFormat.format(lastDay.plusDays(1))}")
        } else {
            add("DTSTART:${dateTimeFormat.format(event.start)}")
            if (event.end != null) add("DTEND:${dateTimeFormat.format(event.end)}")
        }
        addProperty("LOCATION", event.location)
        addProperty("DESCRIPTION", event.description)
        add("END:VEVENT")
        add("END:VCALENDAR")
    }.joinToString("\r\n")

    private fun decodeEvent(text: String, zone: ZoneId): QrPayload? {
        val begin = text.indexOf("BEGIN:VEVENT", ignoreCase = true)
        if (begin < 0) return null
        val properties = parseProperties(text.substring(begin))
        fun value(name: String) = properties[name]?.let { unescape(it, newlines = true) }.orEmpty()

        val startText = properties["DTSTART"]?.trim() ?: return null
        val start = parseTime(startText, zone) ?: return null
        val allDay = 'T' !in startText
        val end = properties["DTEND"]?.let { parseTime(it.trim(), zone) }
        return QrPayload.Event(
            title = value("SUMMARY"),
            start = start,
            end = if (allDay) end?.minusDays(1)?.takeIf { it > start } else end,
            allDay = allDay,
            location = value("LOCATION"),
            description = value("DESCRIPTION"),
        )
    }

    private fun parseTime(text: String, zone: ZoneId): LocalDateTime? = try {
        when {
            'T' !in text -> LocalDate.parse(text, dateFormat).atStartOfDay()
            text.endsWith('Z') -> LocalDateTime.parse(text.dropLast(1), dateTimeFormat)
                .atOffset(ZoneOffset.UTC).atZoneSameInstant(zone).toLocalDateTime()
            else -> LocalDateTime.parse(text, dateTimeFormat)
        }
    } catch (_: DateTimeException) {
        null
    }

    private fun MutableList<String>.addProperty(name: String, value: String) {
        if (value.isNotEmpty()) add("$name:${escapeText(value)}")
    }

    private fun escapeText(value: String): String = value
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\r\n", "\\n")
        .replace("\n", "\\n")

    /** Joins folded lines, drops parameters and groups ("item1.TEL"), and keeps the first value of each name. */
    private fun parseProperties(text: String): Map<String, String> {
        val properties = mutableMapOf<String, String>()
        text.replace(Regex("\r?\n[ \t]"), "").lineSequence().forEach { line ->
            val name = line.substringBefore(':', "").substringBefore(';').substringAfterLast('.').trim().uppercase()
            if (name.isNotEmpty()) properties.putIfAbsent(name, line.substringAfter(':'))
        }
        return properties
    }
}
