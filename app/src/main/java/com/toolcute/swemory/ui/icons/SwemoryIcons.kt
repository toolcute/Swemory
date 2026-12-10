package com.toolcute.swemory.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Swemory's little icon family. Drawn on a 24 x 24 grid with thick strokes,
 * soft corners and a friendly amount of air inside.
 */
object SwemoryIcons {

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()

    private fun ImageVector.Builder.fill(
        data: String,
        evenOdd: Boolean = false,
    ) {
        addPath(
            pathData = PathParser().parsePathString(data).toNodes(),
            pathFillType = if (evenOdd) PathFillType.EvenOdd else PathFillType.NonZero,
            fill = SolidColor(Color.White),
        )
    }

    private fun ImageVector.Builder.stroke(
        data: String,
        width: Float = 1.9f,
        cap: StrokeCap = StrokeCap.Round,
        join: StrokeJoin = StrokeJoin.Round,
    ) {
        addPath(
            pathData = PathParser().parsePathString(data).toNodes(),
            stroke = SolidColor(Color.White),
            strokeLineWidth = width * 1.28f,
            strokeLineCap = cap,
            strokeLineJoin = join,
        )
    }

    private fun circle(cx: Float, cy: Float, radius: Float): String {
        val left = cx - radius
        val right = cx + radius
        return "M$left,$cy A$radius,$radius 0 1 1 $right,$cy A$radius,$radius 0 1 1 $left,$cy Z"
    }

    private fun roundRect(left: Float, top: Float, right: Float, bottom: Float, radius: Float): String {
        val r = radius
        return buildString {
            append("M").append(left + r).append(",").append(top)
            append(" H").append(right - r)
            append(" A").append(r).append(",").append(r).append(" 0 0 1 ").append(right).append(",").append(top + r)
            append(" V").append(bottom - r)
            append(" A").append(r).append(",").append(r).append(" 0 0 1 ").append(right - r).append(",").append(bottom)
            append(" H").append(left + r)
            append(" A").append(r).append(",").append(r).append(" 0 0 1 ").append(left).append(",").append(bottom - r)
            append(" V").append(top + r)
            append(" A").append(r).append(",").append(r).append(" 0 0 1 ").append(left + r).append(",").append(top)
            append(" Z")
        }
    }

    private fun sparkle(cx: Float, cy: Float, size: Float): String = buildString {
        append("M").append(cx).append(",").append(cy - size)
        append(" C").append(cx + size * 0.22f).append(",").append(cy - size * 0.22f)
        append(" ").append(cx + size * 0.78f).append(",").append(cy - size * 0.78f)
        append(" ").append(cx + size).append(",").append(cy)
        append(" C").append(cx + size * 0.78f).append(",").append(cy + size * 0.22f)
        append(" ").append(cx + size * 0.22f).append(",").append(cy + size * 0.78f)
        append(" ").append(cx).append(",").append(cy + size)
        append(" C").append(cx - size * 0.22f).append(",").append(cy + size * 0.78f)
        append(" ").append(cx - size * 0.78f).append(",").append(cy + size * 0.22f)
        append(" ").append(cx - size).append(",").append(cy)
        append(" C").append(cx - size * 0.78f).append(",").append(cy - size * 0.22f)
        append(" ").append(cx - size * 0.22f).append(",").append(cy - size * 0.78f)
        append(" ").append(cx).append(",").append(cy - size)
        append(" Z")
    }

    private fun ray(cx: Float, cy: Float, inner: Float, outer: Float, degrees: Int): String {
        val a = Math.toRadians(degrees.toDouble())
        val x1 = cx + (cos(a) * inner).toFloat()
        val y1 = cy + (sin(a) * inner).toFloat()
        val x2 = cx + (cos(a) * outer).toFloat()
        val y2 = cy + (sin(a) * outer).toFloat()
        return "M$x1,$y1 L$x2,$y2"
    }

    // Navigation and core actions

    val Pantry: ImageVector = icon("Pantry") {
        fill(
            roundRect(3f, 3f, 21f, 21f, 5.5f) +
                roundRect(6f, 6f, 18f, 18f, 3.5f),
            evenOdd = true,
        )
        fill(circle(9.2f, 9.2f, 1.7f))
        fill("M6.5,16.8 L10,12.8 L12.3,15.1 L14.2,13.1 L17.5,16.8 Z")
    }

