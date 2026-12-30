package com.matrice.ui.scanner

import com.matrice.domain.model.QrPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScannerViewModelTest {
    private var time = 0L
    private val viewModel = ScannerViewModel(readImage = { null }, now = { time })

    @Test
    fun `an open result is not replaced`() {
        viewModel.onCodeSeen("tel:1")
        viewModel.onCodeSeen("tel:2")
        assertEquals(ScanResult("tel:1", QrPayload.Phone("1")), viewModel.state.value.result)
    }

    @Test
    fun `a closed result only reopens after the code left the view`() {
        viewModel.onCodeSeen("a")
        viewModel.onResultDismissed()
        repeat(5) {
            time += 1000
            viewModel.onCodeSeen("a")
            assertNull(viewModel.state.value.result)
        }
        time += 2000
        viewModel.onCodeSeen("a")
        assertEquals("a", viewModel.state.value.result?.raw)
    }

    @Test
    fun `a different code opens right after closing`() {
        viewModel.onCodeSeen("a")
        viewModel.onResultDismissed()
        viewModel.onCodeSeen("b")
        assertEquals("b", viewModel.state.value.result?.raw)
    }
}
