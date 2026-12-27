package io.github.trysac.compose_form_validation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FormStateTest {
    private val definition =
        form {
            field("email") {
                required()
                email()
            }
            field("password") {
                required()
                minLength(8)
            }
            field("confirm") {
                matches("password")
            }
        }

    @Test
    fun `initial state has empty values and sync errors computed`() {
        val state = FormState.initial(definition)
        assertEquals(mapOf("email" to "", "password" to "", "confirm" to ""), state.values)
        assertEquals(
            listOf(RuleResult("required")),
            state.syncErrors["email"],
        )
    }

    @Test
    fun `onChange returns new state with updated value and recomputed sync errors`() {
        val initialState = FormState.initial(definition)
        val newState = initialState.onChange("email", "test@example.com")
        assertTrue(initialState !== newState)
        assertEquals("test@example.com", newState.values["email"])
        assertTrue(newState.syncErrors["email"]!!.isEmpty())
    }

    @Test
    fun `onBlur marks field as touched`() {
        val initialState = FormState.initial(definition)
        val newState = initialState.onBlur("email")
        assertTrue("email" in newState.touched)
    }

    @Test
    fun `no error is visible before the first blur`() {
        val state = FormState.initial(definition)
        assertTrue(state.visibleErrors("email").isEmpty())
    }

    @Test
    fun `error becomes visible after blur`() {
        val initialState = FormState.initial(definition)
        val blurredState = initialState.onBlur("email")
        val errors = blurredState.visibleErrors("email")
        assertTrue(errors.isNotEmpty())
        assertTrue(errors.any { it.messageKey == "required" })
    }

    @Test
    fun `error becomes visible after submit`() {
        val state = FormState.initial(definition).markSubmitted()
        assertTrue(state.submitted)
        assertTrue(state.visibleErrors("email").isNotEmpty())
    }

    @Test
    fun `onSubmit returns Valid when no errors`() {
        val state =
            FormState
                .initial(definition)
                .onChange("email", "a@b.com")
                .onChange("password", "12345678")
                .onChange("confirm", "12345678")
        val result = state.onSubmit()
        assertTrue(result is SubmitResult.Valid)
        assertEquals("a@b.com", (result as SubmitResult.Valid).values["email"])
    }

    @Test
    fun `submit reports the first invalid field in order`() {
        val state =
            FormState
                .initial(definition)
                .onChange("email", "invalid")
                .onChange("password", "123")
        val result = state.onSubmit()
        assertTrue(result is SubmitResult.Invalid)
        assertEquals("email", (result as SubmitResult.Invalid).firstInvalidField)
    }

    @Test
    fun `minLength counts code points`() {
        val def =
            form {
                field("emoji") {
                    minLength(2)
                }
            }
        val state = FormState.initial(def)
        val validState = state.onChange("emoji", "👍🏽") // two code points
        assertTrue(validState.syncErrors["emoji"]!!.isEmpty())
        val invalidState = state.onChange("emoji", "👍") // one code point
        assertTrue(invalidState.syncErrors["emoji"]!!.isNotEmpty())
        assertTrue(invalidState.syncErrors["emoji"]!!.any { it.messageKey == "min_length" && it.params["min"] == "2" })
    }

    @Test
    fun `minLength rule returns message key with parameters`() {
        val def =
            form {
                field("password") {
                    minLength(8)
                }
            }
        val state = FormState.initial(def).onChange("password", "short")
        val error = state.syncErrors["password"]!!.single()
        assertEquals("min_length", error.messageKey)
        assertEquals(mapOf("min" to "8"), error.params)
        assertEquals("RuleResult(messageKey=min_length, params={min=8})", error.toString())
    }

    @Test
    fun `matches rule validates dependent field when source changes`() {
        val def =
            form {
                field("password") {}
                field("confirm") {
                    matches("password")
                }
            }
        val state =
            FormState
                .initial(def)
                .onChange("password", "abc")
                .onChange("confirm", "abc")
        assertTrue(state.syncErrors["confirm"]!!.isEmpty())
        val changedState = state.onChange("password", "xyz")
        assertTrue(changedState.syncErrors["confirm"]!!.isNotEmpty())
        assertTrue(changedState.syncErrors["confirm"]!!.any { it.messageKey == "matches" })
    }
}