    val Camera: ImageVector = icon("Camera") {
        fill(
            "M5.2,7 H8.1 L9.4,4.7 C9.7,4.2 10.2,3.9 10.8,3.9 H13.2 C13.8,3.9 14.3,4.2 14.6,4.7 L15.9,7 H18.8 " +
                "C20.6,7 22,8.4 22,10.2 V18 C22,19.8 20.6,21.2 18.8,21.2 H5.2 C3.4,21.2 2,19.8 2,18 V10.2 " +
                "C2,8.4 3.4,7 5.2,7 Z " +
                circle(12f, 13.8f, 4.5f),
            evenOdd = true,
        )
        fill(circle(12f, 13.8f, 2.3f))
        fill(circle(18.4f, 9.6f, 0.9f))
    }

    val Map: ImageVector = icon("Map") {
        fill(
            circle(12f, 12f, 9.4f) +
                "M6.4,7.3 C7.9,5.9 10,6 11.5,7 C12.8,8 13.5,9.6 12.6,11 C11.8,12.3 10.2,12.6 9.2,13.4 " +
                "C8,14.3 7.7,15.8 6.4,16 C4.9,16.3 3.8,15 3.9,13.5 C4.1,11 5.1,8.9 6.4,7.3 Z " +
                "M15.7,5.8 C17.5,6.2 19.2,7.5 20,9.1 C20.7,10.5 20.6,12.1 19.7,13.2 C18.8,14.3 17.2,14.4 16.1,13.7 " +
                "C15.1,13 14.8,11.7 15.2,10.5 C15.6,9.2 15,7.9 15.7,5.8 Z " +
                "M8,18.4 C9,17.8 10.4,17.9 11.2,18.6 C12,19.3 11.9,20.5 11,20.9 C10.2,21.3 9.1,21 8.6,20.2 " +
                "C8.2,19.7 7.7,18.9 8,18.4 Z",
            evenOdd = true,
        )
    }

    val Person: ImageVector = icon("Person") {
        stroke(circle(12f, 12f, 9.2f), 1.8f)
        fill(circle(12f, 9.2f, 3.1f))
        fill(
            "M5.4,19.1 C6.2,15.7 8.7,13.5 12,13.5 C15.3,13.5 17.8,15.7 18.6,19.1 " +
                "C16.8,20.5 14.5,21.2 12,21.2 C9.5,21.2 7.2,20.5 5.4,19.1 Z",
        )
    }

    val Experience: ImageVector = icon("Experience") {
        fill(
            "M12,3.6 C15.5,3.6 18.3,6.4 18.3,9.9 C18.3,12 17.3,13.7 15.8,14.9 " +
                "C15.3,15.3 15,15.8 14.9,16.4 H9.1 C9,15.8 8.7,15.3 8.2,14.9 " +
                "C6.7,13.7 5.7,12 5.7,9.9 C5.7,6.4 8.5,3.6 12,3.6 Z",
        )
        fill(roundRect(9.3f, 17.3f, 14.7f, 19.4f, 1f))
        fill("M3.2,5.2 L3.7,6.4 L4.9,6.9 L3.7,7.4 L3.2,8.6 L2.7,7.4 L1.5,6.9 L2.7,6.4 Z")
        fill("M20.5,2.2 L20.9,3.2 L21.9,3.6 L20.9,4 L20.5,5 L20.1,4 L19.1,3.6 L20.1,3.2 Z")
        fill("M19.6,15.8 L20,16.8 L21,17.2 L20,17.6 L19.6,18.6 L19.2,17.6 L18.2,17.2 L19.2,16.8 Z")
    }

    val Store: ImageVector = icon("Store") {
        fill("M4,10.2 L5.3,4.7 H18.7 L20,10.2 C20,11.5 19.1,12.4 17.9,12.4 C16.9,12.4 16,11.8 15.8,10.8 C15.6,11.8 14.8,12.4 13.8,12.4 C12.8,12.4 12,11.8 11.8,10.8 C11.6,11.8 10.8,12.4 9.8,12.4 C8.8,12.4 8,11.8 7.8,10.8 C7.6,11.8 6.7,12.4 5.7,12.4 C4.7,12.4 4,11.5 4,10.2 Z")
        stroke(roundRect(5f, 13.3f, 19f, 21f, 2.2f), 1.7f)
        stroke("M10,13.3 V21", 1.7f)
    }

    val PhoneBook: ImageVector = icon("PhoneBook") {
        stroke(roundRect(4.2f, 2.8f, 19.8f, 21.2f, 3.2f), 1.7f)
        stroke("M7.4,2.8 V21.2", 1.7f)
        fill(circle(13.6f, 8.5f, 2.4f))
        stroke("M9.7,15.5 C10.3,13.8 11.8,12.8 13.6,12.8 C15.4,12.8 16.9,13.8 17.5,15.5", 1.7f)
    }

