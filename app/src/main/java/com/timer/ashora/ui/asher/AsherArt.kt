package com.timer.ashora.ui.asher

import com.timer.ashora.data.model.AsherActivity
import com.timer.ashora.data.model.AsherMood
import com.timer.ashora.data.model.RoomTheme

/**
 * Asher's atelier.
 *
 * One consistent silver-grey cat, drawn procedurally so his proportions, palette and
 * face are identical everywhere. What changes between activities is his pose, the
 * things he holds and the little room around him: a study desk, a laptop, an open
 * book, a tiny kitchen, a broom, an exercise mat, his cushion or a mug of tea.
 */
object AsherArt {

    const val WIDTH = 96
    const val HEIGHT = 64

    private const val GOLD = 0xFFC9A15A.toInt()
    private const val NIGHT_SKY = 0xFF2A3150.toInt()
    private const val DAY_SKY = 0xFFBFDCE4.toInt()
    private const val WARM_LAMP = 0xFFE7C98F.toInt()
    private const val SAGE_FABRIC = 0xFF9FB79A.toInt()
    private const val RUST_FABRIC = 0xFFC98C6F.toInt()
    private const val CUSHION_ROSE = 0xFFD9A6A2.toInt()

    fun render(
        activity: AsherActivity,
        dark: Boolean,
        theme: RoomTheme,
        tailFrame: Int,
        blink: Boolean,
        accessory: String?,
        mood: AsherMood = AsherMood.HAPPY,
        toy: String? = null,
    ): PixelGrid {
        val grid = PixelGrid(WIDTH, HEIGHT)
        val palette = Palette(dark, theme, skinFor(dark))
        drawRoom(grid, palette, activity)
        drawAsher(grid, palette, activity, tailFrame, blink, accessory, mood, toy)
        drawForeground(grid, palette, activity)
        return grid
    }

    // region palette

    private class Skin(
        val outline: Int,
        val fur: Int,
        val furLight: Int,
        val furShade: Int,
        val furDeep: Int,
        val cream: Int,
        val creamShade: Int,
        val pink: Int,
        val pinkDeep: Int,
        val blush: Int,
        val eye: Int,
        val iris: Int,
        val pupil: Int,
        val shine: Int,
        val nose: Int,
        val whisker: Int,
    )

    private class Palette(val dark: Boolean, theme: RoomTheme, val skin: Skin) {
        val wall: Int = if (dark) theme.wallDark.toInt() else theme.wallLight.toInt()
        val wallShade: Int = darken(wall, 0.05f)
        val wallLight: Int = lighten(wall, 0.07f)
        val trim: Int = if (dark) 0xFF4B3F35.toInt() else 0xFFD3BA96.toInt()
        val floor: Int = if (dark) 0xFF322A23.toInt() else 0xFFE6D2B3.toInt()
        val floorLine: Int = if (dark) 0xFF28211C.toInt() else 0xFFD5BC99.toInt()
        val rug: Int = if (dark) 0xFF4A3C32.toInt() else 0xFFF4DEC4.toInt()
        val rugEdge: Int = if (dark) 0xFF5C4A3E.toInt() else 0xFFE3C6A4.toInt()
        val accent: Int = if (dark) theme.accentDark.toInt() else theme.accentLight.toInt()
        val accentSoft: Int =
            if (dark) lighten(theme.accentDark.toInt(), 0.06f) else darken(theme.accentLight.toInt(), 0.08f)
        val wood: Int = if (dark) 0xFF6B4F3B.toInt() else 0xFFBE9169.toInt()
        val woodLight: Int = if (dark) 0xFF8A6A51.toInt() else 0xFFD3AA82.toInt()
        val woodDark: Int = if (dark) 0xFF503A2C.toInt() else 0xFF9C7250.toInt()
        val metal: Int = if (dark) 0xFF8E8A93.toInt() else 0xFFB4B1BA.toInt()
        val leaf: Int = if (dark) 0xFF6E8A65.toInt() else 0xFF8CA57F.toInt()
        val night: Boolean = dark || theme == RoomTheme.NIGHT
    }

    private fun skinFor(dark: Boolean) = Skin(
        outline = if (dark) 0xFF100C16.toInt() else 0xFF2E2437.toInt(),
        fur = if (dark) 0xFFC9BDD6.toInt() else 0xFFB4A5BE.toInt(),
        furLight = if (dark) 0xFFE4DBEE.toInt() else 0xFFD3C8DC.toInt(),
        furShade = if (dark) 0xFFAA9DB8.toInt() else 0xFF97879F.toInt(),
        furDeep = if (dark) 0xFF9184A0.toInt() else 0xFF7E7088.toInt(),
        cream = if (dark) 0xFFF7EDDF.toInt() else 0xFFFFF3E0.toInt(),
        creamShade = if (dark) 0xFFD9C9B6.toInt() else 0xFFE8D6C0.toInt(),
        pink = if (dark) 0xFFF0A6B2.toInt() else 0xFFF3A9B6.toInt(),
        pinkDeep = if (dark) 0xFFD97C90.toInt() else 0xFFDD8093.toInt(),
        blush = if (dark) 0xFFE0A0A6.toInt() else 0xFFF5B0B6.toInt(),
        eye = if (dark) 0xFF1D1424.toInt() else 0xFF33273A.toInt(),
        iris = if (dark) 0xFFD8AE6C.toInt() else 0xFFD0A15F.toInt(),
        pupil = 0xFF1B1220.toInt(),
        shine = 0xFFFFFFFF.toInt(),
        nose = if (dark) 0xFFE88FA0.toInt() else 0xFFE9889A.toInt(),
        whisker = if (dark) 0xFFF1E5D6.toInt() else 0xFFF6E9D8.toInt(),
    )

    // endregion

    // region room

