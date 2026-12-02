package com.timer.ashora.ui.asher

import androidx.compose.ui.graphics.ImageBitmap
import com.timer.ashora.data.model.AsherActivity
import com.timer.ashora.data.model.AsherMood
import com.timer.ashora.data.model.RoomTheme

/**
 * Asher's pixel-art atelier. One consistent grey cat, drawn procedurally so his
 * proportions, palette and face stay identical in every activity - only his pose,
 * accessories, props and room change.
 */
object AsherArt {

    const val WIDTH = 72
    const val HEIGHT = 52

    private val cache = object : LinkedHashMap<String, ImageBitmap>(12, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>): Boolean =
            size > 48
    }

    fun scene(
        activity: AsherActivity,
        dark: Boolean,
        theme: RoomTheme,
        tailFrame: Int,
        blink: Boolean,
        accessory: String?,
        mood: AsherMood = AsherMood.HAPPY,
    ): ImageBitmap {
        val key = "$activity-${theme.id}-$dark-$tailFrame-$blink-$accessory-${mood.name}"
        cache[key]?.let { return it }
        val grid = PixelGrid(WIDTH, HEIGHT)
        val palette = paletteFor(dark, theme)
        drawRoom(grid, palette, activity, theme)
        drawAsher(grid, palette, activity, tailFrame, blink, accessory, mood)
        val bitmap = grid.toImageBitmap()
        cache[key] = bitmap
        return bitmap
    }

    /** A small square portrait of Asher used for chips and list rows. */
    fun portrait(dark: Boolean, blink: Boolean = false): ImageBitmap {
        val key = "portrait-$dark-$blink"
        cache[key]?.let { return it }
        val grid = PixelGrid(28, 26)
        val palette = paletteFor(dark, RoomTheme.CREAM)
        drawAsherHead(grid, palette, 14f, 14f, 1f, blink, glasses = false)
        val bitmap = grid.toImageBitmap()
        cache[key] = bitmap
        return bitmap
    }

    // region palette

    private class Palette(
        val dark: Boolean,
        val wall: Int,
        val wallShade: Int,
        val wallLight: Int,
        val trim: Int,
        val floor: Int,
        val floorLine: Int,
        val rug: Int,
        val rugEdge: Int,
        val accent: Int,
        val accentSoft: Int,
        val wood: Int,
        val woodLight: Int,
        val metal: Int,
        val outline: Int,
        val fur: Int,
        val furShade: Int,
        val furLight: Int,
        val cream: Int,
        val creamShade: Int,
        val pink: Int,
        val blush: Int,
        val eye: Int,
        val leaf: Int,
        val night: Boolean,
    )

    private fun paletteFor(dark: Boolean, theme: RoomTheme): Palette {
        val wall = if (dark) theme.wallDark.toInt() else theme.wallLight.toInt()
        val accent = if (dark) theme.accentDark.toInt() else theme.accentLight.toInt()
        return Palette(
            dark = dark,
            wall = wall,
            wallShade = darken(wall, 0.06f),
            wallLight = lighten(wall, 0.10f),
            trim = if (dark) 0xFF4B3F35.toInt() else 0xFFCFB694.toInt(),
            floor = if (dark) 0xFF342B24.toInt() else 0xFFE3CDAC.toInt(),
            floorLine = if (dark) 0xFF2A231E.toInt() else 0xFFD4BB98.toInt(),
            rug = if (dark) 0xFF4C3D33.toInt() else 0xFFF0D8BE.toInt(),
            rugEdge = if (dark) 0xFF5C4A3E.toInt() else 0xFFE0C2A1.toInt(),
            accent = accent,
            accentSoft = darken(accent, 0.12f),
            wood = if (dark) 0xFF6A4E3A.toInt() else 0xFFB98A63.toInt(),
            woodLight = if (dark) 0xFF8A6A51.toInt() else 0xFFD0A67D.toInt(),
            metal = if (dark) 0xFF8E8A93.toInt() else 0xFFB4B1BA.toInt(),
            outline = if (dark) 0xFF15110F.toInt() else 0xFF3B3128.toInt(),
            fur = if (dark) 0xFFB8B5BE.toInt() else 0xFFC9C6CE.toInt(),
            furShade = if (dark) 0xFF8F8C97.toInt() else 0xFFA8A5AF.toInt(),
            furLight = if (dark) 0xFFD6D3DA.toInt() else 0xFFE3E0E6.toInt(),
            cream = if (dark) 0xFFE9E1D6.toInt() else 0xFFF6EFE5.toInt(),
            creamShade = if (dark) 0xFFC9C0B4.toInt() else 0xFFDFD5C7.toInt(),
            pink = 0xFFE7A7A5.toInt(),
            blush = if (dark) 0xFFD4938F.toInt() else 0xFFF0BAB2.toInt(),
            eye = if (dark) 0xFF141118.toInt() else 0xFF2E2732.toInt(),
            leaf = if (dark) 0xFF6E8A65.toInt() else 0xFF8CA57F.toInt(),
            night = dark || theme == RoomTheme.NIGHT,
        )
    }

    // endregion

    // region room

    private fun drawRoom(
        g: PixelGrid,
        p: Palette,
        activity: AsherActivity,
        theme: RoomTheme,
    ) {
        // Wall + wallpaper texture.
        g.rect(0, 0, WIDTH, 36, p.wall)
        for (x in 3 until WIDTH step 9) {
            g.rect(x, 2, 1, 32, p.wallShade)
        }
        g.rect(0, 0, WIDTH, 1, p.wallLight)

        // Window.
        g.rect(49, 6, 20, 19, p.trim)
        g.rect(51, 8, 16, 15, if (p.night) 0xFF2A3150.toInt() else 0xFFBFDCE4.toInt())
        if (p.night) {
            g.ellipse(63f, 12f, 2.2f, 2.2f, 0xFFF4E7BC.toInt())
            g.ellipse(61.6f, 11.6f, 1.6f, 1.6f, 0xFF2A3150.toInt())
            val stars = listOf(54 to 11, 57 to 16, 66 to 19, 55 to 20, 65 to 10)
            stars.forEach { (x, y) -> g.rect(x, y, 1, 1, 0xFFFFF3D0.toInt()) }
        } else {
            g.ellipse(56f, 12f, 3.4f, 2.2f, 0xFFFFFFFF.toInt())
            g.ellipse(60f, 12.4f, 2.6f, 1.8f, 0xFFFFFFFF.toInt())
            g.ellipse(62f, 19f, 2.4f, 1.2f, 0xFFD9EFF2.toInt())
        }
        g.rect(58, 8, 1, 15, p.trim)
        g.rect(51, 15, 16, 1, p.trim)
        g.rect(48, 5, 3, 21, p.accent)
        g.rect(67, 5, 3, 21, p.accent)
        g.rect(48, 5, 22, 1, darken(p.trim, 0.15f))

        // Shelf with books.
        g.rect(5, 13, 21, 2, p.wood)
        g.rect(5, 21, 21, 2, p.wood)
        val bookColors = if (p.dark) {
            listOf(0xFF9C7458, 0xFF7E9078, 0xFFA8736A, 0xFF8B8CA0, 0xFFC09A63)
        } else {
            listOf(0xFFC08A62, 0xFF8FA983, 0xFFC78477, 0xFF9CA0BB, 0xFFE0B77A)
        }.map { it.toInt() }
        var bx = 6
        bookColors.forEachIndexed { index, color ->
            val h = 3 + (index % 3)
            g.rect(bx, 13 - h, 3, h, color)
            bx += 4
        }
        bookColors.take(3).forEachIndexed { index, color ->
            g.rect(6 + index * 4, 21 - (3 + index), 3, 3 + index, color)
        }

        // Plant.
        g.rect(48, 31, 5, 5, p.woodLight)
        g.rect(48, 31, 5, 1, p.wood)
        g.ellipse(50.5f, 28f, 2.4f, 3.2f, p.leaf)
        g.ellipse(47.5f, 27f, 2f, 2.6f, lighten(p.leaf, 0.12f))
        g.ellipse(53.5f, 27.6f, 2f, 2.4f, darken(p.leaf, 0.12f))

        // Floor + boards.
        g.rect(0, 35, WIDTH, 2, p.trim)
        g.rect(0, 36, WIDTH, HEIGHT - 36, p.floor)
        var y = 40
        while (y < HEIGHT) {
            g.rect(0, y, WIDTH, 1, p.floorLine)
            y += 4
        }
        g.rect(18, 36, 1, 4, p.floorLine)
        g.rect(44, 40, 1, 4, p.floorLine)
        g.rect(62, 44, 1, 4, p.floorLine)

        // Rug.
        g.ellipse(31f, 46.5f, 21f, 5.6f, p.rugEdge)
        g.ellipse(31f, 46.3f, 19.4f, 4.5f, p.rug)
        g.ellipse(31f, 46.3f, 12f, 2.6f, darken(p.rug, 0.05f))

        when (activity) {
            AsherActivity.STUDY -> {
                // Stack of books on the floor.
                g.rect(55, 40, 9, 3, 0xFFC08A62.toInt())
                g.rect(56, 43, 9, 3, 0xFF8FA983.toInt())
                g.rect(55, 46, 9, 3, 0xFF9CA0BB.toInt())
                // Desk corner with lamp.
                g.rect(0, 27, 15, 3, p.wood)
                g.rect(1, 30, 2, 8, p.wood)
                g.rect(12, 30, 2, 8, p.wood)
                g.rect(4, 20, 2, 7, p.metal)
                g.triangle(1.5f, 20f, 8.5f, 20f, 5f, 15f, 0xFFE7C98F.toInt())
            }

            AsherActivity.WORK -> {
                // Wall clock.
                g.ellipse(31f, 11f, 5f, 5f, p.accentSoft)
                g.ellipse(31f, 11f, 4f, 4f, p.cream)
                g.rect(30, 8, 1, 4, p.eye)
                g.rect(31, 11, 3, 1, p.eye)
                // Cable + mug on the floor.
                g.line(52f, 38f, 58f, 42f, p.metal, 1)
                g.rect(58, 41, 4, 4, p.accent)
            }

            AsherActivity.READING -> {
                // Floor lamp.
                g.rect(61, 26, 2, 16, p.metal)
                g.rect(58, 43, 8, 2, p.metal)
                g.triangle(56f, 26f, 68f, 26f, 62f, 18f, 0xFFE7C98F.toInt())
                g.rect(56, 26, 12, 2, darken(0xFFE7C98F.toInt(), 0.12f))
                // Low side table with a cup.
                g.rect(6, 38, 10, 2, p.wood)
                g.rect(7, 40, 2, 6, p.wood)
                g.rect(13, 40, 2, 6, p.wood)
                g.rect(9, 35, 4, 3, p.cream)
            }

            AsherActivity.COOKING -> {
                // Kitchen counter.
                g.rect(0, 25, 18, 3, p.woodLight)
                g.rect(0, 28, 18, 7, p.accentSoft)
                g.rect(2, 18, 5, 7, p.metal)
                g.ellipse(4.5f, 18f, 3f, 1.4f, p.metal)
                g.rect(9, 20, 4, 5, p.wood)
                // Tiled wall patch.
                for (ty in 6..24 step 6) {
                    for (tx in 20..44 step 8) {
                        g.rect(tx, ty, 6, 1, p.wallShade)
                    }
                }
                // Hanging utensils.
                g.line(23f, 8f, 23f, 16f, p.metal, 1)
                g.ellipse(23f, 17f, 1.6f, 2.2f, p.metal)
                g.line(27f, 8f, 27f, 14f, p.metal, 1)
                g.rect(25, 14, 4, 3, p.woodLight)
            }

            AsherActivity.CLEANING -> {
                // Bucket with soapy water.
                g.rect(55, 39, 10, 8, p.metal)
                g.rect(55, 39, 10, 2, lighten(p.metal, 0.18f))
                g.ellipse(60f, 39f, 4.4f, 1.2f, 0xFFD9EFF2.toInt())
                g.ellipse(57f, 37.4f, 1.2f, 1.2f, 0xFFE9F7F8.toInt())
                g.ellipse(62f, 36.6f, 1.6f, 1.6f, 0xFFE9F7F8.toInt())
                // Sparkles.
                sparkle(g, 46, 20, p.accent)
                sparkle(g, 14, 30, p.accent)
                sparkle(g, 66, 30, p.accent)
            }

            AsherActivity.EXERCISE -> {
                // Gym mat and bottle.
                g.rect(4, 42, 18, 4, p.accent)
                g.rect(4, 42, 18, 1, lighten(p.accent, 0.12f))
                g.rect(62, 38, 4, 8, 0xFF9FC2CE.toInt())
                g.rect(62, 37, 4, 1, p.metal)
                g.rect(63, 40, 2, 3, lighten(0xFF9FC2CE.toInt(), 0.2f))
                // Poster.
                g.rect(22, 6, 10, 8, p.cream)
                g.rect(23, 7, 8, 6, p.accentSoft)
            }

            AsherActivity.REST -> {
                // Cushion glow and stars on the wall.
                g.ellipse(31f, 46f, 18f, 5.4f, p.accent)
                g.ellipse(31f, 45.4f, 15f, 4.2f, lighten(p.accent, 0.08f))
                val stars = listOf(12 to 9, 20 to 15, 30 to 7, 40 to 13, 16 to 24, 44 to 9)
                stars.forEach { (sx, sy) ->
                    g.rect(sx, sy, 1, 1, 0xFFF6E7B8.toInt())
                    g.rect(sx - 1, sy, 1, 1, 0x88F6E7B8.toInt())
                    g.rect(sx + 1, sy, 1, 1, 0x88F6E7B8.toInt())
                }
                // Hanging plant.
                g.line(9f, 4f, 9f, 12f, p.metal, 1)
                g.ellipse(9f, 14f, 3.4f, 3f, p.leaf)
                g.ellipse(7f, 17f, 2.2f, 2.4f, darken(p.leaf, 0.1f))
            }

            AsherActivity.PERSONAL, AsherActivity.CUSTOM -> {
                // Wall art plus a little side stool.
                g.rect(24, 8, 14, 10, p.wood)
                g.rect(25, 9, 12, 8, p.cream)
                g.ellipse(31f, 13f, 3.4f, 3f, p.accentSoft)
                g.rect(4, 38, 9, 2, p.wood)
                g.rect(5, 40, 2, 6, p.wood)
                g.rect(11, 40, 2, 6, p.wood)
                g.rect(7, 34, 4, 4, p.accent)
            }
        }
    }

    private fun sparkle(g: PixelGrid, x: Int, y: Int, color: Int) {
        g.rect(x, y - 1, 1, 3, color)
        g.rect(x - 1, y, 3, 1, color)
        g.rect(x, y, 1, 1, 0xFFFFF6DF.toInt())
    }

    // endregion

    // region Asher

    private fun drawAsher(
        g: PixelGrid,
        p: Palette,
        activity: AsherActivity,
        tailFrame: Int,
        blink: Boolean,
        accessory: String?,
        mood: AsherMood,
    ) {
        val sleeping = activity == AsherActivity.REST || mood == AsherMood.SLEEPY

        // Tail sits behind the body and sways across three frames.
        val sway = when (tailFrame % 3) {
            0 -> listOf(45f to 41f, 50f to 40.5f, 53.5f to 37f, 54.5f to 31f)
            1 -> listOf(45f to 41f, 50.5f to 40f, 55f to 35f, 56.5f to 28f)
            else -> listOf(45f to 41f, 50f to 40f, 52.5f to 38f, 52f to 32f)
        }
        for (i in 0 until sway.size - 1) {
            val (x0, y0) = sway[i]
            val (x1, y1) = sway[i + 1]
            g.line(x0, y0, x1, y1, if (sleeping) p.fur else p.fur, 5)
        }
        g.ellipse(sway.last().first, sway.last().second, 2.6f, 2.6f, p.fur)
        g.ellipse(sway.first().first, sway.first().second, 3f, 3f, p.fur)

        // Body.
        g.ellipse(31f, 37.5f, 13f, 10.4f, p.fur)
        g.ellipse(31f, 38.6f, 7.6f, 7.4f, p.cream)
        g.ellipse(26.5f, 44.3f, 4.4f, 3.4f, p.fur)
        g.ellipse(36.5f, 44.3f, 4.4f, 3.4f, p.fur)
        g.ellipse(26.5f, 45f, 3.2f, 2.3f, p.cream)
        g.ellipse(36.5f, 45f, 3.2f, 2.3f, p.cream)

        // Curled tail across the paws while resting.
        if (sleeping) {
            g.ellipse(28f, 45.6f, 9f, 2.6f, p.fur)
            g.ellipse(38f, 45.2f, 2.6f, 2.6f, p.fur)
        }

        // Head, cheeks and ears.
        g.ellipse(31f, 20.5f, 12.6f, 10.6f, p.fur)
        g.ellipse(20.4f, 25f, 3.8f, 3.4f, p.fur)
        g.ellipse(41.6f, 25f, 3.8f, 3.4f, p.fur)
        g.triangle(20.2f, 15f, 17.4f, 3.4f, 28.6f, 9.4f, p.fur)
        g.triangle(41.8f, 15f, 44.6f, 3.4f, 33.4f, 9.4f, p.fur)
        g.ellipse(27.5f, 11.8f, 3.4f, 2.2f, p.fur)
        g.ellipse(34.5f, 12f, 3.4f, 2.2f, p.fur)

        // Soft fur shading.
        val silhouette = g.maskOfOpaque()
        g.ellipse(36.5f, 26f, 11.5f, 9.5f, p.furShade, silhouette)
        g.ellipse(25f, 15f, 10f, 5.5f, p.furLight, silhouette)
        g.ellipse(31f, 32f, 8f, 3f, p.furShade, silhouette)

        g.outline(p.outline)

        // Inner ears.
        g.triangle(21.4f, 13.4f, 19.6f, 6.4f, 26.4f, 9.8f, p.pink)
        g.triangle(40.6f, 13.4f, 42.4f, 6.4f, 35.6f, 9.8f, p.pink)

        // Muzzle and face.
        g.ellipse(31f, 25.4f, 5.8f, 3.8f, p.cream)
        g.ellipse(31f, 29f, 4.2f, 1.6f, p.creamShade)

        val eyesClosed = blink || sleeping
        if (eyesClosed) {
            g.ellipse(26.2f, 20.8f, 3.2f, 0.8f, p.eye)
            g.ellipse(35.8f, 20.8f, 3.2f, 0.8f, p.eye)
            g.rect(23, 20, 1, 1, p.eye)
            g.rect(39, 20, 1, 1, p.eye)
        } else {
            g.ellipse(26.2f, 20.4f, 3.1f, 3.7f, p.eye)
            g.ellipse(35.8f, 20.4f, 3.1f, 3.7f, p.eye)
            g.ellipse(25.2f, 19.1f, 1f, 1.3f, 0xFFFFFFFF.toInt())
            g.ellipse(34.8f, 19.1f, 1f, 1.3f, 0xFFFFFFFF.toInt())
            g.rect(27, 22, 1, 1, 0xFFFFFFFF.toInt())
            g.rect(37, 22, 1, 1, 0xFFFFFFFF.toInt())
        }

        g.ellipse(31f, 23.6f, 1.6f, 1.2f, p.pink)
        g.line(31f, 24.8f, 29.8f, 26f, p.outline, 1)
        g.line(31f, 24.8f, 32.2f, 26f, p.outline, 1)

        // Whiskers.
        g.line(23.4f, 24.6f, 17.4f, 23.4f, lighten(p.cream, 0.1f), 1)
        g.line(23.4f, 25.8f, 17.6f, 27f, lighten(p.cream, 0.1f), 1)
        g.line(38.6f, 24.6f, 44.6f, 23.4f, lighten(p.cream, 0.1f), 1)
        g.line(38.6f, 25.8f, 44.4f, 27f, lighten(p.cream, 0.1f), 1)

        // Blush.
        g.ellipse(23.4f, 24.6f, 2.1f, 1.2f, p.blush)
        g.ellipse(38.6f, 24.6f, 2.1f, 1.2f, p.blush)

        drawActivityDetails(g, p, activity)
        drawAccessory(g, p, accessory)
    }

    private fun drawAsherHead(
        g: PixelGrid,
        p: Palette,
        cx: Float,
        cy: Float,
        scale: Float,
        blink: Boolean,
        glasses: Boolean,
    ) {
        g.ellipse(cx, cy + 2.4f * scale, 9.6f * scale, 8.2f * scale, p.fur)
        g.triangle(
            cx - 8f * scale, cy - 3f * scale,
            cx - 9.6f * scale, cy - 10.4f * scale,
            cx - 3.4f * scale, cy - 6.4f * scale,
            p.fur,
        )
        g.triangle(
            cx + 8f * scale, cy - 3f * scale,
            cx + 9.6f * scale, cy - 10.4f * scale,
            cx + 3.4f * scale, cy - 6.4f * scale,
            p.fur,
        )
        val mask = g.maskOfOpaque()
        g.ellipse(cx + 3f * scale, cy + 4f * scale, 8f * scale, 6f * scale, p.furShade, mask)
        g.outline(p.outline)
        g.ellipse(cx, cy + 5.4f * scale, 4.4f * scale, 2.8f * scale, p.cream)
        if (blink) {
            g.ellipse(cx - 3.6f * scale, cy + 1.6f * scale, 2.2f * scale, 0.7f * scale, p.eye)
            g.ellipse(cx + 3.6f * scale, cy + 1.6f * scale, 2.2f * scale, 0.7f * scale, p.eye)
        } else {
            g.ellipse(cx - 3.6f * scale, cy + 1.4f * scale, 2.2f * scale, 2.6f * scale, p.eye)
            g.ellipse(cx + 3.6f * scale, cy + 1.4f * scale, 2.2f * scale, 2.6f * scale, p.eye)
            g.rect(
                (cx - 4.4f * scale).toInt(),
                (cy + 0.4f * scale).toInt(),
                1,
                1,
                0xFFFFFFFF.toInt(),
            )
            g.rect(
                (cx + 2.6f * scale).toInt(),
                (cy + 0.4f * scale).toInt(),
                1,
                1,
                0xFFFFFFFF.toInt(),
            )
        }
        if (glasses) {
            g.rect((cx - 6f * scale).toInt(), (cy - 0.6f * scale).toInt(), (12 * scale).toInt(), 1, 0xFFC9A15A.toInt())
        }
        g.ellipse(cx, cy + 4.4f * scale, 1.2f * scale, 0.9f * scale, p.pink)
    }

    private fun drawActivityDetails(g: PixelGrid, p: Palette, activity: AsherActivity) {
        when (activity) {
            AsherActivity.STUDY -> {
                // Round glasses.
                val gold = 0xFFC9A15A.toInt()
                g.rect(23, 17, 7, 1, gold)
                g.rect(32, 17, 7, 1, gold)
                g.rect(23, 17, 1, 5, gold)
                g.rect(29, 17, 1, 5, gold)
                g.rect(32, 17, 1, 5, gold)
                g.rect(38, 17, 1, 5, gold)
                g.rect(30, 18, 2, 1, gold)
                g.rect(28, 22, 4, 1, gold)
                g.rect(33, 22, 4, 1, gold)
                // Open book resting on his paws.
                g.rect(21, 39, 10, 7, p.cream)
                g.rect(31, 39, 10, 7, p.cream)
                g.rect(30, 38, 2, 9, p.creamShade)
                g.rect(22, 41, 8, 1, p.creamShade)
                g.rect(22, 43, 8, 1, p.creamShade)
                g.rect(32, 41, 8, 1, p.creamShade)
                g.rect(32, 43, 8, 1, p.creamShade)
                g.rect(21, 39, 20, 1, darken(p.cream, 0.08f))
            }

            AsherActivity.COOKING -> {
                // Chef hat.
                outlinedEllipse(g, 25.4f, 6.6f, 3.2f, 3.2f, p.cream, p.outline)
                outlinedEllipse(g, 36.6f, 6.6f, 3.2f, 3.2f, p.cream, p.outline)
                outlinedEllipse(g, 31f, 5.6f, 6.4f, 4.2f, p.cream, p.outline)
                g.rect(25, 9, 13, 3, p.cream)
                g.rect(25, 11, 13, 1, p.creamShade)
                // Apron + spoon.
                g.rect(26, 33, 11, 10, p.cream)
                g.rect(26, 33, 11, 1, p.creamShade)
                g.rect(30, 35, 3, 1, p.pink)
                g.line(44f, 45f, 48f, 33f, p.wood, 2)
                outlinedEllipse(g, 48.4f, 31.4f, 2.2f, 2.6f, p.woodLight, p.outline)
            }

            AsherActivity.READING -> {
                // Book held up, tip of a blanket, tiny mug.
                g.rect(22, 36, 9, 8, p.cream)
                g.rect(31, 36, 9, 8, p.cream)
                g.rect(30, 35, 2, 10, p.creamShade)
                g.rect(23, 38, 7, 1, p.creamShade)
                g.rect(23, 40, 7, 1, p.creamShade)
                g.rect(23, 42, 7, 1, p.creamShade)
                g.rect(32, 38, 7, 1, p.creamShade)
                g.rect(32, 40, 7, 1, p.creamShade)
                g.rect(32, 42, 7, 1, p.creamShade)
                g.rect(20, 44, 22, 3, p.accent)
                g.rect(20, 44, 22, 1, lighten(p.accent, 0.12f))
            }

            AsherActivity.WORK -> {
                // Laptop.
                g.rect(20, 45, 22, 3, p.metal)
                g.rect(21, 44, 20, 1, lighten(p.metal, 0.15f))
                g.rect(22, 33, 18, 12, darken(p.metal, 0.35f))
                g.rect(23, 34, 16, 10, if (p.dark) 0xFF5D7C88.toInt() else 0xFFAECBD6.toInt())
                g.rect(25, 36, 8, 1, if (p.dark) 0xFF9BC3CE.toInt() else 0xFF6E8F9C.toInt())
                g.rect(25, 38, 10, 1, if (p.dark) 0xFF9BC3CE.toInt() else 0xFF6E8F9C.toInt())
                g.rect(25, 40, 6, 1, if (p.dark) 0xFF9BC3CE.toInt() else 0xFF6E8F9C.toInt())
                g.rect(37, 39, 2, 3, p.accent)
            }

            AsherActivity.CLEANING -> {
                // Broom in his paws.
                g.line(45f, 24f, 37f, 45f, p.wood, 2)
                g.ellipse(36f, 46.4f, 4.4f, 2.4f, 0xFFD8B678.toInt())
                g.rect(32, 45, 8, 1, 0xFFC6A265.toInt())
                g.rect(32, 47, 8, 1, 0xFFC6A265.toInt())
                sparkle(g, 20, 32, p.accent)
                sparkle(g, 45, 33, p.accent)
            }

            AsherActivity.EXERCISE -> {
                // Headband.
                g.rect(20, 12, 22, 3, 0xFFCB7F63.toInt())
                g.rect(20, 12, 22, 1, 0xFFE29B7E.toInt())
                g.rect(19, 13, 2, 3, 0xFFCB7F63.toInt())
                g.rect(41, 13, 2, 3, 0xFFCB7F63.toInt())
                // Dumbbell.
                g.rect(46, 42, 12, 2, p.metal)
                g.rect(44, 39, 4, 8, darken(p.metal, 0.3f))
                g.rect(56, 39, 4, 8, darken(p.metal, 0.3f))
                g.rect(45, 40, 2, 6, lighten(p.metal, 0.1f))
                // Sweat drop.
                g.ellipse(45.4f, 17.4f, 1.2f, 1.6f, 0xFFB9DCE8.toInt())
            }

            AsherActivity.REST -> {
                // Nightcap.
                g.triangle(25f, 12f, 31f, 2.4f, 36f, 12f, p.accentSoft)
                g.rect(25, 11, 12, 2, p.accent)
                outlinedEllipse(g, 31.4f, 2.8f, 2.2f, 2.2f, p.cream, p.outline)
                g.ellipse(31f, 45f, 13f, 3.4f, p.accentSoft)
            }

            AsherActivity.PERSONAL, AsherActivity.CUSTOM -> {
                // Coffee mug beside his paw.
                g.rect(41, 40, 6, 6, 0xFFD9A87E.toInt())
                g.rect(41, 40, 6, 1, 0xFFEBC49C.toInt())
                g.ellipse(47.6f, 42.6f, 1.6f, 1.8f, 0xFFD9A87E.toInt())
                g.rect(42, 41, 4, 1, 0xFF7A4E31.toInt())
                if (activity == AsherActivity.CUSTOM) {
                    // A little heart floating above him.
                    g.ellipse(46f, 12f, 2.4f, 2.4f, p.pink)
                    g.ellipse(50f, 12f, 2.4f, 2.4f, p.pink)
                    g.triangle(43.8f, 13.4f, 52.2f, 13.4f, 48f, 18.4f, p.pink)
                }
            }
        }
    }

    private fun drawAccessory(g: PixelGrid, p: Palette, accessory: String?) {
        when (accessory) {
            "bowtie" -> {
                val color = 0xFFC0704F.toInt()
                g.triangle(24.4f, 31f, 30.4f, 28.6f, 30.4f, 33.4f, color)
                g.triangle(37.6f, 31f, 31.6f, 28.6f, 31.6f, 33.4f, color)
                g.ellipse(31f, 31f, 1.6f, 1.6f, darken(color, 0.2f))
            }

            "scarf" -> {
                val color = 0xFF7C9177.toInt()
                g.rect(21, 28, 21, 4, color)
                g.rect(21, 28, 21, 1, lighten(color, 0.15f))
                g.rect(36, 31, 5, 9, color)
                g.rect(36, 38, 5, 1, lighten(color, 0.15f))
            }

            "flower" -> {
                val centers = listOf(21 to 8, 25 to 6, 41 to 7)
                centers.forEach { (x, y) ->
                    g.ellipse(x.toFloat(), y.toFloat(), 1.8f, 1.8f, 0xFFFBF0DE.toInt())
                    g.rect(x, y, 1, 1, 0xFFE8C46A.toInt())
                }
            }

            "beanie" -> {
                val color = 0xFF9C7458.toInt()
                outlinedEllipse(g, 31f, 8.4f, 10.6f, 5.6f, color, p.outline)
                g.rect(20, 10, 22, 3, darken(color, 0.08f))
                g.rect(20, 12, 22, 1, darken(color, 0.2f))
                outlinedEllipse(g, 31f, 2.8f, 2.4f, 2.2f, p.cream, p.outline)
            }
        }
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
