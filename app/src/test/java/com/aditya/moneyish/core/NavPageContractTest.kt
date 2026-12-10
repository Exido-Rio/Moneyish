package com.aditya.moneyish.core

import com.aditya.moneyish.core.design.components.NAV_PAGE_CALENDAR
import com.aditya.moneyish.core.design.components.NAV_PAGE_CONTROL
import com.aditya.moneyish.core.design.components.NAV_PAGE_COUNT
import com.aditya.moneyish.core.design.components.NAV_PAGE_HOME
import com.aditya.moneyish.core.design.components.NAV_PAGE_INSIGHTS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavPageContractTest {

    @Test
    fun navPageIndices_matchFourTabOrderWithHomeFirst() {
        assertEquals(0, NAV_PAGE_HOME)
        assertEquals(1, NAV_PAGE_CONTROL)
        assertEquals(2, NAV_PAGE_CALENDAR)
        assertEquals(3, NAV_PAGE_INSIGHTS)
        assertEquals(4, NAV_PAGE_COUNT)

        val pages = listOf(NAV_PAGE_HOME, NAV_PAGE_CONTROL, NAV_PAGE_CALENDAR, NAV_PAGE_INSIGHTS)
        assertEquals(NAV_PAGE_COUNT, pages.distinct().size)
        assertTrue(pages.all { it in 0 until NAV_PAGE_COUNT })
    }
}
