package com.matrice.core.qr

import com.matrice.domain.model.EyeStyle
import com.matrice.domain.model.PixelStyle
import com.matrice.domain.model.PupilStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Receives path commands, so that the canvas and the SVG export draw exactly the same shapes. */
interface PathSink {
    fun moveTo(x: Float, y: Float)
    fun lineTo(x: Float, y: Float)
    fun cubicTo(x1: Float, y1: Float, x2: Float, y2: Float, x: Float, y: Float)
    fun close()
}

/** Distance of the control points that make a cubic curve follow a quarter circle. */
private const val ARC = 0.5523f

internal fun PathSink.polygon(vararg points: Float) {
    moveTo(points[0], points[1])
    for (i in 2 until points.size step 2) lineTo(points[i], points[i + 1])
    close()
}

internal fun PathSink.roundRect(
    left: Float, top: Float, right: Float, bottom: Float,
    topLeft: Float, topRight: Float = topLeft, bottomRight: Float = topLeft, bottomLeft: Float = topLeft,
) {
    val k = 1 - ARC
    moveTo(left + topLeft, top)
    lineTo(right - topRight, top)
    if (topRight > 0) cubicTo(right - topRight * k, top, right, top + topRight * k, right, top + topRight)
    lineTo(right, bottom - bottomRight)
    if (bottomRight > 0) {
        cubicTo(right, bottom - bottomRight * k, right - bottomRight * k, bottom, right - bottomRight, bottom)
    }
    lineTo(left + bottomLeft, bottom)
    if (bottomLeft > 0) cubicTo(left + bottomLeft * k, bottom, left, bottom - bottomLeft * k, left, bottom - bottomLeft)
    lineTo(left, top + topLeft)
    if (topLeft > 0) cubicTo(left, top + topLeft * k, left + topLeft * k, top, left + topLeft, top)
    close()
}

internal fun PathSink.ellipse(cx: Float, cy: Float, rx: Float, ry: Float = rx) {
    val kx = rx * ARC
    val ky = ry * ARC
    moveTo(cx, cy - ry)
    cubicTo(cx + kx, cy - ry, cx + rx, cy - ky, cx + rx, cy)
    cubicTo(cx + rx, cy + ky, cx + kx, cy + ry, cx, cy + ry)
    cubicTo(cx - kx, cy + ry, cx - rx, cy + ky, cx - rx, cy)
    cubicTo(cx - rx, cy - ky, cx - kx, cy - ry, cx, cy - ry)
    close()
}

/** A square around the center with [radius] corners. */
private fun PathSink.box(cx: Float, cy: Float, half: Float, radius: Float = 0f) =
    roundRect(cx - half, cy - half, cx + half, cy + half, radius)

/** Corners at equal angles, the first one on top. With [inner] set, every second corner is that far out. */
private fun PathSink.regular(cx: Float, cy: Float, corners: Int, outer: Float, inner: Float? = null) {
    val count = if (inner == null) corners else corners * 2
    val points = FloatArray(count * 2)
    for (i in 0 until count) {
        val radius = if (inner != null && i % 2 == 1) inner else outer
        val angle = 2 * PI * i / count - PI / 2
        points[i * 2] = cx + radius * cos(angle).toFloat()
        points[i * 2 + 1] = cy + radius * sin(angle).toFloat()
    }
    polygon(*points)
}

/** A hexagon stretched to fill the square, with [side] as the part of the height its upright sides take. */
private fun PathSink.hex(cx: Float, cy: Float, h: Float, side: Float) = polygon(
    cx, cy - h, cx + h, cy - h * side, cx + h, cy + h * side,
    cx, cy + h, cx - h, cy + h * side, cx - h, cy - h * side,
)

private fun PathSink.oct(cx: Float, cy: Float, h: Float) {
    val c = h * 0.4142f
    polygon(
        cx - c, cy - h, cx + c, cy - h, cx + h, cy - c, cx + h, cy + c,
        cx + c, cy + h, cx - c, cy + h, cx - h, cy + c, cx - h, cy - c,
    )
}

