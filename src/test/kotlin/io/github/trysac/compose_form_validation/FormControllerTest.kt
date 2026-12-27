package io.github.trysac.compose_form_validation

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FormControllerTest {
    private val definition =
        form {
            field("username") {
                required()
                asyncRule("username_taken") { value, _ ->
                    delay(100)
                    value != "taken"
                }
            }
            field("email") {
                required()
                email()
            }
        }

    @Test
    fun `controller exposes state flow of form state`() =
        runTest {
            val controller = FormController(definition, backgroundScope, debounceMillis = 300)
            val flow: StateFlow<FormState> = controller.state
            assertEquals(listOf("username", "email"), flow.value.fieldOrder)
        }

    @Test
    fun `async rule debounces and updates state after delay`() =
        runTest {
            val controller = FormController(definition, backgroundScope, debounceMillis = 300)
            controller.onChange("username", "valid")
            val initial = controller.state.value
            assertTrue(initial.pending["username"] == true)
            assertTrue(initial.asyncErrors["username"].isNullOrEmpty())

            advanceTimeBy(299)
            runCurrent()
            assertTrue(controller.state.value.pending["username"] == true)

            // The debounce elapses at 300 ms; the async check itself takes another 100 ms.
            advanceTimeBy(1)
            runCurrent()
            assertTrue(controller.state.value.pending["username"] == true)

            advanceTimeBy(100)
            runCurrent()
            val after = controller.state.value
            assertFalse(after.pending["username"]!!)
            assertTrue(after.asyncErrors["username"]!!.isEmpty())
        }

    @Test
    fun `field is pending while async rule is debounced`() =
        runTest {
            val controller = FormController(definition, backgroundScope, debounceMillis = 300)
            controller.onChange("username", "valid")
            // pending = true while the async check has not finished yet
            val pending = true
            assertEquals(pending, controller.state.value.pending["username"])
            advanceTimeBy(300)
            runCurrent()
            assertEquals(pending, controller.state.value.pending["username"])
            advanceTimeBy(100)
            runCurrent()
            assertEquals(false, controller.state.value.pending["username"])
        }

    @Test
    fun `old async result is dropped when new change occurs before debounce`() =
        runTest {
            val controller = FormController(definition, backgroundScope, debounceMillis = 300)
            controller.onChange("username", "taken")
            advanceTimeBy(100)
            controller.onChange("username", "valid")
            advanceTimeBy(300)
            runCurrent()
            advanceTimeBy(100)
            runCurrent()
            val state = controller.state.value
            assertFalse(state.pending["username"]!!)
            assertTrue(state.asyncErrors["username"]!!.isEmpty())
        }

    @Test
    fun `async rule exception gives check_failed and does not cancel scope`() =
        runTest {
            val def =
                form {
                    field("test") {
                        asyncRule("custom") { _, _ -> throw IllegalStateException("boom") }
                    }
                }
            val controller = FormController(def, backgroundScope)
            controller.onChange("test", "value")
            advanceTimeBy(300)
            runCurrent()
            advanceTimeBy(100)
            runCurrent()
            val state = controller.state.value
            assertFalse(state.pending["test"]!!)
            val checkFailed = state.asyncErrors["test"]!!.first { it.messageKey == "check_failed" }
            assertTrue(checkFailed.params.isEmpty())
            // Scope still active: can issue another change without exception
            controller.onChange("test", "another")
        }

    @Test
    fun `submit waits for pending async validation`() =
        runTest {
            val controller = FormController(definition, backgroundScope, debounceMillis = 300)
            controller.onChange("username", "taken")
            val resultDeferred = async { controller.submit() }
            advanceTimeBy(100)
            runCurrent()
            assertFalse(resultDeferred.isCompleted)
            advanceTimeBy(200)
            runCurrent()
            val result = resultDeferred.await()
            assertTrue(result is SubmitResult.Invalid)
            assertEquals("username", (result as SubmitResult.Invalid).firstInvalidField)
        }

    @Test
    fun `submit shows errors without prior blur`() =
        runTest {
            val def =
                form {
                    field("email") {
                        required()
                        email()
                    }
                }
            val controller = FormController(def, backgroundScope)
            assertTrue(
                controller.state.value
                    .visibleErrors("email")
                    .isEmpty(),
            )
            val result = controller.submit()
            assertTrue(result is SubmitResult.Invalid)
            assertEquals("email", (result as SubmitResult.Invalid).firstInvalidField)
            assertTrue(controller.state.value.submitted)
            assertTrue(
                controller.state.value
                    .visibleErrors("email")
                    .isNotEmpty(),
            )
        }

    @Test
    fun `submit returns valid when all fields valid after async completion`() =
        runTest {
            val controller = FormController(definition, backgroundScope, debounceMillis = 300)
            controller.onChange("username", "valid")
            controller.onChange("email", "a@b.com")
            advanceTimeBy(300)
            runCurrent()
            val result = controller.submit()
            assertTrue(result is SubmitResult.Valid)
        }

    @Test
    fun `submit runs async rules for untouched fields`() =
        runTest {
            val def =
                form {
                    field("code") {
                        asyncRule("code_registered") { value, _ ->
                            delay(10)
                            value.isNotEmpty()
                        }
                    }
                }
            val controller = FormController(def, backgroundScope)
            val result = controller.submit()
            assertTrue(result is SubmitResult.Invalid)
            assertEquals("code", (result as SubmitResult.Invalid).firstInvalidField)
            assertFalse(controller.state.value.pending["code"]!!)
        }

    @Test
    fun `pending is cleared when scope is cancelled`() =
        runTest {
            val scopeJob = Job()
            val controllerScope = CoroutineScope(StandardTestDispatcher(testScheduler) + scopeJob)
            val controller = FormController(definition, controllerScope, debounceMillis = 300)
            controller.onChange("username", "valid")
            assertEquals(true, controller.state.value.pending["username"])
            scopeJob.cancel()
            runCurrent()
            assertEquals(false, controller.state.value.pending["username"])
        }
}
