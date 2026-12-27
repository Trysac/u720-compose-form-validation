package io.github.trysac.compose_form_validation

/**
 * Generates a human-readable accessibility description for a field, combining its label, validation
 * state (pending) and currently visible errors.
 */
public fun accessibilityText(
    state: FormState,
    fieldName: String,
): String {
    val label = state.definition.field(fieldName).label
    val errors = state.visibleErrors(fieldName)
    val errorText = if (errors.isEmpty()) "no error" else errors.joinToString("; ") { formatRuleResult(it) }
    val pendingText = if (state.pending[fieldName] == true) " validating" else ""
    return "$label: $pendingText $errorText"
}

private fun formatRuleResult(ruleResult: RuleResult): String {
    if (ruleResult.params.isEmpty()) return ruleResult.messageKey
    val params = ruleResult.params.entries.joinToString(", ") { "${it.key}=${it.value}" }
    return "${ruleResult.messageKey} $params"
}
