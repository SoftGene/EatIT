package cz.ap7mt.eatit.testing

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface

/** Draws text as it stands on packaging, so ML Kit can be tested without a camera. */
object TextImages {

    fun lines(vararg lines: String): Bitmap {
        val bitmap = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap).apply { drawColor(Color.WHITE) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 56f
            typeface = Typeface.MONOSPACE
        }
        lines.forEachIndexed { i, line -> canvas.drawText(line, 80f, 160f + i * 110f, paint) }
        return bitmap
    }
}
