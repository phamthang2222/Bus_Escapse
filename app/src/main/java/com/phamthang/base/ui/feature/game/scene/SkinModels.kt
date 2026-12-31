package com.phamthang.base.ui.feature.game.scene

import com.phamthang.base.domain.game.BusSize
import com.phamthang.base.domain.game.BusSkin
import com.phamthang.base.domain.game.Layout
import com.phamthang.base.ui.feature.game.scene.Models.roofArrow

private const val GLASS = "2B3350"
private const val BODY_WIDTH = Layout.BUS_WIDTH - 0.3f

/** Dài hơn mức này là xe dài. */
private const val LONG_FROM = 6f

/**
 * Dáng xe của từng skin. Xe nhìn về -z, nằm gọn trong bề ngang [Layout.BUS_WIDTH] và chiều dài
 * [length]. Skin CLASSIC có dáng riêng cho từng loại xe, xem [ClassicModels]. Phần tô bằng paint đổi theo màu của xe, nên màu trong game giữ nguyên ở mọi skin.
 */
internal fun busModel(skin: BusSkin, size: BusSize): MeshBuilder {
    val length = size.length
    return when (skin) {
        BusSkin.CLASSIC -> ClassicModels.model(size)
        BusSkin.SURF -> MeshBuilder().apply { surfVan(length) }
        BusSkin.ICE_CREAM -> MeshBuilder().apply { iceCreamTruck(length) }
        BusSkin.FIRE_TRUCK -> MeshBuilder().apply { fireTruck(length) }
        BusSkin.SUPERCAR -> MeshBuilder().apply { superCar(length) }
        BusSkin.FORMULA -> MeshBuilder().apply { formulaCar(length) }
        BusSkin.DRIFT -> MeshBuilder().apply { driftCar(length) }
        BusSkin.TANK -> MeshBuilder().apply { tank(length) }
        BusSkin.ARTILLERY -> MeshBuilder().apply { artillery(length) }
        BusSkin.ARMORED -> MeshBuilder().apply { armoredCar(length) }
        BusSkin.CAT -> MeshBuilder().apply { catCar(length) }
        BusSkin.MONSTER -> MeshBuilder().apply { monsterTruck(length) }
    }
}

/** Xe lướt ván: van có hai tấm ván trên nóc. */
private fun MeshBuilder.surfVan(length: Float) {
    val h = length / 2
    val w = BODY_WIDTH
    solid("33364A").roundedBox(0f, 0.55f, 0f, w - 0.2f, 0.5f, length - 0.3f, 0.15f, 1)
    paint().roundedBox(0f, 1.2f, 0f, w, 1.4f, length, 0.65f, 4)
    solid("FFFFFF").roundedBox(0f, 1.75f, 0f, w + 0.03f, 0.16f, length - 0.5f, 0.07f, 1)
    solid(GLASS).roundedBox(0f, 2.15f, 0f, w - 0.22f, 1.1f, length - 0.5f, 0.5f, 4)
    for (i in 0..3) solid("FFFFFF")
        .roundedBox(
            0f,
            2.15f,
            -h + 1.35f + (length - 2.5f) * i / 3,
            w - 0.14f,
            1.1f,
            0.18f,
            0.05f,
            1,
        )
    paint(1.06f).roundedBox(0f, 2.9f, 0f, w - 0.1f, 0.66f, length - 0.4f, 0.33f, 4)
    solid("FFFFFF").sphere(0f, 1.25f, -h - 0.02f, 0.42f, 0.42f, 0.12f)
    // Hai ván lướt sóng ở hai mép nóc
    for (side in intArrayOf(-1, 1)) {
        solid(if (side < 0) "FF6B4A" else "2FC4B2")
            .sphere(side * 1.18f, 3.38f, 0.1f, 0.3f, 0.12f, h * 0.86f, 6, 18)
        solid("FFFFFF").sphere(side * 1.18f, 3.45f, 0.1f, 0.08f, 0.08f, h * 0.8f, 5, 12)
    }
    lamps(h, w - 0.2f, 1.2f)
    wheels(h, w)
    roofArrow(3.25f)
}

