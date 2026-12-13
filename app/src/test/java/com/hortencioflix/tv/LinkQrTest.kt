package com.hortencioflix.tv

import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.hortencioflix.tv.data.linkQrPixels
import org.junit.Assert.assertEquals
import org.junit.Test

class LinkQrTest {
    @Test fun preservesTheLinkAndEncodedPairingCode() {
        val link = "https://link.example/activate?source=tv&code=AB%2BC"
        val size = 360
        val image = RGBLuminanceSource(size, size, linkQrPixels(link, size))
        assertEquals(link, QRCodeReader().decode(BinaryBitmap(HybridBinarizer(image))).text)
    }
}
