package com.phamthang.base.engine.render

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.graphics.glutils.ShaderProgram
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.utils.Disposable

/**
 * Một mô hình được vẽ nhiều bản cùng lúc. Mỗi bản có vị trí, hướng, màu riêng gửi qua uniform,
 * nên hàng trăm khách chỉ tốn vài lệnh vẽ và chạy được trên OpenGL ES 2.
 */
internal class Batch(builder: MeshBuilder, private val copies: Int, private val art: RoofArt? = null) : Disposable {
    val mesh: Mesh = builder.build(copies)
    private val indicesPerCopy = mesh.numIndices / copies
    private var data = FloatArray(copies * FLOATS)
    var size = 0
        private set

    init {
        require(copies <= MAX_COPIES)
    }

    fun clear() {
        size = 0
    }

    fun add(
        x: Float, y: Float, z: Float, angleRad: Float, r: Float, g: Float, b: Float,
        scale: Float = 1f, roll: Float = 0f, squash: Float = 1f, phase: Float = 0f, swing: Float = 0f
    ) {
        if ((size + 1) * FLOATS > data.size) data = data.copyOf(data.size * 2)
        var i = size * FLOATS
        data[i++] = x; data[i++] = y; data[i++] = z; data[i++] = angleRad
        data[i++] = r; data[i++] = g; data[i++] = b; data[i++] = scale
        data[i++] = roll; data[i++] = squash; data[i++] = phase; data[i] = swing
        size++
    }

    fun draw(shader: ShaderProgram) {
        shader.setUniformf("u_hasArt", if (art == null) 0f else 1f)
        art?.bind(shader)
        var first = 0
        while (first < size) {
            val n = minOf(copies, size - first)
            shader.setUniform4fv("u_inst", data, first * FLOATS, n * FLOATS)
            mesh.render(shader, GL20.GL_TRIANGLES, 0, n * indicesPerCopy)
            first += n
        }
    }

    override fun dispose() {
        mesh.dispose()
        art?.dispose()
    }

    companion object {
        const val FLOATS = 12

        /** 3 vec4 mỗi bản; OpenGL ES 2 chỉ bảo đảm 128 vec4 cho vertex shader. */
        const val MAX_COPIES = 32
    }
}

internal class ToonShader : Disposable {
    private val program = ShaderProgram(VERTEX, FRAGMENT).also {
        check(it.isCompiled) { "Lỗi shader: ${it.log}" }
    }

    fun begin(camera: Matrix4) {
        program.bind()
        program.setUniformMatrix("u_camera", camera)
    }

