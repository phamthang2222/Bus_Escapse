package com.phamthang.base.ui.feature.game.scene

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Camera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.utils.Disposable
import com.phamthang.base.domain.game.Bus

/** Chữ số và ký hiệu trên sân: số ghế còn trống dưới xe đang đậu, dấu hỏi, chìa khóa, dấu xoay, số đếm ngược. */
internal class SceneLabels : Disposable {
    private val texture = Texture(Gdx.files.internal("game/digits.png"), true).apply {
        setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear)
    }
    private val digits = Array(10) { TextureRegion(texture, it * CELL_W, 0, CELL_W, CELL_H) }
    private val pill = TextureRegion(texture, 10 * CELL_W, 0, 2 * CELL_W, CELL_H)
    private val question = TextureRegion(texture, 12 * CELL_W, 0, CELL_W, CELL_H)
    private val key = TextureRegion(texture, 1280, 0, CELL_H, CELL_H)
    private val circle = TextureRegion(texture, 1408, 0, CELL_H, CELL_H)
    private val spin = TextureRegion(texture, 1536, 0, CELL_H, CELL_H)
    private val sprites = SpriteBatch(200)
    private val point = Vector3()

    fun resize(width: Int, height: Int) {
        sprites.projectionMatrix.setToOrtho2D(0f, 0f, width.toFloat(), height.toFloat())
    }

    fun begin() = sprites.begin()
    fun end() = sprites.end()

    fun drawSeats(camera: Camera, bus: Bus, x: Float, z: Float, unit: Float) {
        camera.project(point.set(x, 0f, z))
        val h = unit * 1.75f
        val w = unit * 3.1f
        sprites.setColor(bus.color.r * 0.72f, bus.color.g * 0.72f, bus.color.b * 0.72f, 1f)
        sprites.draw(pill, point.x - w / 2, point.y - h / 2, w, h)
        sprites.setColor(1f, 1f, 1f, 1f)
        drawNumber(bus.seatsLeft, h * 0.72f)
    }

    fun drawQuestion(camera: Camera, x: Float, y: Float, z: Float, unit: Float) {
        val size = drawCircle(camera, x, y, z, unit, 0.17f, 0.20f, 0.31f)
        val h = size * 0.86f
        val w = h * CELL_W / CELL_H
        sprites.draw(question, point.x - w / 2, point.y - h / 2, w, h)
    }

    fun drawKey(camera: Camera, x: Float, y: Float, z: Float, unit: Float) {
        val size = drawCircle(camera, x, y, z, unit, 0.90f, 0.22f, 0.20f) * 0.8f
        sprites.draw(key, point.x - size / 2, point.y - size / 2, size, size)
    }

    /** Hai mũi tên quay vòng của xe đổi hướng. */
    fun drawSpin(camera: Camera, x: Float, y: Float, z: Float, unit: Float) {
        val size = drawCircle(camera, x, y, z, unit * 1.12f, 0.12f, 0.45f, 0.95f) * 0.8f
        sprites.draw(spin, point.x - size / 2, point.y - size / 2, size, size)
    }

    /** Số đếm ngược của rào hoặc băng. */
    fun drawCountdown(camera: Camera, x: Float, y: Float, z: Float, unit: Float, value: Int, isIce: Boolean) {
        val size = if (isIce) drawCircle(camera, x, y, z, unit, 0.12f, 0.50f, 0.85f)
        else drawCircle(camera, x, y, z, unit, 0.20f, 0.21f, 0.29f)
        drawNumber(value, size * 0.66f)
    }

    private fun drawCircle(camera: Camera, x: Float, y: Float, z: Float, unit: Float, r: Float, g: Float, b: Float): Float {
        camera.project(point.set(x, y, z))
        val size = unit * CIRCLE_SIZE
        val border = size * 1.16f
        sprites.draw(circle, point.x - border / 2, point.y - border / 2, border, border)
        sprites.setColor(r, g, b, 1f)
        sprites.draw(circle, point.x - size / 2, point.y - size / 2, size, size)
        sprites.setColor(1f, 1f, 1f, 1f)
        return size
    }

    /** Vẽ số có tâm ở [point]. */
    private fun drawNumber(value: Int, dh: Float) {
        val dw = dh * CELL_W / CELL_H
        val step = dw * 0.92f
        val tens = value / 10
        val start = point.x - (if (tens > 0) step else 0f) / 2 - dw / 2
        if (tens > 0) sprites.draw(digits[tens], start, point.y - dh / 2, dw, dh)
        sprites.draw(digits[value % 10], if (tens > 0) start + step else start, point.y - dh / 2, dw, dh)
    }

    override fun dispose() {
        sprites.dispose()
        texture.dispose()
    }

    private companion object {
        const val CELL_W = 96
        const val CELL_H = 128
        const val CIRCLE_SIZE = 1.75f
    }
}
