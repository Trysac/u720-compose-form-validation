package io.github.trysac.compose_form_validation

/**
 * Outcome of a form submission.
 */
public sealed class SubmitResult {
    /**
     * All fields are valid; [values] contains the final field values.
     */
    public data class Valid(
        public val values: Map<String, String>,
    ) : SubmitResult()

    /**
     * At least one field is invalid; [firstInvalidField] is the name of the first invalid field
     * in the order fields were defined.
     */
    public data class Invalid(
        public val firstInvalidField: String,
    ) : SubmitResult()
}
