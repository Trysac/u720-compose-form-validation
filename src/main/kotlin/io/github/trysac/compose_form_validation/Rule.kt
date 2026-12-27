package io.github.trysac.compose_form_validation

/**
 * A single validation rule. Synchronous rules are evaluated immediately on every change; async rules
 * are debounced and may be pending.
 */
public interface Rule {
    /** Machine-readable message key of the error produced when the rule fails. */
    public val messageKey: String

    /** Message parameters such as `min` or `max`, keyed by parameter name. */
    public val params: Map<String, String>

    /** Whether the rule must be evaluated asynchronously. */
    public val isAsync: Boolean
}

/**
 * A synchronous rule that can be evaluated without suspending.
 */
public interface SyncRule : Rule {
    public override val isAsync: Boolean get() = false

    /**
     * Returns `true` if [value] satisfies the rule given the current [fieldValues].
     */
    public fun isValid(
        value: String,
        fieldValues: Map<String, String>,
    ): Boolean
}

/**
 * An asynchronous rule that may suspend during evaluation.
 */
public interface AsyncRule : Rule {
    public override val isAsync: Boolean get() = true

    /**
     * Suspending function that returns `true` if [value] satisfies the rule given [fieldValues].
     */
    public suspend fun check(
        value: String,
        fieldValues: Map<String, String>,
    ): Boolean
}
