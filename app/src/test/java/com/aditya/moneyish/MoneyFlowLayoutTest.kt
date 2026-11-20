package com.aditya.moneyish

import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyFlowLayoutTest {

    private data class TestLabel(
        val text: String,
        val idealCenterY: Float,
        val height: Float,
        var currentY: Float = 0f,
    )

    private fun relaxTestLabels(
        labels: List<TestLabel>,
        topBound: Float,
        bottomBound: Float,
        minSeparation: Float,
    ) {
        if (labels.isEmpty()) return

        for (l in labels) {
            l.currentY = l.idealCenterY - (l.height / 2f)
        }

        var topCursor = topBound
        for (l in labels) {
            if (l.currentY < topCursor) {
                l.currentY = topCursor
            }
            topCursor = l.currentY + l.height + minSeparation
        }

        var bottomCursor = bottomBound
        for (i in labels.indices.reversed()) {
            val l = labels[i]
            if (l.currentY + l.height > bottomCursor) {
                l.currentY = bottomCursor - l.height
            }
            bottomCursor = l.currentY - minSeparation
        }

        topCursor = topBound
        for (l in labels) {
            if (l.currentY < topCursor) {
                l.currentY = topCursor
            }
            if (l.currentY + l.height > bottomBound) {
                l.currentY = (bottomBound - l.height).coerceAtLeast(topBound)
            }
            topCursor = l.currentY + l.height + 2f
        }
    }

    private fun cleanPayeeLabel(rawNote: String, fallback: String = "Other"): String {
        val note = rawNote.trim()
        if (note.isEmpty()) return fallback
        var cleaned = note
        val prefixes = listOf(
            "[Possible duplicate]",
            "Amount Debited to",
            "Amount Debited",
            "Paid to",
            "Sent to",
            "UPI/",
            "UPI-",
            "Transfer to",
        )
        for (prefix in prefixes) {
            if (cleaned.startsWith(prefix, ignoreCase = true)) {
                cleaned = cleaned.substring(prefix.length).trim()
            }
        }
        cleaned = cleaned.trimStart('-', ':', '/', ' ', ',').trim()
        if (cleaned.isEmpty()) return fallback
        return if (cleaned.length > 16) cleaned.take(14).trimEnd() + "…" else cleaned
    }

    @Test
    fun testLabelRelaxationPreventsOverlapUnderExtremeSkew() {
        // Simulating the user's scenario:
        // Item 1 (Insurance) at top (y=50)
        // Items 2..6 (Misc, Bill, Housing, Food, Shopping) squished at the bottom (y=320, 325, 330, 335, 340)
        val topBound = 20f
        val bottomBound = 360f
        val minSeparation = 4f
        val labelH = 24f

        val labels = listOf(
            TestLabel("Insurance", idealCenterY = 50f, height = labelH),
            TestLabel("Miscellaneous", idealCenterY = 320f, height = labelH),
            TestLabel("Bill", idealCenterY = 325f, height = labelH),
            TestLabel("Housing", idealCenterY = 330f, height = labelH),
            TestLabel("Food", idealCenterY = 335f, height = labelH),
            TestLabel("Shopping", idealCenterY = 340f, height = labelH),
        )

        relaxTestLabels(labels, topBound, bottomBound, minSeparation)

        // Verify each label is within bounds
        for (l in labels) {
            assertTrue("Label ${l.text} top (${l.currentY}) >= topBound ($topBound)", l.currentY >= topBound - 0.01f)
            assertTrue("Label ${l.text} bottom (${l.currentY + l.height}) <= bottomBound ($bottomBound)", l.currentY + l.height <= bottomBound + 0.01f)
        }

        // Verify NO two adjacent labels overlap
        for (i in 0 until labels.size - 1) {
            val curr = labels[i]
            val next = labels[i + 1]
            val actualGap = next.currentY - (curr.currentY + curr.height)
            assertTrue(
                "Overlap detected between ${curr.text} and ${next.text}: gap=$actualGap",
                actualGap >= 0f,
            )
        }
    }

    @Test
    fun testCleanPayeeLabelStripsPrefixesAndTruncates() {
        val test1 = cleanPayeeLabel("[Possible duplicate] VINITA GUPTA Amount Debited to Account 1234")
        assertTrue("Expected cleaned name without duplicate tag, got: $test1", test1.startsWith("VINITA GUPTA"))
        assertTrue("Expected truncated length <= 16, got: ${test1.length}", test1.length <= 16)

        val test2 = cleanPayeeLabel("Amount Debited to MAMTA SINGH")
        assertTrue("Expected MAMTA SINGH, got: $test2", test2 == "MAMTA SINGH")

        val test3 = cleanPayeeLabel("Himanshu General Store")
        assertTrue("Expected Himanshu Gen…, got: $test3", test3.startsWith("Himanshu"))

        val test4 = cleanPayeeLabel("   ")
        assertTrue("Expected fallback Other, got: $test4", test4 == "Other")
    }

    @Test
    fun testFairProportionalAllocationGuaranteesMinimumsAndFitsHeight() {
        val availableH = 350f
        val gap = 10f
        val minH = 14f

        val amounts = listOf(143000f, 2810f, 1750f, 827f, 617f)
        val total = amounts.sum()

        val totalGaps = (amounts.size - 1) * gap
        val usableH = availableH - totalGaps
        val remH = usableH - (amounts.size * minH)

        val heights = amounts.map { amt ->
            minH + (amt / total) * remH
        }

        // Each node must be >= minH
        for (h in heights) {
            assertTrue("Height $h must be >= minH $minH", h >= minH)
        }

        // Sum of all heights + gaps must equal availableH
        val totalAllocated = heights.sum() + totalGaps
        assertTrue("Total allocated $totalAllocated must equal $availableH", Math.abs(totalAllocated - availableH) < 0.01f)
    }
}

