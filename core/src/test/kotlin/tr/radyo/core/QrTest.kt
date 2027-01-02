package tr.radyo.core

import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.assertEquals
import org.junit.Test

class QrTest {
    @Test fun aReaderGetsTheAddressBack() {
        val text = "http://192.168.100.200:8765/123456"
        val squares = Qr.squares(text)
        val scale = 4
        val side = (squares.size + 8) * scale
        val pixels = IntArray(side * side) { i ->
            val x = i % side / scale - 4
            val y = i / side / scale - 4
            if (squares.getOrNull(y)?.getOrNull(x) == true) 0 else 0xFFFFFF
        }
        val image = BinaryBitmap(HybridBinarizer(RGBLuminanceSource(side, side, pixels)))
        assertEquals(text, QRCodeReader().decode(image, mapOf(DecodeHintType.PURE_BARCODE to true)).text)
    }
}
