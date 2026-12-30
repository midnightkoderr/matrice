package com.matrice.domain.parser

import com.matrice.domain.model.OtpAlgorithm
import com.matrice.domain.model.OtpType
import com.matrice.domain.model.QrPayload
import com.matrice.domain.model.WifiSecurity
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class QrPayloadCodecTest {
    @Test
    fun `every payload type survives a round trip`() {
        listOf(
            QrPayload.Url("https://example.com/a?b=c#d"),
            QrPayload.Text("Hello: world\nsecond line"),
            QrPayload.Wifi("My;Net:\"1\"", "p\\a,ss;", WifiSecurity.SAE, hidden = true),
            QrPayload.Wifi("Open", security = WifiSecurity.NONE),
            QrPayload.Email("a+b@example.com", "Hi & bye", "50% off?\nYes + more"),
            QrPayload.Phone("+491234567"),
            QrPayload.Sms("+491234567", "Are you there? a:b"),
            QrPayload.Contact(
                "Ada", "Love;lace", "+44123", "ada@example.com", "Engines, Ltd", "Analyst",
                "1 Main St, London", "https://example.com/x,y", "Line 1\nLine 2\\n",
            ),
            QrPayload.Contact(organization = "Engines Ltd"),
            QrPayload.Location(48.8584, -0.00001, "Tour (Eiffel)"),
            QrPayload.Event(
                "Party, again", LocalDateTime.of(2027, 1, 2, 18, 30), LocalDateTime.of(2027, 1, 2, 23, 0),
                location = "Home; upstairs", description = "Bring\nsnacks",
            ),
            QrPayload.Event(
                "Trip", LocalDateTime.of(2027, 1, 2, 0, 0), LocalDateTime.of(2027, 1, 4, 0, 0), allDay = true,
            ),
            QrPayload.OtpAuth(
                "JBSWY3DPEHPK3PXP", "me@example.com", "Big Corp", OtpType.HOTP, OtpAlgorithm.SHA256, digits = 8, counter = 5,
            ),
            QrPayload.OtpAuth("JBSWY3DPEHPK3PXP", "me", period = 60),
        ).forEach { assertEquals(it, QrPayloadCodec.decode(QrPayloadCodec.encode(it))) }
    }

    @Test
    fun `links without a scheme get https`() {
        assertEquals("https://example.com:8080", QrPayloadCodec.encode(QrPayload.Url("example.com:8080")))
    }

    @Test
    fun `other common formats are understood`() {
        assertEquals(QrPayload.Sms("123", "a b"), QrPayloadCodec.decode("sms:123?body=a%20b"))
        assertEquals(QrPayload.Email("a@b.c", "S", "B"), QrPayloadCodec.decode("MATMSG:TO:a@b.c;SUB:S;BODY:B;;"))
        assertEquals(
            QrPayload.Contact("Ada", "Lovelace", phone = "123"),
            QrPayloadCodec.decode("MECARD:N:Lovelace,Ada;TEL:123;;"),
        )
        assertEquals(
            QrPayload.Contact("Ada", phone = "123", note = "folded"),
            QrPayloadCodec.decode("BEGIN:VCARD\nFN:Ada\nitem1.TEL;TYPE=CELL:123\nNOTE:fol\n ded\nEND:VCARD"),
        )
        assertEquals(
            QrPayload.Event("X", LocalDateTime.of(2027, 1, 1, 5, 30)),
            QrPayloadCodec.decode(
                "BEGIN:VEVENT\nSUMMARY:X\nDTSTART:20270101T000000Z\nEND:VEVENT", ZoneId.of("Asia/Kolkata"),
            ),
        )
    }

    @Test
    fun `broken content falls back to text`() {
        listOf(
            "", "WIFI:", "tel:", "geo:abc", "geo:95,10", "otpauth://totp/x", "BEGIN:VCARD",
            "BEGIN:VEVENT\nDTSTART:soon", "https:", "smsto:", "mailto:",
        ).forEach { assertEquals(QrPayload.Text(it), QrPayloadCodec.decode(it)) }
        assertEquals(QrPayload.Phone("%zz"), QrPayloadCodec.decode("tel:%zz"))
    }
}
