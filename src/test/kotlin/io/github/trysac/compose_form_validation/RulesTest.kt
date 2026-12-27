package io.github.trysac.compose_form_validation

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RulesTest {
    @Test
    fun `required rule`() {
        val rule = RequiredRule()
        assertFalse(rule.isValid("", emptyMap()))
        assertFalse(rule.isValid("   ", emptyMap()))
        assertTrue(rule.isValid("a", emptyMap()))
    }

    @Test
    fun `minLength rule`() {
        val rule = MinLengthRule(3)
        assertFalse(rule.isValid("ab", emptyMap()))
        assertTrue(rule.isValid("abc", emptyMap()))
        assertTrue(rule.isValid("👍🏽👍", emptyMap())) // 3 code points
    }

    @Test
    fun `maxLength rule`() {
        val rule = MaxLengthRule(2)
        assertTrue(rule.isValid("ab", emptyMap()))
        assertFalse(rule.isValid("abc", emptyMap()))
    }

    @Test
    fun `email rule`() {
        val rule = EmailRule()
        assertTrue(rule.isValid("test@example.com", emptyMap()))
        assertFalse(rule.isValid("invalid", emptyMap()))
        assertFalse(rule.isValid("test@", emptyMap()))
    }

    @Test
    fun `pattern rule`() {
        val rule = PatternRule(Regex("^[a-z]+$"))
        assertTrue(rule.isValid("abc", emptyMap()))
        assertFalse(rule.isValid("ABC", emptyMap()))
    }

    @Test
    fun `range rule`() {
        val rule = RangeRule(1, 10)
        assertTrue(rule.isValid("5", emptyMap()))
        assertFalse(rule.isValid("0", emptyMap()))
        assertFalse(rule.isValid("11", emptyMap()))
        assertFalse(rule.isValid("abc", emptyMap()))
    }

    @Test
    fun `matches rule`() {
        val rule = MatchesRule("password")
        val fieldValues = mapOf("password" to "secret")
        assertTrue(rule.isValid("secret", fieldValues))
        assertFalse(rule.isValid("other", fieldValues))
    }
}
