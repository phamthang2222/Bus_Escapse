package com.phamthang.base.engine.scene

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Camera
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.utils.Disposable
import com.phamthang.base.domain.game.bus.Bus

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

    /** Số ghế của xe mà ô lớn dành cho, vẽ trên mặt ô khi ô còn trống. */
    fun drawCapacity(camera: Camera, x: Float, z: Float, unit: Float, seats: Int) {
        camera.project(point.set(x, 0f, z))
        val h = unit * 1.9f
        val w = h * 2f
        sprites.color = CAPACITY_FILL
        sprites.draw(pill, point.x - w / 2, point.y - h / 2, w, h)
        sprites.color = CAPACITY_TEXT
        drawNumber(seats, h * 0.7f)
        sprites.color = Color.WHITE
    }

    fun drawQuestion(camera: Camera, x: Float, y: Float, z: Float, unit: Float) {
        val size = drawCircle(camera, x, y, z, unit, QUESTION_FILL)
        val h = size * 0.86f
        val w = h * CELL_W / CELL_H
        sprites.draw(question, point.x - w / 2, point.y - h / 2, w, h)
    }

    fun drawKey(camera: Camera, x: Float, y: Float, z: Float, unit: Float) {
        val size = drawCircle(camera, x, y, z, unit, KEY_FILL) * 0.8f
        sprites.draw(key, point.x - size / 2, point.y - size / 2, size, size)
    }

    /** Mũi tên quay vòng của xe đổi hướng. */
    fun drawSpin(camera: Camera, x: Float, y: Float, z: Float, unit: Float) {
        val size = drawCircle(camera, x, y, z, unit * 1.15f, SPIN_FILL, SPIN_BORDER) * 0.8f
        sprites.draw(spin, point.x - size / 2, point.y - size / 2, size, size)
    }

    /** Số đếm ngược của rào hoặc băng. */
    fun drawCountdown(camera: Camera, x: Float, y: Float, z: Float, unit: Float, value: Int, isIce: Boolean) {
        val size = if (isIce) drawCircle(camera, x, y, z, unit, ICE_FILL, ICE_BORDER)
        else drawCircle(camera, x, y, z, unit, FENCE_FILL)
        drawNumber(value, size * 0.66f)
    }

    private fun drawCircle(camera: Camera, x: Float, y: Float, z: Float, unit: Float, fill: Color, rim: Color = Color.WHITE): Float {
        camera.project(point.set(x, y, z))
        val size = unit * CIRCLE_SIZE
        val border = size * 1.16f
        sprites.color = rim
        sprites.draw(circle, point.x - border / 2, point.y - border / 2, border, border)
        sprites.color = fill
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
        val QUESTION_FILL: Color = Color.valueOf("2B334F")
        val KEY_FILL: Color = Color.valueOf("E63833")
        val FENCE_FILL: Color = Color.valueOf("33364A")
        val SPIN_FILL: Color = Color.valueOf("0E537A")
        val SPIN_BORDER: Color = Color.valueOf("FFCE50")
        val ICE_FILL: Color = Color.valueOf("04618E")
        val ICE_BORDER: Color = Color.valueOf("E4FFFF")
        val CAPACITY_FILL: Color = Color.valueOf("FFCF5C")
        val CAPACITY_TEXT: Color = Color.valueOf("102D43")
    }
}
