package com.phamthang.base.engine.scene

import com.badlogic.gdx.math.MathUtils.random
import com.phamthang.base.domain.game.bus.BusColor
import com.phamthang.base.engine.render.Batch

/** Các hạt nhỏ: khói, tia va chạm, pháo giấy. */
internal class Effects {
    private class Particle {
        var life = 0f
        var maxLife = 1f
        var x = 0f; var y = 0f; var z = 0f
        var vx = 0f; var vy = 0f; var vz = 0f
        var gravity = 0f
        var size = 0f
        var r = 1f; var g = 1f; var b = 1f
        var spin = 0f
    }

    private val pool = Array(CAPACITY) { Particle() }
    private var next = 0

    fun clear() = pool.forEach { it.life = 0f }

    fun smoke(x: Float, z: Float, count: Int) = repeat(count) {
        spawn(x + random(-0.9f, 0.9f), 0.5f, z + random(-0.9f, 0.9f), random(-2f, 2f), random(1f, 3f), random(-2f, 2f), 0f, random(0.7f, 1.3f), 0.5f, 1f, 1f, 1f)
    }

    /** Một cụm khói từ ống xả của Truck, bay theo hướng ([vx], [vz]). */
    fun exhaust(x: Float, y: Float, z: Float, vx: Float, vz: Float) = spawn(
        x, y, z, vx + random(-0.4f, 0.4f), random(1f, 2f), vz + random(-0.4f, 0.4f), 0f, random(0.95f, 1.35f), 1f, 1f, 1f, 1f
    )

    fun crash(x: Float, z: Float) = repeat(16) {
        val yellow = random(0.5f, 0.95f)
        spawn(x, 2.5f, z, random(-11f, 11f), random(5f, 13f), random(-11f, 11f), -26f, random(0.4f, 0.8f), 0.6f, 1f, yellow, 0.2f)
    }

    /** Mảnh băng văng ra khi xe tan băng. */
    fun iceShards(x: Float, z: Float) = repeat(18) {
        val shade = random(0.55f, 0.95f)
        spawn(x + random(-1.2f, 1.2f), 2.5f, z + random(-1.2f, 1.2f), random(-8f, 8f), random(5f, 12f), random(-8f, 8f), -26f, random(0.35f, 0.7f), 0.8f, shade, 0.95f, 1f)
    }

    fun confetti(x: Float, z: Float, count: Int) = repeat(count) {
        val c = BusColor.entries.random()
        spawn(x, 4f, z, random(-8f, 8f), random(8f, 18f), random(-8f, 8f), -24f, random(0.35f, 0.6f), 1.1f, c.r, c.g, c.b)
    }

    private fun spawn(
        x: Float, y: Float, z: Float, vx: Float, vy: Float, vz: Float,
        gravity: Float, size: Float, life: Float, r: Float, g: Float, b: Float
    ) {
        val p = pool[next]
        next = (next + 1) % CAPACITY
        p.x = x; p.y = y; p.z = z
        p.vx = vx; p.vy = vy; p.vz = vz
        p.gravity = gravity
        p.size = size
        p.life = life
        p.maxLife = life
        p.r = r; p.g = g; p.b = b
        p.spin = random(-8f, 8f)
    }

    fun update(dt: Float) {
        for (p in pool) {
            if (p.life <= 0f) continue
            p.life -= dt
            p.vy += p.gravity * dt
            p.x += p.vx * dt
            p.y = (p.y + p.vy * dt).coerceAtLeast(0.1f)
            p.z += p.vz * dt
        }
    }

    fun addTo(batch: Batch) {
        for (p in pool) {
            if (p.life <= 0f) continue
            val t = p.life / p.maxLife
            batch.add(p.x, p.y, p.z, p.spin * p.life, p.r, p.g, p.b, p.size * minOf(1f, t * 2f), p.spin * p.life)
        }
    }

    private companion object {
        const val CAPACITY = 200
    }
}