    // A rounded heart marks special memories.
    val Sparkle: ImageVector = icon("Sparkle") {
        fill(
            "M12,21.2 C12,21.2 3.2,15.6 3.2,8.9 C3.2,5.7 5.7,3.3 8.7,3.3 " +
                "C10.4,3.3 11.6,4.2 12,5.2 C12.4,4.2 13.6,3.3 15.3,3.3 " +
                "C18.3,3.3 20.8,5.7 20.8,8.9 C20.8,15.6 12,21.2 12,21.2 Z",
        )
    }

    val Share: ImageVector = icon("Share") {
        fill(circle(18f, 5.4f, 2.6f))
        fill(circle(6f, 12f, 2.6f))
        fill(circle(18f, 18.6f, 2.6f))
        stroke("M8,11 L16,6.4 M8,13 L16,17.6", 2f)
    }

    val Download: ImageVector = icon("Download") {
        stroke("M12,3 V15.2 M7.8,11 L12,15.2 L16.2,11", 2.2f)
        stroke("M4,16 V18.2 C4,19.8 5.2,21 6.8,21 H17.2 C18.8,21 20,19.8 20,18.2 V16", 2f)
    }

    val Info: ImageVector = icon("Info") {
        stroke(circle(12f, 12f, 9.2f), 1.9f)
        fill(circle(12f, 7.5f, 1.35f))
        stroke("M12,11 V17", 2.2f)
    }

    val Settings: ImageVector = icon("Settings") {
        val cx = 12f
        val cy = 12f
        val r = 8.1f
        for (i in 0 until 8) {
            val a = Math.toRadians((i * 45).toDouble())
            fill(circle(cx + (cos(a) * r).toFloat(), cy + (sin(a) * r).toFloat(), 1.6f))
        }
        stroke(circle(cx, cy, 5.3f), 2.2f)
        fill(circle(cx, cy, 2.1f))
    }

    val Edit: ImageVector = icon("Edit") {
        fill(
            "M5,19.2 L6.2,15.2 L16.6,4.8 C17.4,4 18.7,4 19.5,4.8 L19.6,4.9 " +
                "C20.4,5.7 20.4,7 19.6,7.8 L9.2,18.2 Z",
        )
        fill("M4.2,19.8 L8.2,18.8 L5.2,15.8 Z")
    }

    val Lock: ImageVector = icon("Lock") {
        stroke("M8,10 V8 C8,5.8 9.8,4 12,4 C14.2,4 16,5.8 16,8 V10", 2.1f)
        fill(
            roundRect(5f, 10f, 19f, 21f, 4f) +
                "M12,13.4 C11.2,13.4 10.5,14.1 10.5,14.9 C10.5,15.5 10.8,16 11.3,16.3 V18 H12.7 " +
                "V16.3 C13.2,16 13.5,15.5 13.5,14.9 C13.5,14.1 12.8,13.4 12,13.4 Z",
            evenOdd = true,
        )
    }

    val ArrowBack: ImageVector = icon("ArrowBack") {
        stroke("M19,12 H5 M10,7 L5,12 L10,17", 2.3f)
    }

    val Close: ImageVector = icon("Close") {
        stroke("M6,6 L18,18 M18,6 L6,18", 2.3f)
    }

    val Check: ImageVector = icon("Check") {
        stroke("M5,12.8 L9.8,17.6 L19,7", 2.5f)
    }

    val Delete: ImageVector = icon("Delete") {
        stroke("M4,7 H20 M9,7 V4.2 H15 V7", 2f)
        stroke("M6,7 H18 V19 C18,20.2 17,21.2 15.8,21.2 H8.2 C7,21.2 6,20.2 6,19 Z", 2f)
        stroke("M10,11 V17.2 M14,11 V17.2", 1.8f)
    }

    val Refresh: ImageVector = icon("Refresh") {
        fill(
            "M17.4,6.2 C15.9,4.8 14,4 12,4 C7.6,4 4,7.6 4,12 C4,16.4 7.6,20 12,20 " +
                "C15.7,20 18.8,17.5 19.8,14.2 H17.6 C16.7,16.3 14.5,17.8 12,17.8 C8.8,17.8 6.2,15.2 6.2,12 " +
                "C6.2,8.8 8.8,6.2 12,6.2 C13.7,6.2 15.2,6.9 16.3,8 L13.2,11.1 H20.4 V3.9 Z",
        )
    }

