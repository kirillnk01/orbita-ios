package ru.csho.diary.core

import org.junit.Assert.assertEquals
import org.junit.Test

class AppIconManagerTest {
    @Test
    fun `default light icon picks light alias`() {
        assertEquals("LauncherLight", AppIconManager.resolve(iconDark = false))
    }

    @Test
    fun `manual dark icon picks dark alias`() {
        assertEquals("LauncherDark", AppIconManager.resolve(iconDark = true))
    }

    @Test
    fun `manifest has only light and dark aliases`() {
        val aliases = AppIconManager.allAliasNames()
        assertEquals(listOf("LauncherLight", "LauncherDark"), aliases)
    }
}
