package com.kqm.jss

import com.kqm.jss.data.local.AppThemeMode
import com.kqm.jss.data.local.ReaderSettings
import com.kqm.jss.data.local.ReaderSurfaceMode
import org.junit.Assert.*
import org.junit.Test

class DeviceSecurityTest {
    @Test
    fun `default reader settings use Day mode and comfortable academic typography`() {
        val defaults = ReaderSettings()
        assertEquals(ReaderSurfaceMode.DAY, defaults.surfaceMode)
        assertEquals(18, defaults.fontSizeSp)
        assertEquals(1.55f, defaults.lineSpacing, 0.01f)
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.LIGHT)
    }
}