    private fun drawRoom(g: PixelGrid, p: Palette, activity: AsherActivity) {
        g.rect(0, 0, WIDTH, 37, p.wall)
        g.ellipse(46f, 23f, 32f, 23f, darken(p.wall, 0.03f))
        for (x in 10 until WIDTH step 14) {
            g.rect(x, 0, 1, 33, p.wallShade)
        }
        g.rect(0, 0, WIDTH, 2, p.wallLight)
        g.rect(0, 33, WIDTH, 4, p.trim)
        g.rect(0, 33, WIDTH, 1, lighten(p.trim, 0.14f))

        g.rect(0, 37, WIDTH, HEIGHT - 37, p.floor)
        var y = 41
        while (y < HEIGHT) {
            g.rect(0, y, WIDTH, 1, p.floorLine)
            y += 5
        }
        g.rect(18, 37, 1, 4, p.floorLine)
        g.rect(60, 42, 1, 5, p.floorLine)
        g.rect(84, 46, 1, 5, p.floorLine)

        g.ellipse(46f, 56f, 30f, 7f, p.rugEdge)
        g.ellipse(46f, 55.4f, 27.4f, 5.8f, p.rug)
        g.ellipse(46f, 55.4f, 17f, 3.4f, darken(p.rug, 0.04f))

        drawWindow(g, p)

        when (activity) {
            AsherActivity.STUDY, AsherActivity.READING, AsherActivity.REST,
            AsherActivity.PERSONAL, AsherActivity.CUSTOM -> drawShelf(g, p)
            else -> Unit
        }

        when (activity) {
            AsherActivity.STUDY -> {
                drawBookStack(g, 74, 47)
                drawBookStack(g, 80, 54)
            }

            AsherActivity.WORK -> drawWallClock(g, p, 47f, 11f)

            AsherActivity.READING -> {
                // Floor lamp in the corner.
                g.rect(84, 24, 2, 22, p.metal)
                g.rect(79, 46, 12, 2, p.metal)
                g.triangle(77f, 24f, 91f, 24f, 84f, 15f, WARM_LAMP)
                g.rect(77, 24, 15, 2, darken(WARM_LAMP, 0.18f))
                g.ellipse(84f, 27f, 6f, 3f, mix(p.floor, WARM_LAMP, 0.3f))
            }

            AsherActivity.COOKING -> {
                // Tiled splashback and a rail of little utensils.
                for (ty in 4..28 step 5) {
                    g.rect(2, ty, 34, 1, p.wallShade)
                }
                g.rect(4, 11, 24, 1, p.metal)
                g.line(10f, 11f, 10f, 17f, p.metal, 1)
                g.ellipse(10f, 18.4f, 2f, 2.6f, p.metal)
                g.line(17f, 11f, 17f, 15f, p.metal, 1)
                g.rect(15, 15, 5, 3, p.woodLight)
                g.line(24f, 11f, 24f, 16f, p.metal, 1)
                g.rect(22, 16, 4, 4, p.metal)
            }

            AsherActivity.CLEANING -> {
                // Framed print, so the room stays friendly while he tidies.
                g.rect(39, 6, 20, 14, p.woodDark)
                g.rect(41, 8, 16, 10, p.skin.cream)
                g.triangle(41f, 18f, 57f, 18f, 49f, 10f, p.leaf)
                g.ellipse(52f, 12f, 2.6f, 2.6f, WARM_LAMP)
            }

            AsherActivity.EXERCISE -> {
                g.rect(36, 6, 16, 18, p.skin.cream)
                g.rect(38, 8, 12, 14, p.accentSoft)
                g.rect(41, 12, 6, 1, p.accent)
                g.rect(41, 15, 6, 1, p.accent)
                g.ellipse(44f, 19f, 2.4f, 1.2f, p.accent)
                g.rect(36, 5, 16, 1, p.woodDark)
            }

            AsherActivity.REST -> {
                // Cushion he naps on.
                g.ellipse(48f, 54f, 27f, 8f, darken(CUSHION_ROSE, 0.16f))
                g.ellipse(48f, 52.6f, 24f, 6.6f, CUSHION_ROSE)
                g.ellipse(48f, 52.4f, 16f, 4f, lighten(CUSHION_ROSE, 0.12f))
                val stars = listOf(12 to 8, 22 to 14, 30 to 6, 60 to 7, 34 to 20, 64 to 16)
                stars.forEach { (sx, sy) ->
                    g.rect(sx, sy, 1, 1, 0xFFF7E9BC.toInt())
                    g.rect(sx - 1, sy, 1, 1, 0x66F7E9BC.toInt())
                    g.rect(sx + 1, sy, 1, 1, 0x66F7E9BC.toInt())
                }
            }

            AsherActivity.PERSONAL, AsherActivity.CUSTOM -> {
                g.ellipse(46f, 13f, 9f, 8f, p.woodDark)
                g.ellipse(46f, 13f, 7.2f, 6.2f, 0xFFDCE7EA.toInt())
                g.triangle(43f, 16f, 49f, 16f, 46f, 11f, 0x99FFFFFF.toInt())
                g.rect(43, 15, 6, 1, 0x66FFFFFF.toInt())
            }
        }

        drawPlant(g, p, 10, 45)
    }

    private fun drawWindow(g: PixelGrid, p: Palette) {
        g.rect(64, 3, 30, 27, p.trim)
        g.rect(67, 6, 24, 21, if (p.night) NIGHT_SKY else DAY_SKY)
        if (p.night) {
            g.ellipse(85f, 12f, 3.2f, 3.2f, 0xFFF7ECC0.toInt())
            g.ellipse(83.4f, 11.4f, 2.4f, 2.4f, NIGHT_SKY)
            listOf(71 to 10, 76 to 17, 89 to 19, 74 to 23, 89 to 8, 80 to 6).forEach { (x, y) ->
                g.rect(x, y, 1, 1, 0xFFFFF6D8.toInt())
            }
        } else {
            g.ellipse(74f, 12f, 4.4f, 2.4f, 0xFFFFFFFF.toInt())
            g.ellipse(78f, 12.6f, 3.2f, 2f, 0xFFFFFFFF.toInt())
            g.ellipse(80f, 21f, 3.2f, 1.4f, 0xFFDCEFF3.toInt())
        }
        g.rect(78, 6, 2, 21, p.trim)
        g.rect(67, 16, 24, 2, p.trim)
        g.rect(62, 29, 34, 3, p.trim)
        g.rect(62, 29, 34, 1, lighten(p.trim, 0.12f))
        g.rect(61, 3, 5, 27, p.accent)
        g.rect(61, 3, 2, 27, lighten(p.accent, 0.12f))
        g.rect(91, 3, 4, 27, p.accent)
        g.rect(93, 3, 2, 27, darken(p.accent, 0.12f))
        g.rect(60, 3, 35, 2, darken(p.trim, 0.25f))
    }

    private fun drawShelf(g: PixelGrid, p: Palette) {
        g.rect(3, 15, 24, 2, p.wood)
        g.rect(3, 24, 24, 2, p.wood)
        g.rect(3, 15, 24, 1, p.woodLight)
        val colors = if (p.dark) {
            listOf(0xFF9C7458, 0xFF7E9078, 0xFFA8736A, 0xFF8B8CA0, 0xFFC09A63)
        } else {
            listOf(0xFFC08A62, 0xFF8FA983, 0xFFC78477, 0xFF9CA0BB, 0xFFE0B77A)
        }.map { it.toInt() }
        var bx = 4
        colors.forEachIndexed { index, color ->
            val h = 5 + (index % 3)
            g.rect(bx, 15 - h, 3, h, color)
            g.rect(bx, 15 - h, 3, 1, lighten(color, 0.18f))
            bx += 4
        }
        colors.take(3).forEachIndexed { index, color ->
            val h = 5 + index
            g.rect(6 + index * 4, 24 - h, 3, h, color)
            g.rect(6 + index * 4, 24 - h, 3, 1, lighten(color, 0.16f))
        }
        // A little ceramic pot on the shelf.
        g.rect(20, 20, 4, 4, p.accent)
        g.ellipse(22f, 19f, 2f, 1.4f, darken(p.accent, 0.15f))
    }