private fun PathSink.plus(cx: Float, cy: Float, h: Float, arm: Float) = polygon(
    cx - arm, cy - h, cx + arm, cy - h, cx + arm, cy - arm, cx + h, cy - arm,
    cx + h, cy + arm, cx + arm, cy + arm, cx + arm, cy + h, cx - arm, cy + h,
    cx - arm, cy + arm, cx - h, cy + arm, cx - h, cy - arm, cx - arm, cy - arm,
)

private fun PathSink.shield(cx: Float, cy: Float, h: Float) {
    val r = h * 0.4f
    val k = r * (1 - ARC)
    moveTo(cx - h + r, cy - h)
    lineTo(cx + h - r, cy - h)
    cubicTo(cx + h - k, cy - h, cx + h, cy - h + k, cx + h, cy - h + r)
    lineTo(cx + h, cy + h * 0.45f)
    cubicTo(cx + h, cy + h * 0.88f, cx + h * 0.55f, cy + h, cx, cy + h)
    cubicTo(cx - h * 0.55f, cy + h, cx - h, cy + h * 0.88f, cx - h, cy + h * 0.45f)
    lineTo(cx - h, cy - h + r)
    cubicTo(cx - h, cy - h + k, cx - h + k, cy - h, cx - h + r, cy - h)
    close()
}

/** [notch] is how far above the center the dip between the two arcs ends. */
private fun PathSink.heart(cx: Float, cy: Float, h: Float, notch: Float) {
    val dip = -(notch + 0.95f) / 2
    fun curve(x1: Float, y1: Float, x2: Float, y2: Float, x: Float, y: Float) =
        cubicTo(cx + x1 * h, cy + y1 * h, cx + x2 * h, cy + y2 * h, cx + x * h, cy + y * h)
    moveTo(cx, cy + 0.95f * h)
    curve(-0.55f, 0.55f, -1.05f, 0.15f, -1.05f, -0.35f)
    curve(-1.05f, -0.8f, -0.7f, -0.95f, -0.5f, -0.95f)
    curve(-0.25f, -0.95f, -0.08f, dip, 0f, -notch)
    curve(0.08f, dip, 0.25f, -0.95f, 0.5f, -0.95f)
    curve(0.7f, -0.95f, 1.05f, -0.8f, 1.05f, -0.35f)
    curve(1.05f, 0.15f, 0.55f, 0.55f, 0f, 0.95f)
    close()
}

private const val EYE_HEX_SIDE = 0.72f

/** Draws the shape of an eye. [half] is 3.5 for the outline, 2.5 for the hole in it and 1.5 for a matching pupil. */
internal fun PathSink.eyeOutline(style: EyeStyle, cx: Float, cy: Float, half: Float) {
    when (style) {
        EyeStyle.SHARP -> box(cx, cy, half)
        EyeStyle.SOFT -> box(cx, cy, half, half * 0.35f)
        EyeStyle.ROUND -> box(cx, cy, half, half * 0.68f)
        EyeStyle.PILL -> {
            val wide = half * 0.95f
            val tight = half * 0.25f
            roundRect(cx - half, cy - half, cx + half, cy + half, wide, tight, wide, tight)
        }
        EyeStyle.DOT -> ellipse(cx, cy, half)
        EyeStyle.SHIELD -> shield(cx, cy, half)
        EyeStyle.HEX -> hex(cx, cy, half, EYE_HEX_SIDE)
        EyeStyle.OCT -> oct(cx, cy, half)
    }
}

/**
 * Draws the 3x3 center of an eye. Scanners find a code by the widths of the rings and the pupil on lines
 * through the center, so every shape stays solid there and close to 3 modules wide.
 */