/** Xe kem: cây kem ở đuôi, mái hiên sọc hai bên. */
private fun MeshBuilder.iceCreamTruck(length: Float) {
    val h = length / 2
    val w = BODY_WIDTH
    solid("33364A").roundedBox(0f, 0.55f, 0f, w - 0.1f, 0.5f, length - 0.15f, 0.15f, 1)
    paint().roundedBox(0f, 1.05f, -h + 0.75f, w - 0.1f, 0.95f, 1.5f, 0.35f)
    solid(GLASS).roundedBox(0f, 1.85f, -h + 1.1f, w - 0.3f, 1.1f, 1.3f, 0.35f)
    paint().roundedBox(0f, 1.85f, 0.65f, w, 2.5f, length - 1.3f, 0.35f)
    solid("FFF3E0").roundedBox(0f, 1.0f, 0.65f, w + 0.03f, 0.5f, length - 1.6f, 0.1f, 1)
    for (side in intArrayOf(-1, 1)) {
        solid(GLASS).roundedBox(side * w / 2, 2.0f, 0.6f, 0.08f, 0.9f, 2.2f, 0.03f, 1)
        for (i in 0..5) solid(if (i % 2 == 0) "FFFFFF" else "FF6B8B")
            .roundedBox(
                side * (w / 2 + 0.04f),
                2.62f,
                -0.6f + i * 0.48f,
                0.3f,
                0.14f,
                0.48f,
                0.05f,
                1,
            )
    }
    // Cây kem trên nóc phía sau
    val z = h - 0.95f
    solid("E8A552").sphere(0f, 3.2f, z, 0.55f, 0.35f, 0.55f)
    solid("FFF6E5").sphere(0f, 3.6f, z, 0.85f, 0.5f, 0.85f, 8, 14)
    sphere(0f, 4.05f, z, 0.62f, 0.45f, 0.62f, 8, 14)
    sphere(0f, 4.45f, z, 0.36f, 0.4f, 0.36f)
    solid("FF3B4E").sphere(0f, 4.85f, z, 0.22f, 0.22f, 0.22f)
    lamps(h, w)
    wheels(h, w)
    roofArrow(3.12f)
}

/** Cứu hỏa: xe chỉ huy (ngắn), xe thang (dài). */
private fun MeshBuilder.fireTruck(length: Float) {
    val h = length / 2
    val big = length > LONG_FROM
    val w = BODY_WIDTH
    if (!big) {
        solid("33364A").roundedBox(0f, 0.6f, 0f, w - 0.1f, 0.5f, length - 0.1f, 0.15f, 1)
        paint()
            .loft(
                Cut(-h, 1.3f, .75f, 1.5f),
                Cut(-h + .5f, 1.45f, .7f, 1.8f),
                Cut(-h + 1.4f, 1.48f, .7f, 1.95f),
                Cut(h - .3f, 1.48f, .7f, 1.95f),
                Cut(h, 1.35f, .8f, 1.85f),
            )
        solid(GLASS)
            .loft(
                Cut(-h + 1.2f, 1.3f, 1.8f, 2f),
                Cut(-h + 1.8f, 1.32f, 1.8f, 2.75f),
                Cut(h - .5f, 1.32f, 1.8f, 2.75f),
                Cut(h - .15f, 1.25f, 1.8f, 2.2f),
                taper = .1f,
            )
        paint(1.06f).roundedBox(0f, 2.86f, .55f, 2.5f, .36f, length - 2.2f, .16f)
    } else {
        solid("33364A").roundedBox(0f, 0.55f, 0f, w - 0.1f, 0.5f, length - 0.15f, 0.15f, 1)
        paint().roundedBox(0f, 1.75f, -h + 1.1f, w, 2.2f, 2.1f, .3f)
        solid(GLASS).roundedBox(0f, 2.15f, -h + 1.0f, w + .04f, .85f, 2.16f, .22f)
        paint(1.06f).roundedBox(0f, 2.85f, -h + 1.15f, w, .45f, 2.1f, .2f)
        paint().roundedBox(0f, 1.75f, 1.1f, w, 2.2f, length - 2.4f, .15f)
        solid("C9CDDD")
        for (s in intArrayOf(-1, 1)) for (i in 0..2) roundedBox(
            s * w / 2,
            1.75f,
            -.6f + i * 1.65f,
            .08f,
            1.1f,
            1.35f,
            .03f,
            1,
        )
        solid("F4F6FF")
        for (s in intArrayOf(-1, 1)) roundedBox(s * .62f, 3.2f, 1.75f, .16f, .2f, 4.3f, .05f, 1)
        for (i in 0..5) roundedBox(0f, 3.2f, 1.35f + i * .5f, 1.2f, .12f, .14f, .04f, 1)
    }
    solid("FFFFFF").roundedBox(0f, 1.15f, 0.1f, w + .05f, .2f, length - .7f, .06f, 1)
    val z = if (big) -h + 1f else -h + 2f
    val y = if (big) 3.2f else 3.15f
    solid("454960").roundedBox(0f, y - .08f, z - .15f, 2.2f, .14f, .4f, .05f, 1)
    solid("FF3B30").roundedBox(-.62f, y + .08f, z - .15f, .9f, .3f, .36f, .1f)
    solid("2F7BFF").roundedBox(.62f, y + .08f, z - .15f, .9f, .3f, .36f, .1f)
    lamps(h, w - .2f, 1.25f)
    wheels(h, w)
    if (big) roofArrow(2.9f, -.05f, .85f) else roofArrow(3.07f, .95f, .8f)
}