    private fun drawPlant(g: PixelGrid, p: Palette, x: Int, y: Int) {
        g.rect(x, y, 7, 8, p.woodLight)
        g.rect(x, y, 7, 1, lighten(p.woodLight, 0.15f))
        g.ellipse(x + 3.5f, y - 3f, 3.4f, 4f, p.leaf)
        g.ellipse(x + 0.5f, y - 5f, 2.6f, 3f, lighten(p.leaf, 0.12f))
        g.ellipse(x + 6.5f, y - 4.6f, 2.6f, 2.8f, darken(p.leaf, 0.12f))
        g.ellipse(x + 3f, y - 8f, 2f, 2.4f, p.leaf)
    }

    private fun drawBookStack(g: PixelGrid, x: Int, y: Int) {
        val colors = listOf(0xFFC08A62, 0xFF8FA983, 0xFF9CA0BB).map { it.toInt() }
        colors.forEachIndexed { index, color ->
            g.rect(x + index % 2, y + index * 3, 11, 3, color)
            g.rect(x + index % 2, y + index * 3, 11, 1, lighten(color, 0.18f))
        }
    }

    private fun drawWallClock(g: PixelGrid, p: Palette, cx: Float, cy: Float) {
        g.ellipse(cx, cy, 6f, 6f, p.woodDark)
        g.ellipse(cx, cy, 5f, 5f, p.skin.cream)
        g.rect((cx - 0.5f).toInt(), (cy - 3.5f).toInt(), 1, 4, p.skin.eye)
        g.rect(cx.toInt(), (cy - 0.5f).toInt(), 3, 1, p.skin.eye)
        g.rect((cx - 0.5f).toInt(), (cy - 0.5f).toInt(), 1, 1, p.accent)
    }

    // endregion

    // region Asher

    private enum class Eyes { OPEN, FOCUS, CLOSED, HAPPY }

    private enum class Hat { NONE, CHEF, HEADBAND, NIGHTCAP }

    private fun drawAsher(
        g: PixelGrid,
        p: Palette,
        activity: AsherActivity,
        tailFrame: Int,
        blink: Boolean,
        accessory: String?,
        mood: AsherMood,
        toy: String?,
    ) {
        val sleeping = activity == AsherActivity.REST || mood == AsherMood.SLEEPY
        val eyes = when {
            sleeping || blink -> Eyes.CLOSED
            mood == AsherMood.EXCITED -> Eyes.HAPPY
            activity == AsherActivity.STUDY || activity == AsherActivity.WORK -> Eyes.FOCUS
            activity == AsherActivity.EXERCISE -> Eyes.HAPPY
            else -> Eyes.OPEN
        }
        val hat = when (activity) {
            AsherActivity.COOKING -> Hat.CHEF
            AsherActivity.EXERCISE -> Hat.HEADBAND
            AsherActivity.REST -> Hat.NIGHTCAP
            else -> Hat.NONE
        }

        // Asher lives on his own transparent layer. That way the silhouette outline
        // hugs him (the room behind him is opaque, so drawing straight onto the scene
        // would never produce one) and his shading stays inside his fur.
        val layer = PixelGrid(WIDTH, HEIGHT)
        val lying = activity == AsherActivity.REST
        val hx = if (lying) 34f else 46f
        val hy = if (lying) 40f else 25f

        // His toy sits on the floor while he relaxes at home, rather than
        // being under his desk while he studies.
        val playing = toy != null && (
            activity == AsherActivity.REST ||
                activity == AsherActivity.PERSONAL ||
                activity == AsherActivity.CUSTOM
            )
        if (playing) drawToy(layer, p, toy!!, lying)

        if (lying) {
            drawLieBody(layer, p, tailFrame)
        } else {
            drawSitBody(layer, p, 46f, 57f, tailFrame, armUp = activity == AsherActivity.EXERCISE)
        }
        drawHead(layer, p, hx, hy, eyes, glasses = activity == AsherActivity.STUDY, hat = hat)
        drawAccessory(layer, p, accessory, hx, hy)

        // The crisp sticker outline of the app icons.
        layer.outline(p.skin.outline)

        // Whiskers and celebration sparkles sit on top so they stay hair-thin.
        drawWhiskers(layer, p, hx, hy)
        if (mood == AsherMood.EXCITED) {
            val glow = mix(p.skin.iris, p.accent, 0.3f)
            sparkle(layer, (hx - 17).toInt(), (hy - 8).toInt(), glow)
            sparkle(layer, (hx + 18).toInt(), (hy - 4).toInt(), glow)
            sparkle(layer, (hx + 15).toInt(), (hy + 13).toInt(), glow)
        }
        if (activity == AsherActivity.REST) {
            heart(layer, (hx + 14).toInt(), (hy - 6).toInt(), p.skin.pink)
        }

        g.stamp(layer)
    }

