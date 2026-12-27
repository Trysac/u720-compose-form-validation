package io.github.trysac.compose_form_validation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AccessibilityTest {
    private val definition =
        form {
            field("email") {
                label = "Email"
                required()
                email()
            }
        }

    @Test
    fun `accessibility text joins label state and error`() {
        val state =
            FormState
                .initial(definition)
                .onBlur("email")
        val text = accessibilityText(state, "email")
        assertEquals("Email:  required", text.trim())
    }

    @Test
    fun `accessibility text includes pending`() {
        val state =
            FormState
                .initial(definition)
                .onChange("email", "test@example.com")
                .copy(pending = mapOf("email" to true))
        val text = accessibilityText(state, "email")
        assertEquals("Email:  validating no error", text.trim())
    }

    @Test
    fun `accessibility text includes error parameters`() {
        val def =
            form {
                field("password") {
                    label = "Password"
                    required()
                    minLength(8)
                }
            }
        val state =
            FormState
                .initial(def)
                .onBlur("password")
                .onChange("password", "short")
        assertEquals("Password:  min_length min=8", accessibilityText(state, "password").trim())
    }
}