    val External: ImageVector = icon("External") {
        stroke("M14,4 H20 V10 M20,4 L11,13", 2f)
        stroke("M18,14 V18 C18,19.7 16.7,21 15,21 H6 C4.3,21 3,19.7 3,18 V9 C3,7.3 4.3,6 6,6 H10", 2f)
    }

    val LocationPin: ImageVector = icon("LocationPin") {
        fill(
            "M12,2 C7.6,2 4,5.6 4,10 C4,15.2 10.1,21.2 11.1,22.1 C11.6,22.6 12.4,22.6 12.9,22.1 " +
                "C13.9,21.2 20,15.2 20,10 C20,5.6 16.4,2 12,2 Z " +
                circle(12f, 10f, 3f),
            evenOdd = true,
        )
    }

    val LocationOff: ImageVector = icon("LocationOff") {
        stroke(
            "M12,2.6 C8.1,2.6 4.9,5.8 4.9,9.7 C4.9,14.4 10.6,20.2 11.4,21 " +
                "C11.8,21.4 12.5,21.4 12.9,21 C13.8,20.1 19.4,14.3 19.4,9.7 " +
                "C19.4,6.8 17.5,4.4 14.8,3.3 M14.9,7.9 C15.7,8.7 16.2,9.7 16.2,10.8 " +
                "C16.2,12.2 15.1,13.3 13.7,13.3 C12.3,13.3 11.2,12.2 11.2,10.8 " +
                "C11.2,9.4 12.3,8.3 13.7,8.3 C13.9,8.3 14.1,8.3 14.3,8.4",
            1.9f,
        )
        stroke("M3.5,3.5 L20.5,20.5", 2.3f)
    }

    val Flip: ImageVector = icon("Flip") {
        stroke("M4,8 H16 M12,4 L16,8 L12,12", 2f)
        stroke("M20,16 H8 M12,12 L8,16 L12,20", 2f)
    }

    val Calendar: ImageVector = icon("Calendar") {
        stroke(roundRect(3.2f, 5.2f, 20.8f, 21f, 4.2f), 1.9f)
        stroke("M3.2,10 H20.8", 1.8f)
        stroke("M8,3.2 V7 M16,3.2 V7", 2f)
        fill(circle(8f, 14.2f, 1.35f))
        fill(circle(12f, 14.2f, 1.35f))
        fill(circle(16f, 14.2f, 1.35f))
        fill(circle(8f, 18f, 1.35f))
        fill(circle(12f, 18f, 1.35f))
    }

    val Clock: ImageVector = icon("Clock") {
        stroke(circle(12f, 12f, 9.2f), 1.9f)
        stroke("M12,6.8 V12 L15.8,14.3", 2.2f)
    }

    val Globe: ImageVector = icon("Globe") {
        stroke(circle(12f, 12f, 9.2f), 1.9f)
        stroke("M3.2,9 H20.8 M3.2,15 H20.8", 1.6f)
        stroke(
            "M12,2.8 C8.7,5.2 7.3,8.4 7.3,12 C7.3,15.6 8.7,18.8 12,21.2 " +
                "C15.3,18.8 16.7,15.6 16.7,12 C16.7,8.4 15.3,5.2 12,2.8 Z",
            1.6f,
        )
    }

    val Brush: ImageVector = icon("Brush") {
        fill(
            "M5,19 L6.1,15.4 L16.4,5.1 C17.2,4.3 18.4,4.3 19.2,5.1 L19.3,5.2 " +
                "C20.1,6 20.1,7.2 19.3,8 L9,18.3 Z",
        )
        fill("M3.8,20.2 L8,19.1 L4.9,16 Z")
        stroke("M14.9,6.6 L17.8,9.5", 1.5f)
    }

    val Watermark: ImageVector = icon("Watermark") {
        stroke(roundRect(4.2f, 4.2f, 19.8f, 19.8f, 4.5f), 1.8f)
        fill(sparkle(12f, 10.2f, 3.3f))
        stroke("M7.5,15.6 H16.5", 1.8f)
    }

    val Swap: ImageVector = icon("Swap") {
        stroke("M4,8.4 H19.2 M15.4,4.6 L19.2,8.4 L15.4,12.2", 2f)
        stroke("M20,15.6 H4.8 M8.6,11.8 L4.8,15.6 L8.6,19.4", 2f)
    }