    /** The little toy Asher is playing with, laid on the floor beside him. */
    private fun drawToy(g: PixelGrid, p: Palette, toy: String, lying: Boolean) {
        val x = if (lying) 84f else 82f
        val y = if (lying) 51f else 53f
        when (toy) {
            "yarn" -> {
                val wool = 0xFFE3AEB4.toInt()
                g.ellipse(x, y, 4.6f, 4.2f, wool)
                g.ellipse(x + 1.2f, y - 1.2f, 2.4f, 1.8f, lighten(wool, 0.3f))
                g.line(x - 3.2f, y + 0.6f, x + 2.6f, y - 1.4f, darken(wool, 0.24f), 1)
                g.line(x - 1.6f, y - 2.6f, x + 2.2f, y + 1.8f, darken(wool, 0.2f), 1)
                g.line(x + 4.4f, y + 2.6f, x + 7.4f, y + 3.6f, darken(wool, 0.18f), 1)
                g.line(x + 7.4f, y + 3.6f, x + 9.4f, y + 1.6f, darken(wool, 0.18f), 1)
            }

            "mouse" -> {
                val felt = 0xFFB0A7B0.toInt()
                val ear = 0xFFE0A9B0.toInt()
                // Rounded body, head to the left, two clear ears and a long tail.
                g.ellipse(x + 2f, y + 1.8f, 4.6f, 2.8f, felt)
                g.ellipse(x - 2.6f, y + 0.6f, 3f, 2.6f, felt)
                g.ellipse(x - 4.4f, y - 1.8f, 1.8f, 1.6f, felt)
                g.ellipse(x - 3.2f, y - 2.2f, 1.8f, 1.6f, felt)
                g.rect((x - 4.6f).toInt(), (y - 2f).toInt(), 1, 1, ear)
                g.rect((x - 3.4f).toInt(), (y - 2.6f).toInt(), 1, 1, ear)
                g.rect((x - 5.4f).toInt(), (y + 0.6f).toInt(), 1, 1, p.skin.nose)
                g.rect((x - 3.4f).toInt(), (y + 0.2f).toInt(), 1, 1, p.skin.eye)
                g.line(x + 6.2f, y + 2.6f, x + 9f, y + 4.2f, darken(felt, 0.18f), 1)
                g.line(x + 9f, y + 4.2f, x + 10.6f, y + 2.4f, darken(felt, 0.18f), 1)
            }

            "feather" -> {
                val quill = 0xFFF0C4CF.toInt()
                g.line(x + 4.6f, y + 4.2f, x - 0.6f, y - 1.4f, p.wood, 1)
                g.ellipse(x - 2.2f, y - 3.6f, 2.6f, 4f, quill)
                g.ellipse(x - 1.4f, y - 4.8f, 1.6f, 2.4f, lighten(quill, 0.3f))
                g.line(x - 4.2f, y - 5.6f, x - 0.8f, y - 1.6f, darken(quill, 0.18f), 1)
                g.rect((x - 3.2f).toInt(), (y - 5.8f).toInt(), 1, 1, p.accent)
            }

            "fish" -> {
                val body = 0xFF9FC2CE.toInt()
                g.ellipse(x, y + 1.6f, 4.6f, 2.6f, body)
                g.triangle(x + 3.6f, y + 1.6f, x + 6.4f, y - 0.4f, x + 6.4f, y + 3.8f, body)
                g.ellipse(x - 1.4f, y + 0.8f, 1.4f, 1f, lighten(body, 0.4f))
                g.rect((x - 2.6f).toInt(), (y + 1.6f).toInt(), 1, 1, p.skin.eye)
                g.line(x - 4.2f, y + 2.4f, x - 6.2f, y + 1.2f, darken(body, 0.18f), 1)
                g.rect((x - 0.4f).toInt(), (y + 2.2f).toInt(), 2, 1, lighten(body, 0.2f))
            }

            "box" -> {
                val card = 0xFFD8B78C.toInt()
                g.rect((x - 5f).toInt(), (y - 2f).toInt(), 11, 7, card)
                g.rect((x - 5f).toInt(), (y - 2f).toInt(), 11, 1, lighten(card, 0.22f))
                g.rect((x - 5f).toInt(), (y + 4f).toInt(), 11, 1, darken(card, 0.18f))
                g.triangle(x - 5f, y - 2f, x - 2.4f, y - 2f, x - 4.4f, y - 5f, card)
                g.triangle(x + 5f, y - 2f, x + 2.4f, y - 2f, x + 4.4f, y - 5f, card)
                g.rect((x - 0.5f).toInt(), (y - 2f).toInt(), 2, 2, darken(card, 0.12f))
            }

            else -> Unit
        }
    }

    private fun drawSitBody(
        g: PixelGrid,
        p: Palette,
        cx: Float,
        base: Float,
        tailFrame: Int,
        armUp: Boolean,
    ) {
        val s = p.skin
        val sway = when (tailFrame % 3) {
            0 -> 0f
            1 -> 1.8f
            else -> -1.2f
        }

        // Fluffy tail curling up behind his haunch.
        g.line(cx + 5.4f, base - 8.6f, cx + 12.6f, base - 7.6f, s.fur, 5)
        g.line(cx + 12.6f, base - 7.6f, cx + 15.4f + sway, base - 14.4f, s.fur, 5)
        g.line(cx + 15.4f + sway, base - 14.4f, cx + 12.4f + sway, base - 20.6f, s.fur, 4)
        g.ellipse(cx + 11.6f + sway, base - 21.6f, 2.9f, 2.5f, s.furLight)

        // Compact body: round chest, small haunch, short front legs.
        g.ellipse(cx + 5.6f, base - 7.6f, 8.6f, 8.2f, s.fur)
        g.ellipse(cx, base - 11.4f, 9.6f, 10.2f, s.fur)
        g.ellipse(cx, base - 16.4f, 7.2f, 5.6f, s.fur)
        g.ellipse(cx - 4.6f, base - 5.4f, 3.4f, 6.2f, s.fur)
        g.ellipse(cx + 4.6f, base - 5.4f, 3.4f, 6.2f, s.fur)

        // Neck, so the head and body always overlap without an outlined seam.
        g.ellipse(cx, base - 17.6f, 6.8f, 5.4f, s.fur)

        if (armUp) {
            g.line(cx + 6.4f, base - 18.4f, cx + 13.8f, base - 28.2f, s.fur, 4)
            g.ellipse(cx + 14.6f, base - 29.2f, 3.2f, 2.8f, s.cream)
        }

        // Fur shading, clipped to his own silhouette.
        val body = g.maskOfOpaque()
        g.ellipse(cx + 5.4f, base - 5.6f, 8.4f, 7f, s.furShade, body)
        g.ellipse(cx - 4.8f, base - 15f, 6.6f, 5f, s.furLight, body)
        g.ellipse(cx, base - 1.8f, 8.6f, 2.2f, s.furShade, body)

        // Cream bib with soft chest tufts, sitting below the chin.
        g.ellipse(cx, base - 11.6f, 5.4f, 6.6f, s.cream)
        g.triangle(cx - 6f, base - 12f, cx - 8.4f, base - 8f, cx - 3.8f, base - 8.2f, s.cream)
        g.triangle(cx + 6f, base - 12f, cx + 8.4f, base - 8f, cx + 3.8f, base - 8.2f, s.cream)
        g.ellipse(cx, base - 7f, 4f, 2f, s.creamShade)

        // Front paws, with a clear split between them.
        g.ellipse(cx - 5.2f, base - 1.8f, 3.4f, 2.5f, s.cream)
        g.ellipse(cx + 5.2f, base - 1.8f, 3.4f, 2.5f, s.cream)
        g.ellipse(cx - 5.2f, base - 0.7f, 2.2f, 1.1f, s.creamShade)
        g.ellipse(cx + 5.2f, base - 0.7f, 2.2f, 1.1f, s.creamShade)
        g.rect((cx - 1).toInt(), (base - 3.4f).toInt(), 2, 3, s.creamShade)
        g.rect((cx - 6).toInt(), (base - 2.2f).toInt(), 1, 1, s.blush)
        g.rect((cx + 5).toInt(), (base - 2.2f).toInt(), 1, 1, s.blush)
    }

    private fun drawLieBody(g: PixelGrid, p: Palette, tailFrame: Int) {
        val s = p.skin
        val sway = when (tailFrame % 3) {
            0 -> 0f
            1 -> 1.4f
            else -> -1f
        }

        // Fluffy tail curling out to the right along the floor.
        g.line(52f, 51f, 62f, 52.4f + sway, s.fur, 5)
        g.line(62f, 52.4f + sway, 70f, 48.4f - sway, s.fur, 4)
        g.ellipse(71f, 47.4f - sway, 2.6f, 2.4f, s.furLight)

        // Curled body, most of it tucked under the blanket.
        g.ellipse(48f, 48f, 12f, 8f, s.fur)
        g.ellipse(56f, 47.5f, 8f, 7f, s.fur)

        val body = g.maskOfOpaque()
        g.ellipse(50f, 53f, 11f, 3.2f, s.furShade, body)
        g.ellipse(48f, 43f, 10f, 3f, s.furLight, body)

        // One front paw peeking out under his chin.
        g.ellipse(38f, 51.4f, 4f, 2.4f, s.cream)
        g.ellipse(38f, 52.4f, 2.4f, 1f, s.creamShade)
    }