/** Siêu xe góc cạnh: thấp, có cánh gió; bản dài có 6 bánh. */
private fun MeshBuilder.superCar(length: Float) {
    val h = length / 2
    val big = length > LONG_FROM
    val f = -h
    solid("22242F").roundedBox(0f, .5f, 0f, 2.7f, .3f, length - .5f, .1f, 1)
    paint()
        .loft(
            Cut(f, 1.05f, .45f, .72f),
            Cut(f + .5f, 1.42f, .42f, .95f),
            Cut(f + 1.5f, 1.5f, .42f, 1.25f),
            Cut(.1f, 1.42f, .42f, 1.4f),
            Cut(h - 1.4f, 1.5f, .42f, 1.62f),
            Cut(h - .2f, 1.45f, .55f, 1.55f),
            Cut(h, 1.35f, .7f, 1.42f),
            square = 7f,
            taper = .1f,
        )
    solid(GLASS)
        .loft(
            Cut(f + 1.5f, 1.0f, 1.1f, 1.25f),
            Cut(f + 2.4f, 1.12f, 1.1f, 2.0f),
            Cut(h - 1.7f, 1.08f, 1.1f, 2.1f),
            Cut(h - .5f, .8f, 1.3f, 1.6f),
            square = 6f,
            taper = .28f,
        )
    paint(1.05f)
        .loft(
            Cut(f + 2.15f, .72f, 1.9f, 2.0f),
            Cut(f + 2.5f, .84f, 1.9f, 2.14f),
            Cut(h - 1.6f, .82f, 1.9f, 2.2f),
            Cut(h - .95f, .7f, 1.7f, 1.95f),
            square = 8f,
        )
    for (s in intArrayOf(-1, 1)) {
        solid("22242F").roundedBox(s * 1.42f, 1.05f, h - 1.95f, .2f, .5f, .9f, .08f, 1)
        solid("FFF6C8").roundedBox(s * .95f, .98f, f + .55f, .62f, .16f, .3f, .06f, 1)
        solid("22242F").roundedBox(s * .75f, .62f, f + .06f, .7f, .2f, .16f, .05f, 1)
        solid("FF4B3E").roundedBox(s * .9f, 1.3f, h, .7f, .13f, .1f, .04f, 1)
        solid("22242F").roundedBox(s * .95f, 1.85f, h - .35f, .14f, .55f, .4f, .05f, 1)
        solid("8D93A8").wheel(s * .35f, .7f, h - .02f, .15f, .3f, 8)
        paint(.8f).roundedBox(s * .48f, 1.68f, h - .75f, .1f, .1f, .8f, .04f, 1)
    }
    paint(.92f).roundedBox(0f, 2.15f, h - .3f, 2.9f, .13f, .6f, .06f, 1)
    if (big) tires(.58f, .5f, 1.27f, f + 1.15f, .9f, h - 1.05f, hub = "FFC414")
    else tires(.58f, .5f, 1.27f, f + 1.1f, h - 1.05f, hub = "FFC414")
    roofArrow(2.25f, .45f, if (big) .9f else .68f)
}