    val Merge: ImageVector = icon("Merge") {
        stroke("M7,4 C7,6.6 7.8,8.6 9.4,10.2 C10.2,11 11.2,11.6 12,11.6 " +
            "C12.8,11.6 13.8,11 14.6,10.2 C16.2,8.6 17,6.6 17,4", 2f)
        stroke("M12,11.6 V19.6 M8.8,16.4 L12,19.6 L15.2,16.4", 2.1f)
    }

    val RandomPhoto: ImageVector = icon("RandomPhoto") {
        stroke(roundRect(4f, 4f, 20f, 20f, 5f), 2f)
        fill(circle(8.3f, 8.3f, 1.5f))
        fill(circle(12f, 12f, 1.5f))
        fill(circle(15.7f, 15.7f, 1.5f))
    }

    // Ten vibes

    val Mug: ImageVector = icon("Mug") {
        fill("M4.5,8 H16.5 V14.3 C16.5,17.9 13.8,20.6 10.5,20.6 C7.2,20.6 4.5,17.9 4.5,14.3 Z")
        stroke("M16.5,10.2 H18.3 C20.2,10.2 21.6,11.7 21.6,13.6 C21.6,15.5 20.2,17 18.3,17 H16.5", 2.2f)
        stroke("M8,3.2 C8,4.4 9,4.4 9,5.6 M11.8,3.2 C11.8,4.4 12.8,4.4 12.8,5.6", 1.8f)
        stroke("M3.6,21.2 H17.4", 1.8f)
    }

    val Leaf: ImageVector = icon("Leaf") {
        fill("M3.8,20.2 C3.9,10.4 10.6,3.8 20.2,3.8 C20.2,13.5 13.5,20.2 3.8,20.2 Z")
        stroke("M3.8,20.2 L7.2,16.8", 2.8f)
    }

    val Sun: ImageVector = icon("Sun") {
        fill(circle(12f, 12f, 5.6f))
        for (i in 0 until 8) {
            stroke(ray(12f, 12f, 7.4f, 9.4f, i * 45), 2.3f)
        }
    }

    val Moon: ImageVector = icon("Moon") {
        fill(
            "M15.2,3 C11.1,3.5 7.6,7.2 7.6,12 C7.6,16.8 11.1,20.5 15.2,21 " +
                "C15.6,21 15.9,20.6 15.8,20.2 C13.5,18.1 12.1,15.2 12.1,12 " +
                "C12.1,8.8 13.5,5.9 15.8,3.8 C15.9,3.4 15.6,3 15.2,3 Z",
        )
    }

    val Flower: ImageVector = icon("Flower") {
        val petals = buildString {
            append(circle(12f, 6f, 3.6f))
            append(circle(17.2f, 9.8f, 3.6f))
            append(circle(15.2f, 15.8f, 3.6f))
            append(circle(8.8f, 15.8f, 3.6f))
            append(circle(6.8f, 9.8f, 3.6f))
            append(circle(12f, 11.4f, 3.2f))
        }
        fill(petals, evenOdd = true)
        fill(circle(12f, 11.4f, 1.3f))
    }

    val Cloud: ImageVector = icon("Cloud") {
        fill(
            "M7.3,18.4 C4.4,18.4 2,16.1 2,13.3 C2,10.8 3.9,8.7 6.4,8.3 " +
                "C7.3,5.2 10.1,3 13.4,3 C17,3 20,5.8 20.4,9.4 C22,10.1 23,11.6 23,13.4 " +
                "C23,16.1 20.8,18.3 18.1,18.3 Z",
        )
    }

    val Drop: ImageVector = icon("Drop") {
        fill(
            "M12,2 C12,2 4,9.5 4,15 C4,19.2 7.6,22 12,22 C16.4,22 20,19.2 20,15 " +
                "C20,9.5 12,2 12,2 Z",
        )
    }

    val Flame: ImageVector = icon("Flame") {
        fill(
            "M16.8,6.2 C12.2,6.4 8.3,9.7 7.1,14.1 C6.1,17.5 7.7,20.6 10.8,21.4 " +
                "C11.9,21.7 12.9,21 12.9,19.9 C12.9,18.9 12.1,18.2 12.1,16.8 " +
                "C12.1,13.4 14.5,10.6 18,9.8 C19,9.6 19.8,8.8 19.8,7.8 " +
                "C19.8,6.8 18.9,6 17.9,6 Z",
        )
        stroke("M18,6 C18.8,4.9 19.5,3.7 19.7,2.4", 2.2f)
        fill("M19.4,3.9 C20.7,3.7 21.8,2.9 22.2,1.6 C20.8,1.8 19.6,2.6 19.1,3.7 Z")
    }

