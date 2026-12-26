package cz.ap7mt.eatit.testing

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint

/** Draws barcodes, so ML Kit can be tested on real pictures without a camera. */
object BarcodeImages {

    // Seven bars or spaces per digit (1 = black). R is L inverted, G is R read backwards.
    private val L = listOf(
        "0001101", "0011001", "0010011", "0111101", "0100011",
        "0110001", "0101111", "0111011", "0110111", "0001011",
    )
    private val R = L.map { code -> code.map { if (it == '0') '1' else '0' }.joinToString("") }
    private val G = R.map { it.reversed() }

    // The first digit of EAN-13 has no bars: it is hidden in the choice of L or G for the next six.
    private val FIRST_DIGIT = listOf(
        "LLLLLL", "LLGLGG", "LLGGLG", "LLGGGL", "LGLLGG",
        "LGGLLG", "LGGGLL", "LGLGLG", "LGLGGL", "LGGLGL",
    )

    fun ean13(code: String): Bitmap {
        require(code.length == 13)
        val digits = code.map { it.digitToInt() }
        val left = (1..6).joinToString("") { i ->
            if (FIRST_DIGIT[digits[0]][i - 1] == 'L') L[digits[i]] else G[digits[i]]
        }
        return draw("101" + left + "01010" + digits.drop(7).joinToString("") { R[it] } + "101")
    }

    /** UPC-A is EAN-13 that starts with zero, printed without that zero. */
    fun upcA(code: String): Bitmap = ean13("0$code")

    fun ean8(code: String): Bitmap {
        require(code.length == 8)
        val digits = code.map { it.digitToInt() }
        return draw(
            "101" + digits.take(4).joinToString("") { L[it] } + "01010" +
                digits.drop(4).joinToString("") { R[it] } + "101"
        )
    }

    /** "12345678" as ITF, a code from cardboard boxes that the scanner has to ignore. */
    fun itf(code: String): Bitmap {
        require(code.length % 2 == 0)
        val wide = listOf("00110", "10001", "01001", "11000", "00101", "10100", "01100", "00011", "10010", "01010")
        val pairs = code.chunked(2).joinToString("") { pair ->
            wide[pair[0].digitToInt()].zip(wide[pair[1].digitToInt()]).joinToString("") { (b, s) ->
                (if (b == '1') "111" else "1") + (if (s == '1') "000" else "0")
            }
        }
        return draw("1010" + pairs + "11101")
    }

    private fun draw(modules: String): Bitmap {
        val module = 6
        val quietZone = 12 * module
        val bitmap = Bitmap.createBitmap(modules.length * module + 2 * quietZone, 400, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap).apply { drawColor(Color.WHITE) }
        val paint = Paint().apply { color = Color.BLACK }
        modules.forEachIndexed { i, bit ->
            val x = (quietZone + i * module).toFloat()
            if (bit == '1') canvas.drawRect(x, 60f, x + module, 340f, paint)
        }
        return bitmap
    }
}