/** Xe đua F1: bánh lộ, cánh gió trước và sau. */
private fun MeshBuilder.formulaCar(length: Float) {
    val h = length / 2
    val big = length > LONG_FROM
    val f = -h
    paint()
        .loft(
            Cut(f + .15f, .2f, .5f, .75f),
            Cut(f + 1.2f, .36f, .5f, 1.05f),
            Cut(f + 2.1f, .55f, .45f, 1.45f),
            Cut(-.1f, .72f, .4f, 1.5f),
            Cut(h - 1.2f, .55f, .45f, 1.5f),
            Cut(h - .3f, .25f, .6f, 1.2f),
            square = 3.5f,
        )
    paint(.97f)
        .loft(
            Cut(-.95f, 1.0f, .4f, 1.0f),
            Cut(-.5f, 1.22f, .4f, 1.3f),
            Cut(.5f, 1.22f, .4f, 1.25f),
            Cut(h - 1.35f, .6f, .4f, .9f),
            square = 5f,
        )
    paint(1.05f)
        .loft(
            Cut(-.2f, .3f, 1.4f, 1.8f),
            Cut(.1f, .4f, 1.4f, 2.35f),
            Cut(.8f, .34f, 1.4f, 2.2f),
            Cut(h - .8f, .1f, 1.3f, 1.6f),
            square = 3f,
            segments = 14,
        )
    solid("22242F").roundedBox(0f, 1.52f, -.6f, .8f, .12f, 1.1f, .05f, 1)
    solid("FFFFFF").sphere(0f, 1.8f, -.45f, .32f, .34f, .34f)
    solid(GLASS).sphere(0f, 1.83f, -.6f, .28f, .15f, .24f)
    // Cánh gió
    paint().roundedBox(0f, .42f, f + .3f, 3.0f, .12f, .6f, .05f, 1)
    solid("FFFFFF").roundedBox(0f, .56f, f + .52f, 3.0f, .1f, .26f, .04f, 1)
    paint().roundedBox(0f, 2.0f, h - .35f, 2.7f, .14f, .62f, .06f, 1)
    solid("FFFFFF").roundedBox(0f, 2.16f, h - .14f, 2.7f, .1f, .24f, .04f, 1)
    for (s in intArrayOf(-1, 1)) {
        solid("22242F").roundedBox(s * 1.45f, .6f, f + .35f, .1f, .5f, .75f, .04f, 1)
        roundedBox(s * 1.35f, 1.7f, h - .35f, .1f, .95f, .8f, .04f, 1)
    }
    solid("22242F").roundedBox(0f, 1.3f, h - .35f, .2f, 1.2f, .25f, .05f, 1)
    for (z in floatArrayOf(f + 1.35f, h - 1.05f)) solid("454960")
        .roundedBox(0f, .72f, z, 2.2f, .1f, .16f, .04f, 1)
    if (big) {
        tires(.72f, .66f, 1.17f, f + 1.4f, h - 2.55f, h - 1.05f, hub = "FFC414")
        roofArrow(2.45f, .75f, .95f)
    } else {
        tires(.7f, .66f, 1.17f, f + 1.35f, h - 1.05f, hub = "FFC414")
        roofArrow(2.45f, .55f, .72f)
    }
}

/** Xe drift (ngắn), xe tải chở xe drift (dài). */
private fun MeshBuilder.driftCar(length: Float) {
    val h = length / 2
    val big = length > LONG_FROM
    val w = BODY_WIDTH
    fun car(c: Float, y: Float, k: Float) { // c: tâm z, k: nửa dài
        paint()
            .loft(
                Cut(c - k, 1.15f, y + .35f, y + .85f),
                Cut(c - k + .4f, 1.4f, y + .3f, y + 1.1f),
                Cut(c - k + 1.5f, 1.42f, y + .3f, y + 1.3f),
                Cut(c + k - 1f, 1.42f, y + .3f, y + 1.38f),
                Cut(c + k, 1.25f, y + .4f, y + 1.25f),
                square = 5f,
            )
        solid(GLASS)
            .loft(
                Cut(c - k + 1.45f, 1.05f, y + 1.2f, y + 1.32f),
                Cut(c - k + 2.2f, 1.12f, y + 1.2f, y + 2.05f),
                Cut(c + k - 1.5f, 1.12f, y + 1.2f, y + 2.05f),
                Cut(c + k - .55f, 1.0f, y + 1.2f, y + 1.45f),
                square = 5f,
                taper = .22f,
            )
        paint(1.05f).roundedBox(0f, y + 2.08f, c + (.7f) / 2, 1.85f, .2f, 2 * k - 3.6f, .1f)
        for (s in intArrayOf(-1, 1)) {
            solid("FFFFFF").roundedBox(s * .3f, y + 1.27f, c - k + .95f, .26f, .1f, 1.0f, .04f, 1)
            solid("FFF6C8").roundedBox(s * .92f, y + .88f, c - k + .12f, .5f, .22f, .2f, .08f, 1)
            solid("FF4B3E").roundedBox(s * .85f, y + 1.0f, c + k - .02f, .55f, .22f, .12f, .05f, 1)
            solid("22242F").roundedBox(s * .85f, y + 1.65f, c + k - .3f, .12f, .6f, .3f, .04f, 1)
            solid("8D93A8").wheel(s * .85f, y + .5f, c + k - .02f, .2f, .28f, 8)
        }
        solid("22242F").roundedBox(0f, y + 1.98f, c + k - .25f, 2.7f, .14f, .55f, .05f, 1)
    }
    if (!big) {
        car(0f, 0f, h)
        tires(.58f, .48f, 1.25f, -h + 1.05f, h - 1.05f, hub = "FFFFFF")
        roofArrow(2.22f, .45f, .72f)
    } else {
        solid("33364A").roundedBox(0f, .75f, .2f, 2.6f, .4f, length - .6f, .12f, 1)
        paint().roundedBox(0f, 1.75f, -h + .95f, w - .1f, 2.0f, 1.8f, .4f)
        solid(GLASS).roundedBox(0f, 2.15f, -h + .85f, w - .06f, .8f, 1.7f, .3f)
        paint(1.05f).roundedBox(0f, 2.85f, -h + 1f, w - .15f, .4f, 1.7f, .18f)
        solid("8D93A8").roundedBox(0f, 1.05f, 1.05f, w, .24f, 5.8f, .08f, 1)
        car(1.25f, 1.25f, 2.6f)
        for (s in intArrayOf(-1, 1)) for (z in floatArrayOf(.2f, 2.85f)) {
            solid("22242F").wheel(s * 1.22f, 1.72f, z, .52f, .42f, 14)
            solid("FFFFFF").wheel(s * 1.44f, 1.72f, z, .28f, .05f, 10)
        }
        lamps(h, w - .3f, 1.15f)
        tires(.55f, .42f, 1.27f, -h + 1.1f, 1.6f, 2.9f)
        roofArrow(3.45f, 1.65f, .75f)
    }
}

