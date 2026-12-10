package studio.ai.wrestling_new.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun WrestlingBrandMark(
    size: Dp = 30.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val sx = this.size.width / 40f
        val sy = this.size.height / 40f

        drawRoundRect(
            color = Color(0xFFDC2626),
            topLeft = Offset.Zero,
            size = this.size,
            cornerRadius = CornerRadius(10f * sx, 10f * sy)
        )

        fun drawRope(ySide: Float, yPeak: Float, alpha: Float, strokeW: Float) {
            val path = Path().apply {
                moveTo(9f * sx, ySide * sy)
                lineTo(20f * sx, yPeak * sy)
                lineTo(31f * sx, ySide * sy)
            }
            drawPath(
                path = path,
                color = Color.White.copy(alpha = alpha),
                style = Stroke(width = strokeW * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        drawRope(14.5f, 9.5f, 1f, 2.2f)
        drawRope(20f, 15f, 0.85f, 2.0f)
        drawRope(25.5f, 20.5f, 0.7f, 1.8f)

        drawLine(
            color = Color.White,
            start = Offset(9f * sx, 13f * sy),
            end = Offset(9f * sx, 29f * sy),
            strokeWidth = 2.2f * sx,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White,
            start = Offset(31f * sx, 13f * sy),
            end = Offset(31f * sx, 29f * sy),
            strokeWidth = 2.2f * sx,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFFBBF24),
            start = Offset(20f * sx, 9f * sy),
            end = Offset(20f * sx, 31f * sy),
            strokeWidth = 2.4f * sx,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun GoogleGLogo(
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = this.size.width * 0.21f
        val inset = stroke / 2f
        val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -145f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 145f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -5f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(this.size.width * 0.52f, this.size.height * 0.5f),
            end = Offset(this.size.width * 0.94f, this.size.height * 0.5f),
            strokeWidth = stroke,
            cap = StrokeCap.Butt
        )
    }
}
