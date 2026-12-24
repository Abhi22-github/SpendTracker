package com.roaa.expensetracker.composable

import com.roaa.expensetracker.composable.harmonize.blend.Blend
import com.roaa.expensetracker.composable.harmonize.hct.Cam16
import com.roaa.expensetracker.composable.harmonize.hct.Hct
import com.roaa.expensetracker.composable.harmonize.palettes.TonalPalette
import com.roaa.expensetracker.composable.harmonize.scheme.Scheme
import com.roaa.expensetracker.composable.harmonize.score.Score
import com.roaa.expensetracker.composable.harmonize.utils.ColorUtils
import com.roaa.expensetracker.composable.harmonize.utils.MathUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Expected colors come from the published Material color reference values. */
class MaterialColorTest {
    private val red = 0xffff0000.toInt()
    private val green = 0xff00ff00.toInt()
    private val blue = 0xff0000ff.toInt()

    @Test
    fun `scheme from blue`() {
        assertEquals(0xff343dff.toInt(), Scheme.light(blue).primary)
        assertEquals(0xffbec2ff.toInt(), Scheme.dark(blue).primary)
        assertNotEquals(Scheme.lightContent(blue).surface, Scheme.darkContent(blue).surface)
    }

    @Test
    fun `every scheme role can be replaced`() {
        val roles = Scheme::class.java.methods.filter { it.name.startsWith("with") }
        assertEquals(27, roles.size)
        roles.forEachIndexed { index, with ->
            val role = with.name.removePrefix("with")
            val scheme = Scheme.light(blue)
            val getter = Scheme::class.java.getMethod("get$role")
            with.invoke(scheme, index)
            assertEquals(role, index, getter.invoke(scheme))
            Scheme::class.java.getMethod("set$role", Int::class.java).invoke(scheme, -index - 1)
            assertEquals(role, -index - 1, getter.invoke(scheme))
        }
    }

    @Test
    fun `cam16 of red`() {
        val cam = Cam16.fromInt(red)
        assertEquals(27.408, cam.hue, 0.01)
        assertEquals(113.357, cam.chroma, 0.01)
        assertEquals(46.445, cam.j, 0.01)
        assertEquals(89.494, cam.m, 0.01)
        assertEquals(91.889, cam.s, 0.01)
        assertEquals(105.988, cam.q, 0.01)
    }

    @Test
    fun `cam16 converts back to the same color`() {
        for (color in listOf(red, green, blue, 0xff808080.toInt())) {
            val cam = Cam16.fromInt(color)
            assertEquals(color, cam.toInt())
            assertEquals(color, Cam16.fromUcs(cam.jstar, cam.astar, cam.bstar).toInt())
        }
    }

    @Test
    fun `hct setters move one dimension`() {
        val hct = Hct.fromInt(blue)
        assertEquals(blue, hct.toInt())
        hct.setTone(90.0)
        assertEquals(90.0, hct.tone, 0.5)
        hct.setChroma(10.0)
        assertEquals(10.0, hct.chroma, 1.0)
        hct.setHue(120.0)
        assertEquals(120.0, hct.hue, 3.0)
    }

    @Test
    fun `tonal palette ends in black and white`() {
        val palette = TonalPalette.fromInt(blue)
        assertEquals(0xff000000.toInt(), palette.tone(0))
        assertEquals(0xffffffff.toInt(), palette.tone(100))
        assertEquals(palette.tone(40), palette.tone(40.0))
    }

    @Test
    fun `blending`() {
        assertEquals(0xfffb0057.toInt(), Blend.harmonize(red, blue))
        assertEquals(red, Blend.cam16Ucs(red, blue, 0.0))
        assertEquals(blue, Blend.cam16Ucs(red, blue, 1.0))
        assertEquals(Hct.fromInt(red).tone, Hct.fromInt(Blend.hctHue(red, blue, 0.8)).tone, 1.0)
    }

    @Test
    fun `score ranks chromatic colors and falls back to google blue`() {
        assertEquals(listOf(red, green, blue), Score.score(mapOf(red to 1, green to 1, blue to 1)))
        assertEquals(listOf(0xff4285f4.toInt()), Score.score(mapOf(0xff000000.toInt() to 1)))
        assertEquals(1, Score.score(mapOf(red to 1, 0xfffe0000.toInt() to 1)).size)
    }

    @Test
    fun `color space conversions`() {
        val color = 0xff336699.toInt()
        assertEquals(listOf(255, 0x33, 0x66, 0x99), listOf(ColorUtils.alphaFromArgb(color),
            ColorUtils.redFromArgb(color), ColorUtils.greenFromArgb(color), ColorUtils.blueFromArgb(color)))
        assertTrue(ColorUtils.isOpaque(color))
        val xyz = ColorUtils.xyzFromArgb(color)
        assertEquals(color, ColorUtils.argbFromXyz(xyz[0], xyz[1], xyz[2]))
        val lab = ColorUtils.labFromArgb(color)
        assertEquals(color, ColorUtils.argbFromLab(lab[0], lab[1], lab[2]))
        assertEquals(50.0, ColorUtils.lstarFromArgb(ColorUtils.argbFromLstar(50.0)), 0.5)
        assertEquals(0xff000000.toInt(), ColorUtils.argbFromLab(0.0, 0.0, 0.0))
    }

    @Test
    fun `math helpers`() {
        assertEquals(listOf(-1, 0, 1), listOf(-2.0, 0.0, 3.0).map { MathUtils.signum(it) })
        assertEquals(listOf(0, 5, 10), listOf(-4, 5, 40).map { MathUtils.clampInt(0, 10, it) })
        assertEquals(listOf(0.0, 5.0, 10.0), listOf(-4.0, 5.0, 40.0).map { MathUtils.clampDouble(0.0, 10.0, it) })
        assertEquals(350, MathUtils.sanitizeDegreesInt(-10))
        assertEquals(20.0, MathUtils.differenceDegrees(350.0, 10.0), 0.0)
        assertEquals(1.0, MathUtils.rotationDirection(350.0, 10.0), 0.0)
        assertEquals(-1.0, MathUtils.rotationDirection(10.0, 350.0), 0.0)
        assertEquals(2.5, MathUtils.lerp(0.0, 10.0, 0.25), 0.0)
    }
}