/** Xe tăng: một nòng (ngắn), hai nòng (dài). */
private fun MeshBuilder.tank(length: Float) {
    val h = length / 2
    val big = length > LONG_FROM
    val f = -h
    for (s in intArrayOf(-1, 1)) {
        solid("2B2D3A")
            .loft(
                Cut(f + .1f, .36f, .45f, 1.0f),
                Cut(f + .6f, .38f, .05f, 1.3f),
                Cut(h - .6f, .38f, .05f, 1.3f),
                Cut(h - .1f, .36f, .45f, 1.0f),
                x = s * 1.12f,
                square = 6f,
                segments = 14,
            )
        val n = if (big) 6 else 4
        for (i in 0 until n) solid("8D93A8")
            .wheel(s * 1.48f, .5f, f + .85f + (length - 1.7f) * i / (n - 1), .36f, .08f, 10)
        val t = if (big) 14 else 9
        for (i in 0 until t) {
            val z = f + .7f + (length - 1.4f) * i / (t - 1)
            solid("5A5D73").rect(s * 1.12f - .36f, z - .1f, s * 1.12f + .36f, z + .1f, 1.33f)
        }
    }
    paint()
        .loft(
            Cut(f + .15f, .95f, .8f, 1.1f),
            Cut(f + .8f, 1.0f, .5f, 1.65f),
            Cut(h - .4f, 1.0f, .5f, 1.7f),
            Cut(h - .05f, .95f, .7f, 1.45f),
            square = 7f,
        )
    paint(.93f).roundedBox(-1.18f, 1.48f, .3f, .7f, .16f, length - 1.7f, .05f, 1)
    roundedBox(1.18f, 1.48f, .3f, .7f, .16f, length - 1.7f, .05f, 1)
    val c = if (big) .75f else .55f
    val r = if (big) 1.75f else 1.45f
    paint(1.03f)
        .loft(
            Cut(c - r, .8f, 1.6f, 2.1f),
            Cut(c - r + .5f, 1.2f, 1.6f, 2.5f),
            Cut(c + r - .6f, 1.25f, 1.6f, 2.55f),
            Cut(c + r, 1.0f, 1.65f, 2.3f),
            square = 5f,
            taper = .12f,
        )
    val mouth = f + .05f
    for (x in if (big) floatArrayOf(-.42f, .42f) else floatArrayOf(0f)) {
        paint(.85f)
            .loft(
                Cut(c - r - .9f, .2f, 1.88f, 2.28f),
                Cut(c - r + .3f, .24f, 1.84f, 2.32f),
                x = x,
                square = 2f,
                smooth = 1,
                segments = 12,
            )
        tube(x, 2.08f, mouth, c - r, .14f, "5A5D73")
        tube(x, 2.08f, mouth, mouth + .45f, .24f, "2B2D3A")
    }
    paint(.8f).roundedBox(.75f, 2.62f, c + r - .75f, .6f, .16f, .6f, .07f, 1)
    solid("22242F").roundedBox(-1.0f, 3.0f, c + r - .3f, .06f, 1.3f, .06f, .02f, 1)
    for (s in intArrayOf(-1, 1)) solid("FFF6C8")
        .sphere(s * .68f, 1.5f, f + .5f, .17f, .17f, .14f, 5, 8)
    roofArrow(2.6f, c + .15f, if (big) 1f else .82f)
}

