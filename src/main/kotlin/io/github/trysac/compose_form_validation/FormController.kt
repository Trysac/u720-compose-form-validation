package io.github.trysac.compose_form_validation

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Controller that manages form state and asynchronous validation. Exposes a [StateFlow] of
 * [FormState] for observation by any UI.
 */
public class FormController(
    private val definition: FormDefinition,
    private val scope: CoroutineScope,
    private val debounceMillis: Long = DEFAULT_DEBOUNCE_MILLIS,
) {
    private val _state = MutableStateFlow(FormState.initial(definition))

    /** Observable immutable state of the form. */
    public val state: StateFlow<FormState> = _state.asStateFlow()

    private val asyncJobs = ConcurrentHashMap<String, Job>()

    /**
     * Updates the value of [fieldName] to [newValue]. Synchronous rules are evaluated immediately;
     * async rules are scheduled with debouncing.
     *
     * @throws IllegalArgumentException if [fieldName] is not part of the form definition.
     */
    public fun onChange(
        fieldName: String,
        newValue: String,
    ) {
        require(fieldName in definition.fieldNames) { "Unknown field: $fieldName" }
        asyncJobs.remove(fieldName)?.cancel()
        _state.update { it.onChange(fieldName, newValue) }
        if (definition.hasAsyncRules(fieldName)) {
            scheduleAsync(fieldName, debounce = true)
        }
    }

    /**
     * Marks [fieldName] as touched (blurred).
     */
    public fun onBlur(fieldName: String) {
        require(fieldName in definition.fieldNames) { "Unknown field: $fieldName" }
        _state.update { it.onBlur(fieldName) }
    }

    /**
     * Suspending function that runs any pending or missing async validations, waits for them to
     * complete, then returns the submission result.
     */
    public suspend fun submit(): SubmitResult {
        val jobsToAwait = mutableListOf<Job>()
        for (fieldName in definition.fieldNames) {
            if (!definition.hasAsyncRules(fieldName)) continue
            val activeJob = asyncJobs[fieldName]?.takeIf { it.isActive }
            if (activeJob != null) {
                jobsToAwait.add(activeJob)
            } else if (_state.value.asyncErrors[fieldName] == null) {
                jobsToAwait.add(scheduleAsync(fieldName, debounce = false))
            }
        }
        jobsToAwait.joinAll()
        _state.update { state ->
            val missing =
                definition.fieldNames.filter { fieldName ->
                    definition.hasAsyncRules(fieldName) &&
                        state.asyncErrors[fieldName] == null &&
                        asyncJobs[fieldName]?.isActive != true
                }
            if (missing.isEmpty()) {
                state
            } else {
                state.copy(
                    asyncErrors = state.asyncErrors + missing.associateWith { listOf(RuleResult("check_failed")) },
                    pending = state.pending + missing.associateWith { false },
                )
            }
        }
        _state.update { it.markSubmitted() }
        return _state.value.onSubmit()
    }

    private fun scheduleAsync(
        fieldName: String,
        debounce: Boolean,
    ): Job {
        val scheduledValue = _state.value.values[fieldName] ?: ""
        _state.update { it.copy(pending = it.pending + (fieldName to true)) }
        val job =
            scope.launch {
                if (debounce) delay(debounceMillis)
                validateAsync(fieldName)
            }
        asyncJobs[fieldName] = job
        // Clear pending on any abnormal termination, including jobs cancelled before their body
        // started (for example when the host scope is cancelled).
        job.invokeOnCompletion { cause ->
            if (cause != null) {
                _state.update { state ->
                    if (asyncJobs[fieldName] === job && state.values[fieldName] == scheduledValue) {
                        state.copy(pending = state.pending + (fieldName to false))
                    } else {
                        state
                    }
                }
            }
        }
        return job
    }

    private suspend fun validateAsync(fieldName: String) {
        val currentState = _state.value
        val currentValue = currentState.values[fieldName] ?: return
        val fieldValues = currentState.values
        val asyncErrors = mutableListOf<RuleResult>()
        for (rule in definition.field(fieldName).rules) {
            if (rule is AsyncRule) {
                asyncErrors.addAll(checkAsyncRule(rule, currentValue, fieldValues))
            }
        }
        _state.update { state ->
            // Drop the result when the value changed while the check was running.
            if (state.values[fieldName] != currentValue) {
                state
            } else {
                state.copy(
                    asyncErrors = state.asyncErrors + (fieldName to asyncErrors),
                    pending = state.pending + (fieldName to false),
                )
            }
        }
    }

    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    private suspend fun checkAsyncRule(
        rule: AsyncRule,
        value: String,
        fieldValues: Map<String, String>,
    ): List<RuleResult> =
        try {
            if (rule.check(value, fieldValues)) {
                emptyList()
            } else {
                listOf(RuleResult(rule.messageKey, rule.params))
            }
        } catch (e: CancellationException) {
            // Only propagate cancellation when our own coroutine is cancelled; a timeout raised by
            // the rule itself is reported as a failed check instead.
            currentCoroutineContext().ensureActive()
            listOf(RuleResult("check_failed"))
        } catch (e: Exception) {
            // Do not leak the exception message into user-visible error content.
            listOf(RuleResult("check_failed"))
        }

    private companion object {
        private const val DEFAULT_DEBOUNCE_MILLIS = 300L
    }
}
