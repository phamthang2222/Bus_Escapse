package com.phamthang.base.engine.model.design

import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.domain.skin.BusSkin
import com.phamthang.base.engine.model.Exhaust
import com.phamthang.base.engine.model.design.skins.BulletTrain
import com.phamthang.base.engine.model.design.skins.CargoTruck
import com.phamthang.base.engine.model.design.skins.CatModels
import com.phamthang.base.engine.model.design.skins.CityBus
import com.phamthang.base.engine.model.design.skins.FarmTractor
import com.phamthang.base.engine.model.design.skins.FireRescue
import com.phamthang.base.engine.model.design.skins.FormulaSprint
import com.phamthang.base.engine.model.design.skins.LiveryBus
import com.phamthang.base.engine.model.design.skins.OrbitRocket
import com.phamthang.base.engine.model.design.skins.SteamEngine
import com.phamthang.base.engine.model.design.skins.Triceratops
import com.phamthang.base.engine.render.MeshBuilder
import com.phamthang.base.engine.render.RoofArt
import kotlin.math.min

/**
 * Một skin vẽ sẵn trong Figma, có đủ bốn cỡ xe. Khối 3D dựng theo các hình chiếu, còn chi tiết và mũi tên lấy từ
 * hình nhìn từ trên dán lên, xem [RoofArt]. Ảnh dán nằm ở assets/game/skins/[folder].
 */
internal abstract class DesignSkin(private val folder: String) {

    /** Miệng ống xả của Truck. */
    open val exhaust = Exhaust(across = 2.3f, forward = -5.9f, height = 1.2f)

    abstract fun shape(size: BusSize): DesignShape

    protected abstract fun build(mesh: MeshBuilder, size: BusSize)

    /** Độ cao chỗ đặt các dấu như chìa khóa hay dấu hỏi. */
    abstract fun roofHeight(size: BusSize): Float

    /** Khoảng cách từ đuôi xe tới các dấu, đủ xa mũi tên để không che nó. */
    abstract fun markFromTail(size: BusSize): Float

    fun model(size: BusSize): MeshBuilder = MeshBuilder().also { build(it, size) }

    fun artFile(size: BusSize) = "game/skins/$folder/${size.name.lowercase()}.png"

    fun art(size: BusSize): RoofArt {
        val shape = shape(size)
        return RoofArt(artFile(size), shape.z(shape.artLength), shape.z(0f), shape.artWidth * shape.unit)
    }

    companion object {
        /** Null khi [skin] không phải skin vẽ trong Figma. */
        fun of(skin: BusSkin): DesignSkin? = when (skin) {
            BusSkin.CAT -> CatModels
            BusSkin.CHERRY_BLOOM -> LiveryBus.CherryBloom
            BusSkin.ROYAL_EXPRESS -> LiveryBus.RoyalExpress
            BusSkin.TRICERATOPS -> Triceratops
            BusSkin.FORMULA_SPRINT -> FormulaSprint
            BusSkin.ORBIT_ROCKET -> OrbitRocket
            BusSkin.STEAM_ENGINE -> SteamEngine
            BusSkin.FIRE_RESCUE -> FireRescue
            BusSkin.BULLET_TRAIN -> BulletTrain
            BusSkin.FARM_TRACTOR -> FarmTractor
            BusSkin.CARGO_TRUCK -> CargoTruck
            BusSkin.CITY_BUS -> CityBus
            else -> null
        }
    }
}

/**
 * Skin vẽ theo khung chung, xem [DesignShape.standard]. [roof] là độ cao mặt nóc chỗ đặt dấu, [arrowTails] là chỗ
 * mũi tên bắt đầu của xe 4, 6, 10, 30 chỗ; đều tính bằng px, chỗ bắt đầu tính từ mép khung phía đuôi.
 */
internal abstract class StandardSkin(folder: String, private val roof: Float, private vararg val arrowTails: Float) :
    DesignSkin(folder) {

    override fun shape(size: BusSize) = DesignShape.standard(size)

    override fun roofHeight(size: BusSize) = roof * shape(size).unit

    override fun markFromTail(size: BusSize): Float {
        val shape = shape(size)
        val arrow = size.length / 2 - shape.z(shape.tail(arrowTails[size.ordinal]))
        return min(MARK_FROM_TAIL, arrow - MARK_RADIUS).coerceAtLeast(CLOSEST_MARK)
    }

    private companion object {
        const val MARK_FROM_TAIL = 1.05f
        const val MARK_RADIUS = 0.75f

        /** Dấu không được ra xa quá đuôi xe, nếu không sẽ đè lên xe phía sau. */
        const val CLOSEST_MARK = -0.2f
    }
}
