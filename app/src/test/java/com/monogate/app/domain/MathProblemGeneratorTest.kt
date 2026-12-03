package com.monogate.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MathProblemGeneratorTest {

    @Test
    fun `all five difficulties and operations generate valid positive problems`() {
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
                    assertTrue(
                        "Answer must be positive for keypad entry ($difficulty / $operation)",
                        problem.answer > 0
                    )
                    assertTrue(problem.expression.isNotBlank())
                    assertEquals(problem.answer, evaluateExpression(problem.expression))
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
    fun `isCorrect and shouldAutoReject support instant answer recognition`() {
        val problem = MathProblem(expression = "12 × 4", operation = MathOperation.MULTIPLY, answer = 48)
        assertTrue(problem.isCorrect("48"))
        assertTrue(problem.isCorrect(" 48 "))
        assertTrue(problem.isCorrect("048"))
        assertFalse(problem.isCorrect("4"))
        assertFalse(problem.isCorrect("47"))
        assertFalse(problem.isCorrect(""))
        assertFalse(problem.isCorrect("abc"))

        // Partial input should not auto-reject yet
        assertFalse(problem.shouldAutoReject(""))
        assertFalse(problem.shouldAutoReject("4"))
        assertFalse(problem.shouldAutoReject("04"))
        // Correct input never auto-rejects
        assertFalse(problem.shouldAutoReject("48"))
        // Wrong input at full expected digit count auto-rejects immediately
        assertTrue(problem.shouldAutoReject("47"))
        assertTrue(problem.shouldAutoReject("99"))
        assertTrue(problem.shouldAutoReject("047"))
    }

    @Test
    fun `resolveTimeoutSeconds honors auto, custom, and off settings`() {
        assertEquals(12, MathProblemGenerator.resolveTimeoutSeconds(MathDifficulty.LIGHT, 0))
        assertEquals(18, MathProblemGenerator.resolveTimeoutSeconds(MathDifficulty.SIMPLE, 0))
        assertEquals(25, MathProblemGenerator.resolveTimeoutSeconds(MathDifficulty.FOCUS, 0))
        assertEquals(35, MathProblemGenerator.resolveTimeoutSeconds(MathDifficulty.HARD, 0))
        assertEquals(45, MathProblemGenerator.resolveTimeoutSeconds(MathDifficulty.EXTREME, 0))

        assertEquals(20, MathProblemGenerator.resolveTimeoutSeconds(MathDifficulty.EXTREME, 20))
        assertNull(MathProblemGenerator.resolveTimeoutSeconds(MathDifficulty.SIMPLE, -1))
    }

    private fun evaluateExpression(expr: String): Int {
        val clean = expr.trim()
        if (clean.startsWith("(") && clean.contains(") ÷ ")) {
            val inner = clean.substringAfter("(").substringBefore(")")
            val divisor = clean.substringAfter(") ÷ ").trim().toInt()
            val (a, b) = inner.split(" + ").map { it.trim().toInt() }
            return (a + b) / divisor
        }
        val tokens = clean.split(" ")
        if (tokens.size == 3) {
            val left = tokens[0].toInt()
            val op = tokens[1]
            val right = tokens[2].toInt()
            return when (op) {
                "+" -> left + right
                "−" -> left - right
                "×" -> left * right
                "÷" -> left / right
                else -> error("Unknown op $op")
            }
        }
        if (tokens.size == 5) {
            val a = tokens[0].toInt()
            val op1 = tokens[1]
            val b = tokens[2].toInt()
            val op2 = tokens[3]
            val c = tokens[4].toInt()
            val first = when (op1) {
                "×" -> a * b
                "÷" -> a / b
                else -> error("Unexpected op1 $op1")
            }
            return when (op2) {
                "+" -> first + c
                "−" -> first - c
                "×" -> first * c
                else -> error("Unexpected op2 $op2")
            }
        }
        error("Unsupported expression: $expr")
    }
}
