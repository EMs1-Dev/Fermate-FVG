package app.busstops.fvg.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath

/**
 * Disegna l'icona fuori da Compose, per widget e scorciatoie. Basta per le icone Material, che sono
 * tracciati pieni di un solo colore: trasformazioni, contorni e sfumature non sono gestiti.
 */
fun ImageVector.toBitmap(side: Int, padding: Float = 0f, color: Int = Color.WHITE, background: Int = Color.TRANSPARENT): Bitmap {
    val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(background)
    canvas.translate(padding, padding)
    canvas.scale((side - 2 * padding) / viewportWidth, (side - 2 * padding) / viewportHeight)
    root.draw(canvas, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    return bitmap
}

private fun VectorGroup.draw(canvas: Canvas, paint: Paint) {
    for (node in this) when (node) {
        is VectorGroup -> node.draw(canvas, paint)
        is VectorPath -> {
            val path = PathParser().addPathNodes(node.pathData).toPath()
            path.fillType = node.pathFillType
            canvas.drawPath(path.asAndroidPath(), paint)
        }
    }
}
