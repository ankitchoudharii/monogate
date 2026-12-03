package com.monogate.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MathProblemGeneratorTest {

    @Test
    fun `all difficulties and operations generate valid equations`() {
        val random = Random(42)
        for (difficulty in MathDifficulty.entries) {
            for (operation in MathOperation.entries) {
                repeat(100) {
                    val problem = MathProblemGenerator.generate(
                        difficulty = difficulty,
                        allowedOperations = setOf(operation),
                        random = random
                    )
                    assertEquals(operation, problem.operation)
                    when (operation) {
                        MathOperation.ADD -> assertEquals(problem.left + problem.right, problem.answer)
                        MathOperation.SUBTRACT -> {
                            assertEquals(problem.left - problem.right, problem.answer)
                            assertTrue("Subtraction answer must be non-negative", problem.answer >= 0)
                        }
                        MathOperation.MULTIPLY -> assertEquals(problem.left * problem.right, problem.answer)
                        MathOperation.DIVIDE -> {
                            assertTrue("Divisor must be positive", problem.right > 0)
                            assertEquals(0, problem.left % problem.right)
                            assertEquals(problem.left / problem.right, problem.answer)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `empty allowed operations safely falls back to default pool`() {
        val problem = MathProblemGenerator.generate(
            difficulty = MathDifficulty.SIMPLE,
            allowedOperations = emptySet(),
            random = Random(7)
        )
        assertTrue(problem.isCorrect(problem.answer.toString()))
    }

    @Test
    fun `isCorrect validates numeric input cleanly`() {
        val problem = MathProblem(left = 12, right = 4, operation = MathOperation.MULTIPLY, answer = 48)
        assertTrue(problem.isCorrect("48"))
        assertTrue(problem.isCorrect(" 48 "))
        assertTrue(problem.isCorrect("048"))
        assertFalse(problem.isCorrect("47"))
        assertFalse(problem.isCorrect(""))
        assertFalse(problem.isCorrect("abc"))
    }
}
