package com.phamthang.base.domain.game

enum class Skill {
    /** Đổi màu xe trong bãi và xe đang đậu chưa có khách; thiếu khách thì gọi thêm từ đường chờ vào vòng. */
    REFRESH,

    /** Lấp đầy khách cho mọi xe đang đậu để các xe đó rời đi. */
    CLEAR,

    /** Kéo một xe đang đậu ra ô chờ ở mép phải đường, trả lại một ô bến trống. */
    TOW_TRUCK
}

/** Lý do chưa dùng được skill. */
enum class SkillError {
    GAME_ENDED,

    /** Mọi xe đều đã đủ khách đang đứng trong vòng, đổi nữa cũng không khác gì. */
    NOTHING_TO_REFRESH,
    NO_DOCKED_BUS,
    WAITING_SLOT_BUSY
}
