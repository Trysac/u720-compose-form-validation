package io.github.trysac.compose_form_validation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FormDefinitionTest {
    @Test
    fun `form with email field creates definition with rules`() {
        // Acceptance: form { field("email") { required(); email() } }
        val definition =
            form {
                field("email") {
                    required()
                    email()
                }
            }
        assertEquals(listOf("email"), definition.fieldNames)
        val fieldSpec = definition.field("email")
        assertEquals(2, fieldSpec.rules.size)
        assertTrue(fieldSpec.rules[0] is RequiredRule)
        assertTrue(fieldSpec.rules[1] is EmailRule)
    }

    @Test
    fun `duplicate field name throws IllegalArgumentException`() {
        assertThrows(IllegalArgumentException::class.java) {
            form {
                field("email") {}
                field("email") {}
            }
        }
    }

    @Test
    fun `blank field name throws IllegalArgumentException`() {
        assertThrows(IllegalArgumentException::class.java) {
            form {
                field("   ") {}
            }
        }
    }
}
