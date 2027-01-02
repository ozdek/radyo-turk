package tr.radyo.core

import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder

/** The dark squares of a QR code saying [text], row by row, without the light margin a reader needs around it. */
object Qr {
    fun squares(text: String): List<BooleanArray> {
        val m = Encoder.encode(text, ErrorCorrectionLevel.M).matrix
        return List(m.height) { y -> BooleanArray(m.width) { x -> m[x, y].toInt() == 1 } }
    }
}
