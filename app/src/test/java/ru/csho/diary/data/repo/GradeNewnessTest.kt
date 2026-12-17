package ru.csho.diary.data.repo

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Правила, по которым оценка считается «новой» для уведомления и бейджа.
 *
 * IS_NEW портала намеренно не участвует: он мог висеть днями и вызывал
 * уведомления о давно выставленных оценках.
 */
class GradeNewnessTest {

    @Test
    fun `baseline load is never new`() {
        assertFalse(
            GradeNewness.isNew(
                baseline = true,
                hasPrevious = false,
                previousIsDeleted = false,
                previousIsNew = false,
                corrected = false,
                recent = true,
            ),
        )
    }

    @Test
    fun `first appearance within window is new`() {
        assertTrue(
            GradeNewness.isNew(
                baseline = false,
                hasPrevious = false,
                previousIsDeleted = false,
                previousIsNew = false,
                corrected = false,
                recent = true,
            ),
        )
    }

    @Test
    fun `first appearance older than window is not new`() {
        assertFalse(
            GradeNewness.isNew(
                baseline = false,
                hasPrevious = false,
                previousIsDeleted = false,
                previousIsNew = false,
                corrected = false,
                recent = false,
            ),
        )
    }

    @Test
    fun `known grade keeps its flag and is not re-announced`() {
        assertFalse(
            GradeNewness.isNew(
                baseline = false,
                hasPrevious = true,
                previousIsDeleted = false,
                previousIsNew = false,
                corrected = false,
                recent = true,
            ),
        )
        assertTrue(
            GradeNewness.isNew(
                baseline = false,
                hasPrevious = true,
                previousIsDeleted = false,
                previousIsNew = true,
                corrected = false,
                recent = true,
            ),
        )
    }

    @Test
    fun `restored grade is announced only while fresh`() {
        assertTrue(
            GradeNewness.isNew(
                baseline = false,
                hasPrevious = true,
                previousIsDeleted = true,
                previousIsNew = false,
                corrected = false,
                recent = true,
            ),
        )
        assertFalse(
            GradeNewness.isNew(
                baseline = false,
                hasPrevious = true,
                previousIsDeleted = true,
                previousIsNew = false,
                corrected = false,
                recent = false,
            ),
        )
    }

    @Test
    fun `correction is fresh or was already unseen`() {
        assertTrue(
            GradeNewness.isNew(
                baseline = false,
                hasPrevious = true,
                previousIsDeleted = false,
                previousIsNew = false,
                corrected = true,
                recent = true,
            ),
        )
        assertFalse(
            GradeNewness.isNew(
                baseline = false,
                hasPrevious = true,
                previousIsDeleted = false,
                previousIsNew = false,
                corrected = true,
                recent = false,
            ),
        )
        assertTrue(
            GradeNewness.isNew(
                baseline = false,
                hasPrevious = true,
                previousIsDeleted = false,
                previousIsNew = true,
                corrected = true,
                recent = false,
            ),
        )
    }
}
