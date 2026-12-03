package com.monogate.app.domain

import kotlin.random.Random

enum class MathOperation(val symbol: String, val label: String) {
    ADD("+", "Addition"),
    SUBTRACT("−", "Subtraction"),
    MULTIPLY("×", "Multiplication"),
    DIVIDE("÷", "Division")
}

enum class MathDifficulty(
    val label: String,
    val description: String,
    val sampleExpression: String,
    val recommendedTimeoutSeconds: Int
) {
    LIGHT(
        label = "Light",
        description = "Single-digit warm-up",
        sampleExpression = "8 × 7",
        recommendedTimeoutSeconds = 12
    ),
    SIMPLE(
        label = "Simple",
        description = "2-digit mental math",
        sampleExpression = "24 + 17",
        recommendedTimeoutSeconds = 18
    ),
    FOCUS(
        label = "Focus",
        description = "2–3 digit arithmetic",
        sampleExpression = "84 + 67",
        recommendedTimeoutSeconds = 25
    ),
    HARD(
        label = "Hard",
        description = "Large multiplication & division",
        sampleExpression = "18 × 14",
        recommendedTimeoutSeconds = 35
    ),
    EXTREME(
        label = "Extreme",
        description = "Two-step mental math",
        sampleExpression = "14 × 6 + 27",
        recommendedTimeoutSeconds = 45
    )
}

data class MathProblem(
    val expression: String,
    val operation: MathOperation,
    val answer: Int
) {
    fun isCorrect(input: String): Boolean {
        val parsed = input.trim().toIntOrNull() ?: return false
        return parsed == answer
    }

    fun shouldAutoReject(input: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || isCorrect(trimmed)) return false
        val expectedLength = answer.toString().length
        val significant = trimmed.trimStart('0')
        return significant.length >= expectedLength || trimmed.length > expectedLength
    }
}

object MathProblemGenerator {

    fun resolveTimeoutSeconds(difficulty: MathDifficulty, configuredSeconds: Int): Int? {
        return when {
            configuredSeconds < 0 -> null
            configuredSeconds == 0 -> difficulty.recommendedTimeoutSeconds
            else -> configuredSeconds
        }
    }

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
            MathDifficulty.HARD -> generateHard(operation, random)
            MathDifficulty.EXTREME -> generateExtreme(operation, random)
        }
    }

    private fun generateLight(operation: MathOperation, random: Random): MathProblem =
        when (operation) {
            MathOperation.ADD -> {
                val a = random.nextInt(2, 16)
                val b = random.nextInt(2, 16)
                MathProblem("$a + $b", operation, a + b)
            }
            MathOperation.SUBTRACT -> {
                val a = random.nextInt(10, 26)
                val b = random.nextInt(2, a)
                MathProblem("$a − $b", operation, a - b)
            }
            MathOperation.MULTIPLY -> {
                val a = random.nextInt(2, 10)
                val b = random.nextInt(2, 10)
                MathProblem("$a × $b", operation, a * b)
            }
            MathOperation.DIVIDE -> {
                val divisor = random.nextInt(2, 10)
                val quotient = random.nextInt(2, 10)
                MathProblem("${divisor * quotient} ÷ $divisor", operation, quotient)
            }
        }

    private fun generateSimple(operation: MathOperation, random: Random): MathProblem =
        when (operation) {
            MathOperation.ADD -> {
                val a = random.nextInt(11, 50)
                val b = random.nextInt(11, 50)
                MathProblem("$a + $b", operation, a + b)
            }
            MathOperation.SUBTRACT -> {
                val a = random.nextInt(25, 95)
                val b = random.nextInt(10, a - 4)
                MathProblem("$a − $b", operation, a - b)
            }
            MathOperation.MULTIPLY -> {
                val a = random.nextInt(3, 13)
                val b = random.nextInt(3, 13)
                MathProblem("$a × $b", operation, a * b)
            }
            MathOperation.DIVIDE -> {
                val divisor = random.nextInt(2, 13)
                val quotient = random.nextInt(2, 13)
                MathProblem("${divisor * quotient} ÷ $divisor", operation, quotient)
            }
        }

    private fun generateFocus(operation: MathOperation, random: Random): MathProblem =
        when (operation) {
            MathOperation.ADD -> {
                val a = random.nextInt(28, 125)
                val b = random.nextInt(28, 125)
                MathProblem("$a + $b", operation, a + b)
            }
            MathOperation.SUBTRACT -> {
                val a = random.nextInt(60, 180)
                val b = random.nextInt(18, a - 12)
                MathProblem("$a − $b", operation, a - b)
            }
            MathOperation.MULTIPLY -> {
                val a = random.nextInt(6, 20)
                val b = random.nextInt(4, 14)
                MathProblem("$a × $b", operation, a * b)
            }
            MathOperation.DIVIDE -> {
                val divisor = random.nextInt(3, 13)
                val quotient = random.nextInt(4, 20)
                MathProblem("${divisor * quotient} ÷ $divisor", operation, quotient)
            }
        }

    private fun generateHard(operation: MathOperation, random: Random): MathProblem =
        when (operation) {
            MathOperation.ADD -> {
                val a = random.nextInt(125, 480)
                val b = random.nextInt(125, 480)
                MathProblem("$a + $b", operation, a + b)
            }
            MathOperation.SUBTRACT -> {
                val a = random.nextInt(260, 860)
                val b = random.nextInt(85, a - 45)
                MathProblem("$a − $b", operation, a - b)
            }
            MathOperation.MULTIPLY -> {
                val a = random.nextInt(12, 26)
                val b = random.nextInt(7, 19)
                MathProblem("$a × $b", operation, a * b)
            }
            MathOperation.DIVIDE -> {
                val divisor = random.nextInt(6, 19)
                val quotient = random.nextInt(12, 29)
                MathProblem("${divisor * quotient} ÷ $divisor", operation, quotient)
            }
        }

    private fun generateExtreme(operation: MathOperation, random: Random): MathProblem =
        when (operation) {
            MathOperation.ADD -> {
                val a = random.nextInt(6, 18)
                val b = random.nextInt(4, 13)
                val c = random.nextInt(15, 75)
                MathProblem("$a × $b + $c", operation, a * b + c)
            }
            MathOperation.SUBTRACT -> {
                val a = random.nextInt(8, 19)
                val b = random.nextInt(5, 13)
                val product = a * b
                val c = random.nextInt(10, (product - 8).coerceAtLeast(11))
                MathProblem("$a × $b − $c", operation, product - c)
            }
            MathOperation.MULTIPLY -> {
                val divisor = random.nextInt(3, 13)
                val quotient = random.nextInt(4, 16)
                val dividend = divisor * quotient
                val multiplier = random.nextInt(4, 13)
                MathProblem("$dividend ÷ $divisor × $multiplier", operation, quotient * multiplier)
            }
            MathOperation.DIVIDE -> {
                val divisor = random.nextInt(4, 13)
                val quotient = random.nextInt(5, 19)
                val sum = divisor * quotient
                val a = random.nextInt(12, sum - 8)
                val b = sum - a
                MathProblem("($a + $b) ÷ $divisor", operation, quotient)
            }
        }
}
