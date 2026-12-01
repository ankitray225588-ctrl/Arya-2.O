package com.example

import com.example.data.model.BoardType
import com.example.data.model.QuestionType
import com.example.data.model.StudyLanguage
import com.example.data.model.SubscriptionTier
import com.example.data.model.UserRole
import com.example.data.repository.SampleCurriculumProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `sample curriculum covers classes 1 to 12 in English and Hindi`() {
        val bundle = SampleCurriculumProvider.buildBundle()
        for (cls in 1..12) {
            assertTrue("Missing subjects for class $cls", bundle.subjects.any { it.classNumber == cls })
            assertTrue("Missing English notes for class $cls", bundle.notes.any { it.classNumber == cls && it.language == "English" })
            assertTrue("Missing Hindi notes for class $cls", bundle.notes.any { it.classNumber == cls && it.language == "Hindi" })
            assertTrue("Missing mock test for class $cls", bundle.mockTests.any { it.classNumber == cls })
        }
        assertTrue(bundle.questions.any { it.questionType == QuestionType.MCQ.wireValue })
        assertTrue(bundle.questions.any { it.questionType == QuestionType.SHORT.wireValue })
        assertTrue(bundle.questions.any { it.questionType == QuestionType.LONG.wireValue })
        assertTrue(bundle.mockTestQuestions.isNotEmpty())
    }

    @Test
    fun `enum parsing maps board language tier and role safely`() {
        assertEquals(BoardType.BIHAR_BOARD, BoardType.fromString("Bihar Board"))
        assertEquals(BoardType.CBSE, BoardType.fromString("unknown"))
        assertEquals(StudyLanguage.HINDI, StudyLanguage.fromString("Hindi"))
        assertEquals(SubscriptionTier.PREMIUM, SubscriptionTier.fromString("premium"))
        assertEquals(UserRole.ADMIN, UserRole.fromString("admin"))
    }
}