/** Xe pháo: hai khẩu pháo (ngắn), giàn rocket (dài). */
private fun MeshBuilder.artillery(length: Float) {
    val h = length / 2
    val big = length > LONG_FROM
    val w = BODY_WIDTH
    if (!big) {
        solid("33364A").roundedBox(0f, .8f, 0f, 2.5f, .4f, length - .3f, .12f, 1)
        paint()
            .loft(
                Cut(-h + .05f, 1.05f, .8f, 1.6f),
                Cut(-h + .4f, 1.12f, .8f, 1.8f),
                Cut(-h + 1.6f, 1.18f, .8f, 1.9f),
                Cut(h - .2f, 1.2f, .8f, 1.9f),
                Cut(h, 1.1f, .85f, 1.8f),
                square = 7f,
            )
        solid(GLASS).roundedBox(0f, 2.15f, -.45f, 2.1f, .8f, 1.5f, .15f)
        paint(1.05f).roundedBox(0f, 2.66f, .35f, 2.2f, .3f, 3.1f, .1f)
        for (s in intArrayOf(-1, 1)) {
            paint(.9f).roundedBox(s * 1.12f, 2.55f, 1.25f, .55f, .75f, 1.5f, .12f)
            tube(s * 1.14f, 2.62f, -h + .15f, .9f, .14f, "5A5D73")
            tube(s * 1.14f, 2.62f, -h + .1f, -h + .6f, .22f, "2B2D3A")
            solid("FFF6C8").sphere(s * .75f, 1.35f, -h + .1f, .22f, .22f, .12f)
        }
        solid("22242F").roundedBox(0f, 1.2f, -h + .02f, 1.0f, .5f, .12f, .04f, 1)
        solid("22242F").wheel(0f, 1.6f, h - .02f, .1f, .1f, 8)
        tires(.68f, .5f, 1.22f, -h + 1.05f, h - 1.05f, hub = "6D7188")
        roofArrow(2.83f, .55f, .82f)
    } else {
        solid("33364A").roundedBox(0f, .85f, 0f, 2.4f, .4f, length - .4f, .12f, 1)
        paint().roundedBox(0f, 1.75f, -h + 1.05f, w - .15f, 1.9f, 2f, .25f)
        solid(GLASS).roundedBox(0f, 2.15f, -h + .95f, w - .1f, .7f, 1.9f, .2f)
        paint(1.05f).roundedBox(0f, 2.75f, -h + 1.1f, w - .2f, .35f, 1.95f, .15f)
        paint(.85f).roundedBox(0f, 1.35f, 1.1f, 2.7f, .5f, 5.4f, .1f, 1)
        // Giàn rocket 3 x 2
        paint(1.03f).roundedBox(0f, 2.65f, 1.35f, 2.8f, 1.9f, 4.4f, .15f)
        for (i in -1..1) for (j in 0..1) {
            val y = 2.22f + j * .85f
            solid("22242F")
                .loft(
                    Cut(-1.0f, .37f, y - .37f, y + .37f),
                    Cut(-.8f, .37f, y - .37f, y + .37f),
                    x = i * .88f,
                    square = 2f,
                    smooth = 1,
                    segments = 12,
                )
            solid(if (j == 0) "FF6B4A" else "FF4B3E")
                .sphere(i * .88f, y, -1.05f, .27f, .27f, .6f, 6, 10)
        }
        for (z in floatArrayOf(.1f, 2.6f)) solid("454960")
            .roundedBox(0f, 2.65f, z, 2.88f, 1.98f, .2f, .1f, 1)
        lamps(h - .05f, w - .4f, 1.3f)
        tires(.66f, .5f, 1.22f, -h + 1.1f, 1.2f, 2.75f, hub = "6D7188")
        roofArrow(3.64f, 1.55f, 1f)
    }
}