    private fun drawHead(
        g: PixelGrid,
        p: Palette,
        hx: Float,
        hy: Float,
        eyes: Eyes,
        glasses: Boolean,
        hat: Hat,
    ) {
        val s = p.skin

        // Chunky ears on the top corners, blunt tips, tips slightly outward.
        g.triangle(hx - 12.2f, hy - 3.2f, hx - 11.4f, hy - 15.2f, hx - 3.6f, hy - 8.4f, s.fur)
        g.triangle(hx + 12.2f, hy - 3.2f, hx + 11.4f, hy - 15.2f, hx + 3.6f, hy - 8.4f, s.fur)
        g.rect((hx - 12.2f).toInt(), (hy - 15.4f).toInt(), 2, 2, s.fur)
        g.rect((hx + 10.4f).toInt(), (hy - 15.4f).toInt(), 2, 2, s.fur)

        // Rounded skull, wider than tall.
        g.ellipse(hx, hy, 12.6f, 10.4f, s.fur)
        g.ellipse(hx, hy - 4.6f, 10.2f, 5.6f, s.fur)

        // Soft cheek fluff, only a couple of pixels proud of the face.
        g.triangle(hx - 11.4f, hy + 1.2f, hx - 14.2f, hy + 2.6f, hx - 11f, hy + 4.6f, s.fur)
        g.triangle(hx - 11.2f, hy + 4.6f, hx - 13.8f, hy + 6.6f, hx - 10.4f, hy + 7.4f, s.fur)
        g.triangle(hx + 11.4f, hy + 1.2f, hx + 14.2f, hy + 2.6f, hx + 11f, hy + 4.6f, s.fur)
        g.triangle(hx + 11.2f, hy + 4.6f, hx + 13.8f, hy + 6.6f, hx + 10.4f, hy + 7.4f, s.fur)

        val head = g.maskOfOpaque()
        g.ellipse(hx - 7.4f, hy - 5.4f, 3.6f, 3.4f, s.furLight, head)
        g.ellipse(hx + 10.4f, hy + 5f, 2.8f, 5f, mix(s.fur, s.furShade, 0.55f), head)
        g.ellipse(hx, hy + 9.2f, 8.2f, 1.8f, s.furShade, head)

        // Inner ears.
        g.triangle(hx - 11.2f, hy - 5.6f, hx - 10.8f, hy - 13.2f, hx - 5.4f, hy - 8.8f, s.pink)
        g.triangle(hx + 11.2f, hy - 5.6f, hx + 10.8f, hy - 13.2f, hx + 5.4f, hy - 8.8f, s.pink)
        g.triangle(hx - 10.6f, hy - 7.4f, hx - 10.4f, hy - 11.6f, hx - 7.2f, hy - 8.8f, s.pinkDeep)
        g.triangle(hx + 10.6f, hy - 7.4f, hx + 10.4f, hy - 11.6f, hx + 7.2f, hy - 8.8f, s.pinkDeep)

        // Small cream muzzle and chin, kept clear of the jaw so it does not merge
        // with the chest bib.
        g.ellipse(hx, hy + 4.6f, 6.2f, 3.4f, s.cream)
        g.ellipse(hx - 3.4f, hy + 5.8f, 1.3f, 0.9f, s.creamShade)
        g.ellipse(hx + 3.4f, hy + 5.8f, 1.3f, 0.9f, s.creamShade)

        // Blush, tucked inside the cheeks.
        g.ellipse(hx - 7.6f, hy + 3.6f, 1.8f, 1f, s.blush)
        g.ellipse(hx + 7.6f, hy + 3.6f, 1.8f, 1f, s.blush)

        // Tiny pink nose and a small "w" smile.
        g.triangle(hx - 1.6f, hy + 2.2f, hx + 1.6f, hy + 2.2f, hx, hy + 3.4f, s.nose)
        g.rect((hx - 0.6f).toInt(), (hy + 2.2f).toInt(), 1, 1, lighten(s.nose, 0.4f))
        val mouth = darken(s.nose, 0.45f)
        g.rect((hx - 2f).toInt(), (hy + 3.3f).toInt(), 1, 1, mouth)
        g.rect((hx - 1f).toInt(), (hy + 3.8f).toInt(), 1, 1, mouth)
        g.rect(hx.toInt(), (hy + 4f).toInt(), 1, 1, mouth)
        g.rect((hx + 1f).toInt(), (hy + 3.8f).toInt(), 1, 1, mouth)
        g.rect((hx + 2f).toInt(), (hy + 3.3f).toInt(), 1, 1, mouth)

        drawEyes(g, p, hx, hy, eyes)
        if (glasses) drawGlasses(g, hx, hy)
        drawHat(g, p, hx, hy, hat)
    }

    private fun drawEyes(g: PixelGrid, p: Palette, hx: Float, hy: Float, eyes: Eyes) {
        val s = p.skin
        val y = hy - 2.2f
        val dx = 5.4f

        for (side in intArrayOf(-1, 1)) {
            val ex = hx + side * dx
            when (eyes) {
                // Joyful "^^" eyes: a wide arch lifted in the middle, laid out
                // in whole pixels so it reads at a glance and never as the
                // sleepy downward curve.
                Eyes.HAPPY -> {
                    g.rect((ex - 3f).toInt(), (y + 1f).toInt(), 1, 1, s.eye)
                    g.rect((ex - 2f).toInt(), y.toInt(), 1, 1, s.eye)
                    g.rect((ex - 1f).toInt(), (y - 1f).toInt(), 1, 1, s.eye)
                    g.rect(ex.toInt(), (y - 1f).toInt(), 1, 1, s.eye)
                    g.rect((ex + 1f).toInt(), (y - 1f).toInt(), 1, 1, s.eye)
                    g.rect((ex + 2f).toInt(), y.toInt(), 1, 1, s.eye)
                    g.rect((ex + 3f).toInt(), (y + 1f).toInt(), 1, 1, s.eye)
                }

                // Sleeping: a gentle curve, thin enough not to read as a brow.
                Eyes.CLOSED -> {
                    g.rect((ex - 2f).toInt(), (y - 0.4f).toInt(), 1, 1, s.eye)
                    g.rect((ex - 1f).toInt(), (y + 0.2f).toInt(), 1, 1, s.eye)
                    g.rect(ex.toInt(), (y + 0.4f).toInt(), 1, 1, s.eye)
                    g.rect((ex + 1f).toInt(), (y + 0.2f).toInt(), 1, 1, s.eye)
                    g.rect((ex + 2f).toInt(), (y - 0.2f).toInt(), 1, 1, s.eye)
                }

                else -> {
                    // Dark round eye with one big highlight: warm, not squinty.
                    g.ellipse(ex, y, 2.7f, 2.9f, s.eye)
                    g.ellipse(ex, y + 0.7f, 1.8f, 1.5f, mix(s.eye, s.iris, 0.45f))
                    g.rect((ex - 1.8f).toInt(), (y - 2f).toInt(), 2, 2, s.shine)
                    g.rect((ex + 1f).toInt(), (y + 0.8f).toInt(), 1, 1, s.shine)
                    if (eyes == Eyes.FOCUS) {
                        g.rect((ex - 3f).toInt(), (y - 3.4f).toInt(), 7, 1, s.eye)
                    }
                }
            }
        }
    }