    val Feather: ImageVector = icon("Feather") {
        fill(
            "M8,6.5 C10,5 14,5 16,6.5 C18,8 18.5,11 17.5,13 " +
                "C16.5,15 14.5,16 12,16 C9.5,16 7.5,15 6.5,13 C5.5,11 6,8 8,6.5 Z",
        )
        stroke("M5.5,17.8 C7.5,19 16.5,19 18.5,17.8", 2.1f)
        stroke("M3.2,20.4 C7,22 17,22 20.8,20.4", 2.1f)
    }

    val Sunrise: ImageVector = icon("Sunrise") {
        fill(circle(12f, 12f, 4.3f))
        for (i in 0 until 12) {
            stroke(ray(12f, 12f, 6.7f, 9.6f, i * 30), 2.4f)
        }
    }

    fun vibe(id: Int): ImageVector = when (id) {
        0 -> Mug
        1 -> Leaf
        2 -> Sun
        3 -> Moon
        4 -> Flower
        5 -> Cloud
        6 -> Drop
        7 -> Flame
        8 -> Feather
        else -> Sunrise
    }

    // A magnifier for hashtag and feed search.
    val Search: ImageVector = icon("Search") {
        stroke("M4.4,10.8 A6.4,6.4 0 1 0 17.2,10.8 A6.4,6.4 0 1 0 4.4,10.8 Z", 2f)
        stroke("M15.4,15.4 L20.2,20.2", 2.2f)
    }

    val Star: ImageVector = icon("Star") {
        fill("M12,2.6 L14.9,8.7 L21.5,9.5 L16.6,14.2 L18,20.8 L12,17.5 L6,20.8 L7.4,14.2 L2.5,9.5 L9.1,8.7 Z")
    }

    val Report: ImageVector = icon("Report") {
        stroke(circle(12f, 12f, 9.2f), 1.8f)
        stroke("M12,6.4 V13.2", 2.4f)
        fill(circle(12f, 17f, 1.25f))
    }

    val Feed: ImageVector = icon("Feed") {
        stroke(roundRect(3f, 3.4f, 21f, 20.6f, 5.2f), 1.7f)
        stroke("M7.2,8.4 H16.8", 1.7f)
        stroke("M7.2,12 H16.8", 1.7f)
        stroke("M7.2,15.6 H13.4", 1.7f)
        fill(circle(7.2f, 8.4f, 0.9f))
        fill(circle(7.2f, 12f, 0.9f))
        fill(circle(7.2f, 15.6f, 0.9f))
    }

    val Shield: ImageVector = icon("Shield") {
        fill("M12,2.2 L20,5.4 V11.2 C20,16.2 16.7,20.3 12,21.9 C7.3,20.3 4,16.2 4,11.2 V5.4 Z")
        stroke("M8.6,12.1 L11.1,14.6 L15.7,9.8", 1.8f)
    }

    val Play: ImageVector = icon("Play") {
        fill("M8,4.8 L19.2,12 L8,19.2 Z")
    }

    val Pause: ImageVector = icon("Pause") {
        fill("M6.8,5 H10 V19 H6.8 Z M14,5 H17.2 V19 H14 Z")
    }

    val Plus: ImageVector = icon("Plus") {
        stroke("M12,4.8 V19.2 M4.8,12 H19.2", 2.2f)
    }

    val Heart: ImageVector = icon("Heart") {
        fill("M12,21 C12,21 3,15.1 3,9.1 C3,5.9 5.4,3.6 8.4,3.6 C10,3.6 11.3,4.4 12,5.6 C12.7,4.4 14,3.6 15.6,3.6 C18.6,3.6 21,5.9 21,9.1 C21,15.1 12,21 12,21 Z")
    }

    val all: List<ImageVector> = listOf(
        Pantry, Camera, Map, Person, Feed, Shield, Report, Star, Experience, Store, PhoneBook, Sparkle, Share, Download, Info, Settings, Edit,
        Lock, ArrowBack, Close, Check, Delete, Refresh, External, LocationPin, LocationOff,
        Flip, Calendar, Clock, Globe, Brush, Watermark, Swap, Merge, RandomPhoto, Mug, Leaf, Sun, Moon,
        Flower, Cloud, Drop, Flame, Feather, Sunrise, Play, Pause, Plus, Heart,
    )
}
