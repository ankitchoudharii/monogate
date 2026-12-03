package com.monogate.app.domain

import kotlin.random.Random

enum class MathOperation(val symbol: String, val label: String) {
    ADD("+", "Addition"),
    SUBTRACT("−", "Subtraction"),
    MULTIPLY("×", "Multiplication"),
    DIVIDE("÷", "Division")
}

enum class MathDifficulty(val label: String, val description: String) {
    LIGHT("Light", "Single-digit warm-up"),
    SIMPLE("Simple", "2-digit mental math"),
    FOCUS("Focus", "Deeper arithmetic")
}

data class MathProblem(
    val left: Int,
    val right: Int,
    val operation: MathOperation,
    val answer: Int
) {
    val expression: String
        get() = "$left ${operation.symbol} $right"

    fun isCorrect(input: String): Boolean {
        val parsed = input.trim().toIntOrNull() ?: return false
        return parsed == answer
    }
}

object MathProblemGenerator {

    fun generate(
        difficulty: MathDifficulty = MathDifficulty.SIMPLE,
        allowedOperations: Set<MathOperation> = MathOperation.entries.toSet(),
        random: Random = Random.Default
    ): MathProblem {
        val pool = if (allowedOperations.isEmpty()) {
            MathOperation.entries
        } else {
            allowedOperations.toList()
        }
        val operation = pool[random.nextInt(pool.size)]
        return when (difficulty) {
            MathDifficulty.LIGHT -> generateLight(operation, random)
            MathDifficulty.SIMPLE -> generateSimple(operation, random)
            MathDifficulty.FOCUS -> generateFocus(operation, random)
        }
    }

    private fun generateLight(operation: MathOperation, random: Random): MathProblem =
        when (operation) {
            MathOperation.ADD -> {
                val a = random.nextInt(2, 21)
                val b = random.nextInt(2, 21)
                MathProblem(a, b, operation, a + b)
            }
            MathOperation.SUBTRACT -> {
                val a = random.nextInt(10, 31)
                val b = random.nextInt(2, a)
                MathProblem(a, b, operation, a - b)
            }
            MathOperation.MULTIPLY -> {
                val a = random.nextInt(2, 10)
                val b = random.nextInt(2, 10)
                MathProblem(a, b, operation, a * b)
            }
            MathOperation.DIVIDE -> {
                val divisor = random.nextInt(2, 10)
                val quotient = random.nextInt(2, 10)
                MathProblem(divisor * quotient, divisor, operation, quotient)
            }
        }

    private fun generateSimple(operation: MathOperation, random: Random): MathProblem =
        when (operation) {
            MathOperation.ADD -> {
                val a = random.nextInt(11, 50)
                val b = random.nextInt(11, 50)
                MathProblem(a, b, operation, a + b)
            }
            MathOperation.SUBTRACT -> {
                val a = random.nextInt(25, 95)
                val b = random.nextInt(10, a - 4)
                MathProblem(a, b, operation, a - b)
            }
            MathOperation.MULTIPLY -> {
                val a = random.nextInt(3, 13)
                val b = random.nextInt(3, 13)
                MathProblem(a, b, operation, a * b)
            }
            MathOperation.DIVIDE -> {
                val divisor = random.nextInt(2, 13)
                val quotient = random.nextInt(2, 13)
                MathProblem(divisor * quotient, divisor, operation, quotient)
            }
        }

    private fun generateFocus(operation: MathOperation, random: Random): MathProblem =
        when (operation) {
            MathOperation.ADD -> {
                val a = random.nextInt(28, 125)
                val b = random.nextInt(28, 125)
                MathProblem(a, b, operation, a + b)
            }
            MathOperation.SUBTRACT -> {
                val a = random.nextInt(60, 180)
                val b = random.nextInt(18, a - 12)
                MathProblem(a, b, operation, a - b)
            }
            MathOperation.MULTIPLY -> {
                val a = random.nextInt(6, 20)
                val b = random.nextInt(4, 14)
                MathProblem(a, b, operation, a * b)
            }
            MathOperation.DIVIDE -> {
                val divisor = random.nextInt(3, 13)
                val quotient = random.nextInt(4, 20)
                MathProblem(divisor * quotient, divisor, operation, quotient)
            }
        }
}