    private fun drawWhiskers(g: PixelGrid, p: Palette, hx: Float, hy: Float) {
        val c = p.skin.whisker
        // Whiskers live outside the face, like the app icon's.
        for (side in intArrayOf(-1, 1)) {
            val x0 = hx + side * 10.6f
            g.line(x0, hy + 4.6f, x0 + side * 5.4f, hy + 3.4f, c, 1)
            g.line(x0, hy + 6.4f, x0 + side * 5.8f, hy + 7f, c, 1)
        }
    }

    private fun drawGlasses(g: PixelGrid, hx: Float, hy: Float) {
        val y = hy - 2.2f
        val dx = 5.4f
        for (side in intArrayOf(-1, 1)) {
            val ex = hx + side * dx
            g.rect((ex - 3.6f).toInt(), (y - 3.8f).toInt(), 8, 1, GOLD)
            g.rect((ex - 3.6f).toInt(), (y + 3.2f).toInt(), 8, 1, GOLD)
            g.rect((ex - 3.6f).toInt(), (y - 3.8f).toInt(), 1, 8, GOLD)
            g.rect((ex + 3.4f).toInt(), (y - 3.8f).toInt(), 1, 8, GOLD)
            g.rect((ex + side * 4.2f).toInt(), (y - 2f).toInt(), 2, 1, GOLD)
        }
        g.rect((hx - 1.6f).toInt(), (y - 0.4f).toInt(), 4, 1, GOLD)
    }

    private fun drawHat(g: PixelGrid, p: Palette, hx: Float, hy: Float, hat: Hat) {
        val s = p.skin
        when (hat) {
            Hat.CHEF -> {
                // Sits on the crown, between the ears, instead of covering them.
                outlinedEllipse(g, hx - 3.6f, hy - 17.6f, 3.4f, 3.2f, s.cream, s.outline)
                outlinedEllipse(g, hx + 3.6f, hy - 17.6f, 3.4f, 3.2f, s.cream, s.outline)
                outlinedEllipse(g, hx, hy - 20.4f, 4.8f, 3.8f, s.cream, s.outline)
                g.rect((hx - 6).toInt(), (hy - 15.4f).toInt(), 13, 3, s.cream)
                g.rect((hx - 6).toInt(), (hy - 13.4f).toInt(), 13, 1, s.creamShade)
            }

            Hat.HEADBAND -> {
                val coral = 0xFFCB7F63.toInt()
                g.rect((hx - 11).toInt(), (hy - 9.4f).toInt(), 22, 3, coral)
                g.rect((hx - 11).toInt(), (hy - 9.4f).toInt(), 22, 1, lighten(coral, 0.2f))
                g.rect((hx + 8).toInt(), (hy - 8.4f).toInt(), 3, 5, darken(coral, 0.1f))
            }

            Hat.NIGHTCAP -> {
                val cap = if (p.dark) lighten(RUST_FABRIC, 0.08f) else RUST_FABRIC
                g.triangle(hx - 10.4f, hy - 8.4f, hx + 9.4f, hy - 8.4f, hx + 7.4f, hy - 20.4f, cap)
                g.rect((hx - 10).toInt(), (hy - 9.6f).toInt(), 20, 2, darken(cap, 0.16f))
                outlinedEllipse(g, hx + 8.2f, hy - 21.2f, 2.2f, 2.2f, s.cream, s.outline)
            }

            Hat.NONE -> Unit
        }
    }

    private fun drawAccessory(g: PixelGrid, p: Palette, accessory: String?, hx: Float, hy: Float) {
        val s = p.skin
        when (accessory) {
            "bowtie" -> {
                val color = 0xFFC0704F.toInt()
                g.triangle(hx - 6.4f, hy + 12.4f, hx - 1.4f, hy + 10.2f, hx - 1.4f, hy + 14.6f, color)
                g.triangle(hx + 6.4f, hy + 12.4f, hx + 1.4f, hy + 10.2f, hx + 1.4f, hy + 14.6f, color)
                g.ellipse(hx, hy + 12.4f, 1.8f, 1.8f, darken(color, 0.25f))
            }

            "scarf" -> {
                val color = 0xFF7C9177.toInt()
                g.rect((hx - 8.4f).toInt(), (hy + 10.4f).toInt(), 17, 4, color)
                g.rect((hx - 8.4f).toInt(), (hy + 10.4f).toInt(), 17, 1, lighten(color, 0.2f))
                g.rect((hx + 3.4f).toInt(), (hy + 13.4f).toInt(), 5, 7, color)
                g.rect((hx + 3.4f).toInt(), (hy + 19.4f).toInt(), 5, 1, lighten(color, 0.22f))
            }

            "flower" -> {
                listOf(hx - 8f to hy - 9.6f, hx - 2f to hy - 12f, hx + 5f to hy - 10.6f).forEach { (fx, fy) ->
                    g.ellipse(fx, fy, 1.9f, 1.9f, 0xFFFCF1DE.toInt())
                    g.rect(fx.toInt(), fy.toInt(), 1, 1, 0xFFE6C05C.toInt())
                }
            }

            "beanie" -> {
                val color = 0xFF9C7458.toInt()
                outlinedEllipse(g, hx, hy - 8.6f, 12f, 7f, color, s.outline)
                g.rect((hx - 11).toInt(), (hy - 7).toInt(), 22, 3, darken(color, 0.12f))
                g.rect((hx - 11).toInt(), (hy - 5).toInt(), 22, 1, darken(color, 0.26f))
                outlinedEllipse(g, hx, hy - 16.4f, 2.4f, 2.2f, s.cream, s.outline)
            }
        }
    }

    // endregion

    // region props

    private fun drawForeground(g: PixelGrid, p: Palette, activity: AsherActivity) {
        when (activity) {
            AsherActivity.STUDY -> drawStudyDesk(g, p)
            AsherActivity.WORK -> drawWorkDesk(g, p)
            AsherActivity.READING -> drawReadingProps(g, p)
            AsherActivity.COOKING -> drawKitchen(g, p)
            AsherActivity.CLEANING -> drawCleaningProps(g, p)
            AsherActivity.EXERCISE -> drawExerciseProps(g, p)
            AsherActivity.REST -> drawBlanket(g, p)
            AsherActivity.PERSONAL, AsherActivity.CUSTOM -> drawTea(g, p)
        }
    }

