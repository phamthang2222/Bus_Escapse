package com.phamthang.base.domain.profile

/** Luật đặt tên: 1 tới [MAX_LENGTH] ký tự, chỉ gồm chữ cái không dấu và chữ số. */
object ProfileName {
    const val MAX_LENGTH = 12

    fun isValid(name: String): Boolean = name.length in 1..MAX_LENGTH && !hasIllegalCharacter(name)

    fun hasIllegalCharacter(name: String): Boolean = name.any { it !in 'A'..'Z' && it !in 'a'..'z' && it !in '0'..'9' }
}