internal fun PathSink.pupil(style: PupilStyle, eye: EyeStyle, cx: Float, cy: Float) {
    val h = 1.5f
    when (style) {
        PupilStyle.DOT -> ellipse(cx, cy, h)
        PupilStyle.SQUARE -> box(cx, cy, h)
        PupilStyle.DIAMOND -> regular(cx, cy, 4, 1.7f)
        PupilStyle.CROSS -> plus(cx, cy, h, 0.75f)
        PupilStyle.HEX -> hex(cx, cy, h, EYE_HEX_SIDE)
        PupilStyle.OCT -> oct(cx, cy, h)
        PupilStyle.SHIELD -> shield(cx, cy, h)
        PupilStyle.STAR -> regular(cx, cy + 0.18f, 5, 1.65f, 1.2f)
        PupilStyle.HEART -> heart(cx, cy, 1.6f, notch = 0.8f)
        PupilStyle.BLOB -> roundRect(cx - h, cy - h, cx + h, cy + h, 1.5f, 0.8f, 1.4f, 1f)
        PupilStyle.DOME -> roundRect(cx - h, cy - h, cx + h, cy + h, 1.5f, 1.5f, 0.2f, 0.2f)
        PupilStyle.OVAL -> ellipse(cx, cy, 1.6f, 1.2f)
        PupilStyle.PENTA -> regular(cx, cy, 5, 1.7f)
        PupilStyle.SCALLOP -> {
            ellipse(cx, cy, 1.15f)
            for (i in 0 until 8) {
                val angle = 2 * PI * i / 8
                ellipse(cx + 1.05f * cos(angle).toFloat(), cy + 1.05f * sin(angle).toFloat(), 0.45f)
            }
        }
        PupilStyle.CLOUD -> {
            roundRect(cx - 1.6f, cy - 0.3f, cx + 1.6f, cy + 1.2f, 0.75f)
            ellipse(cx - 0.55f, cy - 0.3f, 0.8f)
            ellipse(cx + 0.45f, cy - 0.45f, 1f)
        }
        PupilStyle.DROP -> roundRect(cx - h, cy - h, cx + h, cy + h, 1.5f, 0f, 1.5f, 1.5f)
        PupilStyle.GRID -> grid(cx, cy, h)
        PupilStyle.NONE -> eyeOutline(eye, cx, cy, h)
    }
}

/** A square with two notches cut into each side. */
private fun PathSink.grid(cx: Float, cy: Float, h: Float) {
    val near = 0.4f
    val far = 0.6f
    val depth = 0.75f
    // The top side, turned by a quarter for each of the other sides
    val side = floatArrayOf(
        -h, -h, -far, -h, -far, -h + depth, -near, -h + depth, -near, -h,
        near, -h, near, -h + depth, far, -h + depth, far, -h,
    )
    val points = FloatArray(side.size * 4)
    for (turn in 0 until 4) {
        for (i in side.indices step 2) {
            var x = side[i]
            var y = side[i + 1]
            repeat(turn) {
                val oldX = x
                x = -y
                y = oldX
            }
            points[turn * side.size + i] = cx + x
            points[turn * side.size + i + 1] = cy + y
        }
    }
    polygon(*points)
}