    private fun drawStudyDesk(g: PixelGrid, p: Palette) {
        val s = p.skin

        // Desk lamp on the free corner of the desk.
        g.rect(24, 40, 2, 7, p.metal)
        g.rect(20, 46, 10, 2, p.metal)
        g.triangle(20f, 40f, 30f, 40f, 25f, 32f, WARM_LAMP)
        g.rect(20, 40, 10, 1, darken(WARM_LAMP, 0.2f))
        g.rect(23, 41, 4, 1, mix(WARM_LAMP, 0xFFFFFFFF.toInt(), 0.5f))

        // Desk.
        g.rect(18, 46, 62, 4, p.wood)
        g.rect(18, 46, 62, 1, p.woodLight)
        g.rect(18, 49, 62, 1, p.woodDark)
        g.rect(24, 50, 50, 9, p.woodDark)
        g.rect(28, 53, 42, 1, p.woodLight)
        g.ellipse(49f, 55.6f, 2.2f, 1.4f, GOLD)
        g.rect(20, 50, 3, 13, p.wood)
        g.rect(75, 50, 3, 13, p.wood)

        // Open notebook and a pencil.
        g.rect(33, 40, 13, 7, s.cream)
        g.rect(46, 40, 13, 7, s.cream)
        g.rect(45, 39, 2, 9, s.creamShade)
        g.rect(33, 40, 26, 1, darken(s.cream, 0.12f))
        for (i in 0..2) {
            g.rect(35, 42 + i * 2, 8, 1, s.creamShade)
            g.rect(48, 42 + i * 2, 8, 1, s.creamShade)
        }
        g.rect(32, 46, 15, 1, p.woodDark)
        g.rect(45, 46, 15, 1, p.woodDark)
        g.line(63f, 42f, 71f, 45f, 0xFFE8B45C.toInt(), 1)

        // Mug of something warm.
        g.rect(59, 40, 7, 6, 0xFFD9A87E.toInt())
        g.rect(59, 40, 7, 1, 0xFFEDC8A3.toInt())
        g.ellipse(66.4f, 42.6f, 1.6f, 1.8f, 0xFFD9A87E.toInt())
        g.rect(60, 41, 5, 1, 0xFF7A4E31.toInt())
        steam(g, 62.4f, 37f)
    }

    private fun drawWorkDesk(g: PixelGrid, p: Palette) {
        val s = p.skin

        g.rect(16, 46, 64, 4, p.wood)
        g.rect(16, 46, 64, 1, p.woodLight)
        g.rect(16, 49, 64, 1, p.woodDark)
        g.rect(22, 50, 52, 9, p.woodDark)
        g.rect(26, 53, 44, 1, p.woodLight)
        g.rect(18, 50, 3, 13, p.wood)
        g.rect(75, 50, 3, 13, p.wood)

        // Laptop: we see the back of the lid, paws on the keys.
        g.rect(32, 47, 30, 4, p.metal)
        g.rect(32, 47, 30, 1, lighten(p.metal, 0.22f))
        g.rect(34, 38, 26, 10, darken(p.metal, 0.58f))
        g.rect(34, 38, 26, 1, lighten(p.metal, 0.1f))
        g.rect(34, 47, 26, 1, darken(p.metal, 0.7f))
        g.ellipse(47f, 42.6f, 2.6f, 2.4f, p.accent)
        g.ellipse(43.6f, 39.8f, 1.3f, 1.3f, p.accent)
        g.ellipse(47f, 38.8f, 1.3f, 1.3f, p.accent)
        g.ellipse(50.4f, 39.8f, 1.3f, 1.3f, p.accent)

        // Coffee + a sticky note.
        g.rect(62, 40, 7, 6, s.cream)
        g.rect(62, 40, 7, 1, darken(s.cream, 0.1f))
        g.rect(63, 42, 5, 1, 0xFFC9A15A.toInt())
        g.rect(63, 44, 3, 1, 0xFFC9A15A.toInt())
        g.rect(69, 41, 6, 5, 0xFFF1E2A8.toInt())
        g.rect(70, 42, 4, 1, 0xFFC9B778.toInt())
    }

    private fun drawReadingProps(g: PixelGrid, p: Palette) {
        val s = p.skin

        // Open book held up in his paws.
        g.rect(30, 36, 2, 11, p.accent)
        g.rect(54, 36, 2, 11, p.accent)
        g.rect(31, 37, 12, 9, s.cream)
        g.rect(43, 37, 12, 9, s.cream)
        g.rect(42, 36, 2, 11, s.creamShade)
        g.rect(31, 37, 25, 1, darken(s.cream, 0.1f))
        for (i in 0..3) {
            g.rect(33, 39 + i * 2, 8, 1, s.creamShade)
            g.rect(45, 39 + i * 2, 8, 1, s.creamShade)
        }

        // Paws on the cover.
        g.ellipse(35f, 45.6f, 3.2f, 2f, s.cream)
        g.ellipse(51f, 45.6f, 3.2f, 2f, s.cream)

        // Blanket over his lap.
        g.rect(32, 46, 30, 9, SAGE_FABRIC)
        g.rect(32, 46, 30, 1, lighten(SAGE_FABRIC, 0.2f))
        for (x in 35 until 62 step 6) {
            g.rect(x, 48, 1, 7, darken(SAGE_FABRIC, 0.14f))
        }
        g.rect(30, 54, 34, 1, darken(SAGE_FABRIC, 0.24f))
        g.ellipse(30f, 50f, 2.4f, 4f, SAGE_FABRIC)
        g.ellipse(64f, 50f, 2.4f, 4f, SAGE_FABRIC)
    }

    private fun drawKitchen(g: PixelGrid, p: Palette) {
        val s = p.skin

        // Counter.
        g.rect(4, 46, 64, 4, p.woodLight)
        g.rect(4, 46, 64, 1, lighten(p.woodLight, 0.18f))
        g.rect(4, 50, 64, 13, darken(RUST_FABRIC, 0.08f))
        g.rect(4, 50, 64, 1, lighten(RUST_FABRIC, 0.12f))
        g.rect(25, 51, 1, 12, darken(RUST_FABRIC, 0.28f))
        g.rect(47, 51, 1, 12, darken(RUST_FABRIC, 0.28f))
        g.rect(13, 54, 6, 1, GOLD)
        g.rect(56, 54, 6, 1, GOLD)

        // Pot on the hob.
        g.rect(58, 40, 12, 6, p.metal)
        g.rect(58, 40, 12, 1, lighten(p.metal, 0.22f))
        g.rect(56, 41, 2, 2, p.metal)
        g.rect(70, 41, 2, 2, p.metal)
        g.ellipse(64f, 39.6f, 6f, 1.4f, lighten(p.metal, 0.3f))
        steam(g, 61f, 35f)
        steam(g, 66f, 33f)

        // Wooden spoon in his paw.
        g.line(57f, 33f, 52f, 42f, p.wood, 2)
        g.ellipse(51f, 44.4f, 2.4f, 2.6f, p.woodLight)

        // Paws resting on the counter.
        g.ellipse(38f, 45f, 3.4f, 2f, s.cream)
        g.ellipse(48f, 45f, 3.4f, 2f, s.cream)
    }

