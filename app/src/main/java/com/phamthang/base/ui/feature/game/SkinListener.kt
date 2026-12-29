package com.phamthang.base.ui.feature.game

import com.phamthang.base.domain.game.BusSkin

/**
 * Các callback của skin, chạy trên main thread. Màn hình chứa [SkinDialog] cài đặt interface này
 * để tự quyết định cách mở khóa.
 */
interface SkinListener {
    /** Chạm vào một skin trong danh sách, kể cả skin còn khóa. Danh sách không tự làm gì thêm. */
    fun onSkinClick(item: SkinItem)

    /** Skin vừa được mở khóa xong. */
    fun onSkinUnlocked(skin: BusSkin) = Unit

    /** Xe trong sân chơi vừa đổi sang [skin]. */
    fun onSkinSelected(skin: BusSkin) = Unit
}
