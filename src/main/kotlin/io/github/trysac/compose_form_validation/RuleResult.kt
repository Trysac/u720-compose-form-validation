package io.github.trysac.compose_form_validation

/**
 * Result of a validation rule: a machine-readable message key and optional parameters.
 */
public data class RuleResult(
    /** Machine-readable message key, never fixed text. */
    public val messageKey: String,
    /** Parameters referenced by the message key, such as `min` to `8`. */
    public val params: Map<String, String> = emptyMap(),
)