    private fun drawCleaningProps(g: PixelGrid, p: Palette) {
        val s = p.skin

        // Broom.
        g.line(62f, 24f, 41f, 47f, p.wood, 2)
        g.rect(35, 48, 13, 3, 0xFFD8B678.toInt())
        g.rect(37, 51, 10, 2, 0xFFC6A265.toInt())
        g.rect(36, 50, 11, 1, 0xFFE4C68C.toInt())
        for (x in 36 until 47 step 2) {
            g.rect(x, 50, 1, 3, 0xFFC6A265.toInt())
        }
        // Paws holding the handle.
        g.ellipse(54f, 35.6f, 3f, 2.2f, s.cream)
        g.ellipse(48.6f, 41f, 3f, 2.2f, s.cream)

        // Bucket of soapy water.
        g.rect(74, 44, 12, 9, p.metal)
        g.rect(74, 44, 12, 2, lighten(p.metal, 0.2f))
        g.rect(74, 52, 12, 1, darken(p.metal, 0.2f))
        g.ellipse(80f, 44f, 5f, 1.4f, 0xFFD9EFF2.toInt())
        g.ellipse(77f, 42.4f, 1.4f, 1.4f, 0xFFEAF8F9.toInt())
        g.ellipse(82f, 41.8f, 1.8f, 1.6f, 0xFFEAF8F9.toInt())

        sparkle(g, 28, 32, p.accent)
        sparkle(g, 70, 30, p.accent)
        g.rect(24, 43, 1, 1, lighten(p.floor, 0.3f))
        g.rect(66, 46, 1, 1, lighten(p.floor, 0.3f))
    }

    private fun drawExerciseProps(g: PixelGrid, p: Palette) {
        val s = p.skin

        // Mat.
        g.rect(20, 51, 54, 6, SAGE_FABRIC)
        g.ellipse(20f, 54f, 4f, 3f, SAGE_FABRIC)
        g.ellipse(74f, 54f, 4f, 3f, SAGE_FABRIC)
        g.rect(20, 51, 54, 1, lighten(SAGE_FABRIC, 0.2f))
        g.rect(20, 56, 54, 1, darken(SAGE_FABRIC, 0.18f))

        // Dumbbell in his raised paw.
        g.rect(62, 26, 12, 2, p.metal)
        g.rect(60, 22, 4, 10, darken(p.metal, 0.32f))
        g.rect(73, 22, 4, 10, darken(p.metal, 0.32f))
        g.rect(61, 23, 2, 8, lighten(p.metal, 0.15f))
        g.rect(74, 23, 2, 8, lighten(p.metal, 0.15f))
        g.ellipse(66f, 26f, 3.2f, 2.6f, s.cream)

        // Water bottle and towel.
        g.rect(80, 46, 5, 10, 0xFF9FC2CE.toInt())
        g.rect(80, 44, 5, 2, p.metal)
        g.rect(81, 48, 3, 5, lighten(0xFF9FC2CE.toInt(), 0.28f))
        g.rect(12, 48, 9, 4, 0xFFE7B7A4.toInt())
        g.rect(12, 51, 9, 1, darken(0xFFE7B7A4.toInt(), 0.15f))

        // A little sweat drop.
        g.ellipse(61f, 20f, 1.4f, 1.8f, 0xFFB9DCE8.toInt())
    }

    private fun drawBlanket(g: PixelGrid, p: Palette) {
        g.rect(41, 46, 33, 8, SAGE_FABRIC)
        g.rect(41, 46, 33, 1, lighten(SAGE_FABRIC, 0.2f))
        g.rect(41, 53, 33, 1, darken(SAGE_FABRIC, 0.22f))
        for (x in 44 until 74 step 6) {
            g.rect(x, 47, 1, 7, darken(SAGE_FABRIC, 0.14f))
        }
        g.ellipse(41f, 49f, 2f, 4f, SAGE_FABRIC)
        g.ellipse(74f, 49f, 2f, 4f, SAGE_FABRIC)
        g.rect(44, 49, 26, 1, lighten(SAGE_FABRIC, 0.3f))
    }

    private fun drawTea(g: PixelGrid, p: Palette) {
        val s = p.skin

        // Mug of tea held in his paws.
        g.rect(50, 41, 9, 7, 0xFFD9A87E.toInt())
        g.rect(50, 41, 9, 1, 0xFFEDC8A3.toInt())
        g.ellipse(59.6f, 44f, 2f, 2.4f, 0xFFD9A87E.toInt())
        g.rect(51, 42, 7, 1, 0xFF7A4E31.toInt())
        g.ellipse(49f, 47f, 3.2f, 2f, s.cream)
        g.ellipse(58f, 47f, 3.2f, 2f, s.cream)
        steam(g, 53f, 38f)
        steam(g, 56.6f, 36.6f)

        heart(g, 66, 22, s.pink)
        sparkle(g, 24, 28, p.accent)
    }

    private fun drawForegroundGlow() = Unit

    private fun sparkle(g: PixelGrid, x: Int, y: Int, color: Int) {
        g.rect(x, y - 1, 1, 3, color)
        g.rect(x - 1, y, 3, 1, color)
        g.rect(x, y, 1, 1, 0xFFFFF6DF.toInt())
    }

    private fun heart(g: PixelGrid, x: Int, y: Int, color: Int) {
        g.rect(x - 2, y - 1, 2, 2, color)
        g.rect(x + 1, y - 1, 2, 2, color)
        g.rect(x - 2, y + 1, 5, 1, color)
        g.rect(x - 1, y + 2, 3, 1, color)
        g.rect(x, y + 3, 1, 1, color)
    }

    private fun steam(g: PixelGrid, x: Float, y: Float) {
        val wisp = 0x88FFFFFF.toInt()
        g.rect(x.toInt(), y.toInt(), 1, 1, wisp)
        g.rect((x + 1).toInt(), (y - 2).toInt(), 1, 1, wisp)
        g.rect(x.toInt(), (y - 4).toInt(), 1, 1, wisp)
        g.rect((x - 1).toInt(), (y - 5).toInt(), 1, 1, wisp)
    }

    private fun outlinedEllipse(
        g: PixelGrid,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        fillColor: Int,
        outlineColor: Int,
    ) {
        g.ellipse(cx, cy, rx + 0.9f, ry + 0.9f, outlineColor)
        g.ellipse(cx, cy, rx, ry, fillColor)
    }

    // endregion
}
