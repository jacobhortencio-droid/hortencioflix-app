package com.hortencioflix.tv.data

import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

internal fun linkQrPixels(link: String, size: Int): IntArray {
    val code = QRCodeWriter().encode(link, BarcodeFormat.QR_CODE, size, size)
    require(code.width == size && code.height == size)
    return IntArray(size * size) { index ->
        if (code[index % size, index / size]) 0xff000000.toInt() else 0xffffffff.toInt()
    }
}