    /** Mặt đất: màu phẳng, vẽ đè theo thứ tự nên không bị nhấp nháy. */
    fun drawGround(batch: Batch) {
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST)
        mode(unlit = 1f)
        batch.draw(program)
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST)
    }

    /** Bóng đổ: ép mô hình xuống đất. Stencil giữ cho các bóng chồng nhau không đậm lên. */
    fun beginShadows() {
        val gl = Gdx.gl
        gl.glEnable(GL20.GL_BLEND)
        gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
        gl.glEnable(GL20.GL_STENCIL_TEST)
        gl.glStencilFunc(GL20.GL_EQUAL, 0, 0xff)
        gl.glStencilOp(GL20.GL_KEEP, GL20.GL_KEEP, GL20.GL_INCR)
        gl.glDisable(GL20.GL_DEPTH_TEST)
        mode(shadow = 1f)
    }

    fun drawShadow(batch: Batch) = batch.draw(program)

    fun endShadows() {
        Gdx.gl.glDisable(GL20.GL_STENCIL_TEST)
        Gdx.gl.glDisable(GL20.GL_BLEND)
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST)
    }

    fun drawSolid(batch: Batch, outline: Float = 0f) {
        val gl = Gdx.gl
        gl.glEnable(GL20.GL_CULL_FACE)
        gl.glCullFace(GL20.GL_BACK)
        mode()
        batch.draw(program)
        if (outline > 0f) {
            gl.glCullFace(GL20.GL_FRONT)
            mode(outline = outline)
            batch.draw(program)
        }
        gl.glDisable(GL20.GL_CULL_FACE)
    }

    /** Vật trong suốt, vẽ sau mọi vật đặc. Không ghi độ sâu để các lớp trong suốt không che nhau. */
    fun drawGlass(batch: Batch, alpha: Float) {
        val gl = Gdx.gl
        gl.glEnable(GL20.GL_BLEND)
        gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
        gl.glEnable(GL20.GL_CULL_FACE)
        gl.glCullFace(GL20.GL_BACK)
        gl.glDepthMask(false)
        mode(unlit = 1f, alpha = alpha)
        batch.draw(program)
        gl.glDepthMask(true)
        gl.glDisable(GL20.GL_CULL_FACE)
        gl.glDisable(GL20.GL_BLEND)
    }

    private fun mode(unlit: Float = 0f, shadow: Float = 0f, outline: Float = 0f, alpha: Float = 1f) {
        program.setUniformf("u_unlit", unlit)
        program.setUniformf("u_shadow", shadow)
        program.setUniformf("u_outline", outline)
        program.setUniformf("u_alpha", alpha)
    }

    override fun dispose() = program.dispose()

    private companion object {
        val VERTEX = """
            attribute vec3 a_position;
            attribute vec3 a_normal;
            attribute vec4 a_color;
            attribute float a_limb;
            attribute float a_index1;
            uniform mat4 u_camera;
            uniform vec4 u_inst[${Batch.MAX_COPIES * 3}];
            uniform float u_unlit;
            uniform float u_shadow;
            uniform float u_outline;
            uniform float u_alpha;
            varying vec4 v_color;
            varying float v_shine;
            uniform vec4 u_artPlace;
            varying vec2 v_art;
            varying vec4 v_tint;

            void main() {
                int i = int(a_index1 + 0.5) * 3;
                vec4 place = u_inst[i];
                vec4 tint = u_inst[i + 1];
                vec4 motion = u_inst[i + 2];

                vec3 p = a_position + a_normal * u_outline;
                float limb = abs(a_limb);
                float leg = 1.0 - step(1.5, limb);
                float reach = max(0.0, mix(1.35, 0.7, leg) - a_position.y);
                p.z += sign(a_limb) * mix(-1.0, 1.0, leg) * sin(motion.z) * motion.w * reach;

                p.y *= motion.y;
                p.xz *= 2.0 - motion.y;
                p *= tint.w;
                float cr = cos(motion.x);
                float sr = sin(motion.x);
                p.xy = vec2(p.x * cr - p.y * sr, p.x * sr + p.y * cr);
                float ca = cos(place.w);
                float sa = sin(place.w);
                vec3 world = vec3(p.x * ca - p.z * sa, p.y, p.x * sa + p.z * ca) + place.xyz;
                vec3 n = vec3(a_normal.x * ca - a_normal.z * sa, a_normal.y, a_normal.x * sa + a_normal.z * ca);

                vec3 base = mix(tint.rgb * a_color.rgb, a_color.rgb, step(0.5, a_color.a));
                float sun = max(0.0, dot(n, vec3(-0.36, 0.80, 0.48)));
                vec3 lit = base * (0.60 + 0.16 * n.y + 0.40 * sun);
                vec3 color = mix(lit, base, u_unlit);
                color = mix(color, base * 0.42, step(0.0001, u_outline));
                v_color = vec4(color, u_alpha);
                float glint = max(0.0, dot(n, vec3(-0.30, 0.88, 0.37)));
                v_shine = pow(glint, 24.0) * 0.28 * (1.0 - u_unlit) * (1.0 - step(0.0001, u_outline));

                if (u_shadow > 0.5) {
                    world.xz += vec2(0.42, 0.20) * max(0.0, world.y);
                    world.y = 0.0;
                    v_color = vec4(0.13, 0.12, 0.30, 0.26);
                    v_shine = 0.0;
                }
                // Hình chỉ dán lên mặt ngửa lên trời, không dán lên bóng, viền và phần giữ màu riêng
                float bare = max(step(2.5, limb), max(u_shadow, step(0.0001, u_outline)));
                v_tint = vec4(tint.rgb, smoothstep(0.30, 0.55, a_normal.y) * (1.0 - bare));
                v_art = a_position.zx * u_artPlace.xy + u_artPlace.zw;
                gl_Position = u_camera * vec4(world, 1.0);
            }
        """.trimIndent()

        // Không dùng chung uniform với VERTEX: OpenGL ES báo lỗi link khi hai bên khác độ chính xác (highp và mediump).
        val FRAGMENT = """
            #ifdef GL_ES
            precision mediump float;
            #endif
            varying vec4 v_color;
            varying float v_shine;
            varying vec2 v_art;
            varying vec4 v_tint;
            uniform sampler2D u_art;
            uniform float u_hasArt;

            void main() {
                vec3 color = v_color.rgb + v_shine;
                if (u_hasArt > 0.5) {
                    // Nửa trên của ảnh là màu cố định, nửa dưới là phần nhân với màu xe; xem RoofArt
                    vec4 fixedPart = texture2D(u_art, v_art);
                    vec4 paint = texture2D(u_art, v_art + vec2(0.0, 0.5));
                    vec3 art = fixedPart.rgb + v_tint.rgb * paint.r + v_tint.rgb * v_tint.rgb * paint.g;
                    color = mix(color, art, v_tint.a * fixedPart.a);
                }
                gl_FragColor = vec4(color, v_color.a);
            }
        """.trimIndent()
    }
}
