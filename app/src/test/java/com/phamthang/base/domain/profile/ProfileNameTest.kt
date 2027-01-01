package com.phamthang.base.domain.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileNameTest {

    @Test
    fun `chi nhan chu cai khong dau va chu so`() {
        listOf("Mia21", "a", "Z", "0", "AZaz09").forEach { assertTrue(it, ProfileName.isValid(it)) }
        listOf("Mia!21", "Mia 21", "Mía", "Mia_21", "Mia😀", "Đạt", "٣").forEach {
            assertFalse(it, ProfileName.isValid(it))
            assertTrue(it, ProfileName.hasIllegalCharacter(it))
        }
    }

    @Test
    fun `ten dai tu 1 toi 12 ky tu`() {
        assertTrue(ProfileName.isValid("a".repeat(12)))
        assertFalse(ProfileName.isValid("a".repeat(13)))
        // Ô trống không tính là sai ký tự nên không hiện dòng báo lỗi
        assertFalse(ProfileName.isValid(""))
        assertFalse(ProfileName.hasIllegalCharacter(""))
    }

    @Test
    fun `moi loai co 8 mon, 5 mon dau mien phi`() {
        assertEquals(List(5) { true } + List(3) { false }, Avatar.entries.map { it.isFree })
        assertEquals(List(5) { true } + List(3) { false }, Badge.entries.map { it.isFree })
    }
}
