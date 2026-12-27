package io.github.trysac.compose_form_validation

import java.util.regex.Pattern

internal class RequiredRule : SyncRule {
    override val messageKey: String = "required"
    override val params: Map<String, String> = emptyMap()

    override fun isValid(
        value: String,
        fieldValues: Map<String, String>,
    ): Boolean = value.isNotBlank()
}

internal class MinLengthRule(
    private val min: Int,
) : SyncRule {
    override val messageKey: String = "min_length"
    override val params: Map<String, String> = mapOf("min" to min.toString())

    override fun isValid(
        value: String,
        fieldValues: Map<String, String>,
    ): Boolean = value.codePointCount(0, value.length) >= min
}

internal class MaxLengthRule(
    private val max: Int,
) : SyncRule {
    override val messageKey: String = "max_length"
    override val params: Map<String, String> = mapOf("max" to max.toString())

    override fun isValid(
        value: String,
        fieldValues: Map<String, String>,
    ): Boolean = value.codePointCount(0, value.length) <= max
}

internal class EmailRule : SyncRule {
    override val messageKey: String = "email"
    override val params: Map<String, String> = emptyMap()

    override fun isValid(
        value: String,
        fieldValues: Map<String, String>,
    ): Boolean {
        // An empty value is reported by `required`; format rules skip it.
        if (value.isEmpty()) return true
        val emailPattern = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        return emailPattern.matcher(value).matches()
    }
}

internal class PatternRule(
    private val regex: Regex,
) : SyncRule {
    override val messageKey: String = "pattern"
    override val params: Map<String, String> = emptyMap()

    override fun isValid(
        value: String,
        fieldValues: Map<String, String>,
    ): Boolean = regex.matches(value)
}

internal class RangeRule(
    private val min: Int,
    private val max: Int,
) : SyncRule {
    override val messageKey: String = "range"
    override val params: Map<String, String> = mapOf("min" to min.toString(), "max" to max.toString())

    override fun isValid(
        value: String,
        fieldValues: Map<String, String>,
    ): Boolean {
        val intValue = value.toIntOrNull() ?: return false
        return intValue in min..max
    }
}

internal class MatchesRule(
    private val otherFieldName: String,
) : SyncRule {
    override val messageKey: String = "matches"
    override val params: Map<String, String> = emptyMap()

    override fun isValid(
        value: String,
        fieldValues: Map<String, String>,
    ): Boolean = value == fieldValues[otherFieldName]
}