/** Xe bọc thép: 4 bánh (ngắn), 8 bánh (dài). */
private fun MeshBuilder.armoredCar(length: Float) {
    val h = length / 2
    val big = length > LONG_FROM
    val f = -h
    paint()
        .loft(
            Cut(f, .85f, .95f, 1.25f),
            Cut(f + .9f, 1.38f, .6f, 1.75f),
            Cut(h - .5f, 1.4f, .6f, 1.8f),
            Cut(h, 1.15f, .8f, 1.6f),
            square = 8f,
        )
    paint(1.04f)
        .loft(
            Cut(f + .75f, 1.2f, 1.6f, 1.8f),
            Cut(f + 1.7f, 1.32f, 1.6f, 2.65f),
            Cut(h - .45f, 1.32f, 1.6f, 2.7f),
            Cut(h - .1f, 1.2f, 1.6f, 2.3f),
            square = 8f,
            taper = .22f,
        )
    for (s in intArrayOf(-1, 1)) {
        solid(GLASS).roundedBox(s * .5f, 2.2f, f + 1.18f, .62f, .24f, .3f, .05f, 1)
        for (i in 0..(if (big) 4 else 1)) solid(GLASS)
            .roundedBox(s * 1.2f, 2.2f, f + 2.4f + i * 1.05f, .16f, .24f, .5f, .04f, 1)
        solid("FFF6C8").sphere(s * .85f, 1.4f, f + .42f, .18f, .18f, .14f, 5, 8)
        paint(.72f).sphere(s * .82f, 2.6f, f + (if (big) 3.1f else 2.35f), .3f, .12f, .55f, 5, 10)
        sphere(s * .7f, 2.62f, h - .95f, .36f, .11f, .42f, 5, 10)
    }
    val g = if (big) h - 1.2f else h - .85f
    solid("5A5D73").roundedBox(0f, 2.9f, g + .15f, .8f, .4f, .8f, .15f)
    tube(.62f, 3.0f, g - 1.1f, g + .1f, .1f, "2B2D3A")
    solid("5A5D73").roundedBox(.5f, 3.0f, g + .1f, .5f, .3f, .5f, .1f, 1)
    if (big) tires(.62f, .45f, 1.27f, f + 1.15f, f + 2.95f, h - 2.65f, h - 1.05f, hub = "6D7188")
    else tires(.68f, .48f, 1.25f, f + 1.2f, h - 1.05f, hub = "6D7188")
    roofArrow(2.76f, if (big) -.1f else .15f, if (big) .95f else .68f)
}

/** Xe mèo. */
private fun MeshBuilder.catCar(length: Float) {
    val h = length / 2
    val w = BODY_WIDTH
    solid("33364A").roundedBox(0f, 0.55f, 0f, w - 0.2f, 0.5f, length - 0.4f, 0.15f, 1)
    paint().roundedBox(0f, 1.75f, 0f, w, 2.4f, length - 0.1f, 0.85f, 5)
    for (i in 0..1) for (side in intArrayOf(-1, 1)) solid(GLASS)
        .roundedBox(side * (w / 2 - 0.02f), 2.0f, 0.1f + i * 1.35f, 0.1f, 0.8f, 0.95f, 0.04f, 1)
    for (side in intArrayOf(-1, 1)) {
        // Tai
        paint(0.94f).sphere(side * 0.98f, 3.0f, -h + 0.85f, 0.46f, 0.85f, 0.32f, 6, 4)
        solid("FFB3C4").sphere(side * 0.98f, 3.05f, -h + 0.68f, 0.26f, 0.55f, 0.22f, 6, 4)
        solid("FFFFFF").sphere(side * 0.72f, 2.1f, -h + 0.12f, 0.36f, 0.42f, 0.16f)
        solid("22242F").sphere(side * 0.7f, 2.1f, -h + 0.0f, 0.2f, 0.28f, 0.12f)
        for (k in -1..1) solid("22242F")
            .roundedBox(side * 1.3f, 1.4f + k * 0.2f, -h + 0.12f, 0.7f, 0.05f, 0.05f, 0.02f, 1)
        paint(0.72f).roundedBox(side * 1.0f, 2.9f, 0.6f, 0.75f, 0.14f, 0.26f, 0.06f, 1)
        roundedBox(side * 1.0f, 2.9f, 1.25f, 0.75f, 0.14f, 0.26f, 0.06f, 1)
    }
    solid("FF8FA8").sphere(0f, 1.62f, -h + 0.0f, 0.2f, 0.15f, 0.14f)
    paint(0.9f)
    for (i in 0..5) sphere(
        0.75f + 0.06f * i * i * 0.4f,
        2.2f + i * 0.36f,
        h - 0.15f,
        0.25f,
        0.3f,
        0.25f,
    )
    wheels(h, w)
    roofArrow(2.97f)
}

