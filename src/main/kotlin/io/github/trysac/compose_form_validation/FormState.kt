package io.github.trysac.compose_form_validation

/**
 * Immutable snapshot of a form's state. All mutating methods return a new instance.
 */
@ConsistentCopyVisibility
public data class FormState internal constructor(
    /** The definition describing fields and rules of the form. */
    public val definition: FormDefinition,
    /** Current raw values of the fields, keyed by field name. */
    public val values: Map<String, String>,
    /** Names of the fields that have been blurred at least once. */
    public val touched: Set<String>,
    /** Whether a submit was attempted; errors are visible after a submit even without blur. */
    public val submitted: Boolean,
    /** Errors produced by synchronous rules, keyed by field name. */
    public val syncErrors: Map<String, List<RuleResult>>,
    /** Errors produced by asynchronous rules, keyed by field name. */
    public val asyncErrors: Map<String, List<RuleResult>>,
    /** Whether an async check is still running for a field, keyed by field name. */
    public val pending: Map<String, Boolean>,
    /** Names of the fields in the order they were defined. */
    public val fieldOrder: List<String>,
) {
    /**
     * Returns the errors for [fieldName] that should be visible to the user. Errors are only
     * visible after the field has been blurred at least once or after a submit attempt.
     */
    public fun visibleErrors(fieldName: String): List<RuleResult> {
        if (fieldName !in touched && !submitted) return emptyList()
        return (syncErrors[fieldName] ?: emptyList()) + (asyncErrors[fieldName] ?: emptyList())
    }

    /**
     * Returns a new state with the value of [fieldName] updated to [newValue]. Sync errors are
     * re-evaluated immediately; async errors for [fieldName] are cleared and the field is marked
     * pending if it has async rules.
     */
    public fun onChange(
        fieldName: String,
        newValue: String,
    ): FormState {
        val newValues = values + (fieldName to newValue)
        val newSyncErrors = computeSyncErrors(newValues)
        val hasAsync = definition.hasAsyncRules(fieldName)
        val newAsyncErrors = if (hasAsync) asyncErrors - fieldName else asyncErrors
        val newPending = pending + (fieldName to hasAsync)
        return copy(
            values = newValues,
            syncErrors = newSyncErrors,
            asyncErrors = newAsyncErrors,
            pending = newPending,
        )
    }

    /**
     * Returns a new state with [fieldName] marked as touched (blurred).
     */
    public fun onBlur(fieldName: String): FormState = copy(touched = touched + fieldName)

    /**
     * Returns a new state marked as submitted, so that errors become visible even for fields the
     * user never blurred.
     */
    public fun markSubmitted(): FormState = copy(submitted = true)

    /**
     * Determines the submission result based on the current errors. If any field has an error
     * (sync or async), returns [SubmitResult.Invalid] with the first such field in definition
     * order; otherwise returns [SubmitResult.Valid] with the current values.
     */
    public fun onSubmit(): SubmitResult {
        for (fieldName in fieldOrder) {
            val hasSyncError = syncErrors[fieldName]?.isNotEmpty() == true
            val hasAsyncError = asyncErrors[fieldName]?.isNotEmpty() == true
            if (hasSyncError || hasAsyncError) {
                return SubmitResult.Invalid(fieldName)
            }
        }
        return SubmitResult.Valid(values)
    }

    private fun computeSyncErrors(newValues: Map<String, String>): Map<String, List<RuleResult>> =
        fieldOrder.associateWith { fieldName -> syncErrorsFor(fieldName, newValues) }

    private fun syncErrorsFor(
        fieldName: String,
        newValues: Map<String, String>,
    ): List<RuleResult> {
        val value = newValues[fieldName] ?: ""
        return definition
            .field(fieldName)
            .rules
            .filterIsInstance<SyncRule>()
            .filterNot { it.isValid(value, newValues) }
            .map { RuleResult(it.messageKey, it.params) }
    }

    /** Factory helpers for building a [FormState]. */
    public companion object {
        internal fun initial(definition: FormDefinition): FormState {
            val values = definition.fieldNames.associateWith { "" }
            val syncErrors =
                definition.fieldNames.associateWith { fieldName ->
                    val fieldSpec = definition.field(fieldName)
                    fieldSpec.rules
                        .filterIsInstance<SyncRule>()
                        .filterNot { it.isValid("", values) }
                        .map { RuleResult(it.messageKey, it.params) }
                }
            return FormState(
                definition = definition,
                values = values,
                touched = emptySet(),
                submitted = false,
                syncErrors = syncErrors,
                asyncErrors = emptyMap(),
                pending = definition.fieldNames.associateWith { false },
                fieldOrder = definition.fieldNames,
            )
        }
    }
}