/** Draws the module at ([col], [row]), offset by [origin]. [dark] tells which modules are drawn in this style. */
internal fun PathSink.pixel(style: PixelStyle, col: Int, row: Int, origin: Float, dark: (Int, Int) -> Boolean) {
    val x = origin + col
    val y = origin + row
    val cx = x + 0.5f
    val cy = y + 0.5f
    when (style) {
        PixelStyle.SHARP -> box(cx, cy, 0.5f)
        PixelStyle.SOFT -> box(cx, cy, 0.5f, 0.22f)
        PixelStyle.ROUND -> box(cx, cy, 0.48f, 0.36f)
        PixelStyle.DOTS -> ellipse(cx, cy, 0.45f)
        PixelStyle.LIQUID, PixelStyle.GLUED -> joined(col, row, origin, 0.5f, false, dark)
        PixelStyle.SMOOTH -> joined(col, row, origin, 0.28f, false, dark)
        PixelStyle.BLOB -> joined(col, row, origin, 0.42f, true, dark)
        PixelStyle.DIAMOND -> regular(cx, cy, 4, 0.55f)
        PixelStyle.CROSS -> {
            val a = 0.22f
            val b = 0.5f
            polygon(
                cx - b, cy - b + a, cx - b + a, cy - b, cx, cy - a, cx + b - a, cy - b, cx + b, cy - b + a, cx + a, cy,
                cx + b, cy + b - a, cx + b - a, cy + b, cx, cy + a, cx - b + a, cy + b, cx - b, cy + b - a, cx - a, cy,
            )
        }
        PixelStyle.STAR -> regular(cx, cy, 5, 0.6f, 0.32f)
        PixelStyle.TRIANGLE -> polygon(cx, y, x + 1, y + 1, x, y + 1)
        PixelStyle.HEX -> hex(cx, cy, 0.5f, 0.5f)
        PixelStyle.PLUS -> plus(cx, cy, 0.5f, 0.2f)
        PixelStyle.HEART -> heart(cx, cy, 0.52f, notch = 0.55f)
        PixelStyle.SPARK -> regular(cx, cy, 4, 0.6f, 0.27f)
        PixelStyle.CHEVRON -> polygon(x, y, x + 0.6f, y, x + 1, cy, x + 0.6f, y + 1, x, y + 1, x + 0.25f, cy)
        PixelStyle.WAVE -> {
            moveTo(x, y + 0.15f)
            cubicTo(x + 0.35f, y - 0.1f, x + 0.65f, y + 0.4f, x + 1, y + 0.15f)
            lineTo(x + 1, y + 0.85f)
            cubicTo(x + 0.65f, y + 1.1f, x + 0.35f, y + 0.6f, x, y + 0.85f)
            close()
        }
        PixelStyle.PINCH -> {
            val p = 0.2f
            moveTo(x, y)
            cubicTo(x + 0.33f, y + p, x + 0.67f, y + p, x + 1, y)
            cubicTo(x + 1 - p, y + 0.33f, x + 1 - p, y + 0.67f, x + 1, y + 1)
            cubicTo(x + 0.67f, y + 1 - p, x + 0.33f, y + 1 - p, x, y + 1)
            cubicTo(x + p, y + 0.67f, x + p, y + 0.33f, x, y)
            close()
        }
        PixelStyle.V_LINE -> {
            val top = if (dark(col, row - 1)) 0f else 0.4f
            val bottom = if (dark(col, row + 1)) 0f else 0.4f
            roundRect(x + 0.1f, y, x + 0.9f, y + 1, top, top, bottom, bottom)
        }
        PixelStyle.H_LINE -> {
            val left = if (dark(col - 1, row)) 0f else 0.4f
            val right = if (dark(col + 1, row)) 0f else 0.4f
            roundRect(x, y + 0.1f, x + 1, y + 0.9f, left, right, right, left)
        }
    }
}

/** A module that rounds only its free corners. With [diagonal], modules touching at a corner join too. */
private fun PathSink.joined(
    col: Int, row: Int, origin: Float, radius: Float, diagonal: Boolean, dark: (Int, Int) -> Boolean,
) {
    fun corner(dx: Int, dy: Int): Float {
        val connected = dark(col + dx, row) || dark(col, row + dy) || (diagonal && dark(col + dx, row + dy))
        return if (connected) 0f else radius
    }
    val x = origin + col
    val y = origin + row
    roundRect(x, y, x + 1, y + 1, corner(-1, -1), corner(1, -1), corner(1, 1), corner(-1, 1))
}

/** Fills the inner corners of the light module at ([col], [row]), which makes the joined styles flow. */
internal fun PathSink.fillets(style: PixelStyle, col: Int, row: Int, origin: Float, dark: (Int, Int) -> Boolean) {
    val radius = when (style) {
        PixelStyle.LIQUID -> 0.4f
        PixelStyle.SMOOTH -> 0.22f
        PixelStyle.BLOB -> 0.35f
        else -> return
    }
    for (dy in intArrayOf(-1, 1)) {
        for (dx in intArrayOf(-1, 1)) {
            if (!dark(col + dx, row) || !dark(col, row + dy)) continue
            // Without a diagonal module the two neighbors have rounded corners here, except for BLOB
            if (style != PixelStyle.BLOB && !dark(col + dx, row + dy)) continue
            val x = origin + col + if (dx > 0) 1 else 0
            val y = origin + row + if (dy > 0) 1 else 0
            val rx = -dx * radius
            val ry = -dy * radius
            val k = 1 - ARC
            // Both branches run clockwise like all other shapes, so that overlaps never cancel out
            moveTo(x, y)
            if (dx == dy) {
                lineTo(x + rx, y)
                cubicTo(x + rx * k, y, x, y + ry * k, x, y + ry)
            } else {
                lineTo(x, y + ry)
                cubicTo(x, y + ry * k, x + rx * k, y, x + rx, y)
            }
            close()
        }
    }
}
