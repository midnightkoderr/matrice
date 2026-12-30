package com.matrice.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeTest {
    @Test
    fun `pure black blackens the page and keeps the accent`() {
        val scheme = MatriceDarkColors.toPureBlack()

        assertEquals(Color.Black, scheme.background)
        assertEquals(Color.Black, scheme.surface)
        assertEquals(MatriceDarkColors.primary, scheme.primary)
    }
}
