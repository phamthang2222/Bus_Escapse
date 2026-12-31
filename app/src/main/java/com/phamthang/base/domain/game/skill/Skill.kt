package com.phamthang.base.domain.game.skill

enum class Skill {
    /** Đổi màu xe trong bãi và xe đang đậu chưa có khách; thiếu khách thì gọi thêm từ đường chờ vào băng chuyền. */
    REFRESH,

    /** Lấp đầy khách cho mọi xe đang đậu để các xe đó rời đi. */
    CLEAR,

    /** Kéo một xe đang đậu do người chơi chọn, trừ Truck, ra ô chờ ở mép phải đường, trả lại một ô bến trống. */
    TOW_TRUCK
}

/** Lý do chưa dùng được skill. */
enum class SkillError {
    GAME_ENDED,

    /** Mọi xe đều đã đủ khách đang đứng trên băng, đổi nữa cũng không khác gì. */
    NOTHING_TO_REFRESH,
    NO_DOCKED_BUS,

    /** Bến chỉ có Truck đang chờ khách mà Tow Truck không kéo được Truck. */
    ONLY_TRUCK_DOCKED,

    /** Xe được chọn là Truck, hoặc không còn đậu chờ khách ở bến. */
    BUS_NOT_TOWABLE,
    WAITING_SLOT_BUSY
}
