package com.example.system

import kotlin.math.abs

/**
 * Lightweight, safe recursive-descent arithmetic evaluator for Quick Search instant math.
 * Supports +, -, *, /, parentheses, and decimal numbers.
 */
object QuickMathEvaluator {

  fun evaluateFormatted(input: String): String? {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return null
    // Must contain at least one operator so plain numbers don't trigger math cards
    if (!trimmed.any { it == '+' || it == '-' || it == '*' || it == '/' }) return null
    if (!trimmed.all { it.isDigit() || it in "+-*/(). " }) return null

    val result = runCatching { Parser(trimmed).parse() }.getOrNull() ?: return null
    if (result.isNaN() || result.isInfinite()) return null

    val asLong = result.toLong()
    return if (abs(result - asLong.toDouble()) < 1e-9) {
      asLong.toString()
    } else {
      "%.4f".format(result).trimEnd('0').trimEnd('.')
    }
  }

  private class Parser(private val expr: String) {
    private var pos = 0

    fun parse(): Double {
      val value = parseExpression()
      skipWhitespace()
      if (pos != expr.length) error("Unexpected trailing characters")
      return value
    }

    private fun parseExpression(): Double {
      var value = parseTerm()
      while (true) {
        skipWhitespace()
        when (peek()) {
          '+' -> { pos++; value += parseTerm() }
          '-' -> { pos++; value -= parseTerm() }
          else -> return value
        }
      }
    }

    private fun parseTerm(): Double {
      var value = parseFactor()
      while (true) {
        skipWhitespace()
        when (peek()) {
          '*' -> { pos++; value *= parseFactor() }
          '/' -> {
            pos++
            val denom = parseFactor()
            if (denom == 0.0) error("Division by zero")
            value /= denom
          }
          else -> return value
        }
      }
    }

    private fun parseFactor(): Double {
      skipWhitespace()
      return when (peek()) {
        '+' -> { pos++; parseFactor() }
        '-' -> { pos++; -parseFactor() }
        '(' -> {
          pos++
          val inner = parseExpression()
          skipWhitespace()
          if (peek() != ')') error("Missing closing parenthesis")
          pos++
          inner
        }
        else -> parseNumber()
      }
    }

    private fun parseNumber(): Double {
      val start = pos
      while (pos < expr.length && (expr[pos].isDigit() || expr[pos] == '.')) {
        pos++
      }
      if (start == pos) error("Expected number")
      return expr.substring(start, pos).toDouble()
    }

    private fun skipWhitespace() {
      while (pos < expr.length && expr[pos] == ' ') pos++
    }

    private fun peek(): Char? = if (pos < expr.length) expr[pos] else null
  }
}