/** Xe quái vật: bánh khổng lồ; bản dài có 6 bánh. */
private fun MeshBuilder.monsterTruck(length: Float) {
    val h = length / 2
    val big = length > LONG_FROM
    val f = -h
    solid("454960").roundedBox(0f, 1.25f, 0f, 1.5f, .4f, length - 1.2f, .12f, 1)
    paint()
        .loft(
            Cut(f + .05f, 1.0f, 1.6f, 2.2f),
            Cut(f + .5f, 1.2f, 1.55f, 2.45f),
            Cut(f + 1.7f, 1.25f, 1.55f, 2.55f),
            Cut(h - .2f, 1.25f, 1.55f, 2.55f),
            Cut(h - .02f, 1.15f, 1.65f, 2.45f),
            square = 6f,
        )
    val back = if (big) .9f else .95f
    solid(GLASS)
        .loft(
            Cut(f + 1.2f, 1.0f, 2.45f, 2.6f),
            Cut(f + 1.75f, 1.08f, 2.45f, 3.2f),
            Cut(back, 1.08f, 2.45f, 3.2f),
            Cut(back + .3f, 1.05f, 2.45f, 2.7f),
            square = 6f,
            taper = .12f,
        )
    paint(1.05f).roundedBox(0f, 3.28f, (f + 1.55f + back) / 2, 2.2f, .25f, back - f - 1.35f, .11f)
    solid("22242F").roundedBox(0f, 2.56f, (back + .35f + h) / 2, 2.0f, .1f, h - back - .6f, .04f, 1)
    for (s in intArrayOf(-1, 1)) {
        solid("FFF6C8").roundedBox(s * .75f, 2.1f, f + .1f, .5f, .3f, .2f, .08f, 1)
        solid("FF4B3E").roundedBox(s * .85f, 2.2f, h, .4f, .3f, .1f, .04f, 1)
        solid("FFC414").roundedBox(s * .4f, 2.52f, f + .85f, .28f, .14f, .8f, .05f, 1)
        solid("C9CDDD").roundedBox(s * .85f, 3.0f, back + .55f, .14f, 1.2f, .14f, .05f, 1)
    }
    for (i in -1..1) solid("FFE27A").sphere(i * .6f, 3.5f, back + .1f, .22f, .2f, .14f, 5, 8)
    if (big) tires(1.02f, .72f, 1.18f, f + 1.15f, .15f + .1f, h - 1.12f, hub = "FFC414")
    else tires(1.08f, .74f, 1.17f, f + 1.15f, h - 1.15f, hub = "FFC414")
    roofArrow(3.42f, (f + 1.55f + back) / 2 + (if (big) .3f else .22f), if (big) .95f else .7f)
}

private fun MeshBuilder.wheels(half: Float, w: Float, r: Float = 0.55f, inset: Float = 1.35f) {
    for (side in intArrayOf(-1, 1)) for (z in floatArrayOf(-half + inset, half - inset)) {
        solid("22242F").wheel(side * (w / 2 - 0.12f), r, z, r, 0.42f)
        solid("C9CDDD").wheel(side * (w / 2 + 0.09f), r, z, r * 0.47f, 0.04f, 10)
    }
}

private fun MeshBuilder.lamps(half: Float, w: Float, y: Float = 1.15f) {
    for (side in intArrayOf(-1, 1)) {
        solid("FFF6C8").roundedBox(side * (w / 2 - 0.5f), y, -half, 0.52f, 0.36f, 0.2f, 0.09f, 1)
        solid("FF4B3E").roundedBox(side * (w / 2 - 0.45f), y, half, 0.4f, 0.42f, 0.16f, 0.07f, 1)
    }
}

private fun MeshBuilder.tires(
    r: Float,
    width: Float,
    x: Float,
    vararg zs: Float,
    hub: String = "C9CDDD",
) {
    for (z in zs) for (side in intArrayOf(-1, 1)) {
        solid("22242F").wheel(side * x, r, z, r, width, 16)
        solid(hub).wheel(side * (x + width / 2 + 0.01f), r, z, r * 0.55f, 0.05f, 10)
    }
}

private fun MeshBuilder.tube(x: Float, y: Float, z0: Float, z1: Float, r: Float, color: String) =
    solid(color)
        .loft(
            Cut(z0, r, y - r, y + r),
            Cut(z1, r, y - r, y + r),
            x = x,
            square = 2f,
            smooth = 1,
            segments = 10,
        )
