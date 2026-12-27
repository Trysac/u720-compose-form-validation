package io.github.trysac.compose_form_validation

/**
 * Immutable definition of a form: an ordered list of fields, each with its validation rules.
 */
@ConsistentCopyVisibility
public data class FormDefinition internal constructor(
    internal val fields: List<FieldSpec>,
) {
    /** Names of the fields in definition order. */
    public val fieldNames: List<String> get() = fields.map { it.name }

    internal fun field(name: String): FieldSpec =
        fields.firstOrNull { it.name == name } ?: throw IllegalArgumentException("Unknown field: $name")

    internal fun hasAsyncRules(fieldName: String): Boolean = field(fieldName).rules.any { it.isAsync }
}

/**
 * Specification of a single field: its name, optional label, and rules.
 */
@ConsistentCopyVisibility
public data class FieldSpec internal constructor(
    /** Name of the field, unique within the form. */
    public val name: String,
    /** Human-readable label used for accessibility text, defaults to the field name. */
    public val label: String,
    /** Validation rules declared for the field, in declaration order. */
    public val rules: List<Rule>,
)

/**
 * Builder for constructing a [FormDefinition] with a type-safe DSL.
 */
public class FormBuilder {
    private val fields = mutableListOf<FieldSpec>()
    private val fieldNames = mutableSetOf<String>()

    /**
     * Declares a new field with [name] and configures its rules.
     *
     * @throws IllegalArgumentException if [name] is blank or already used.
     */
    public fun field(
        name: String,
        init: FieldBuilder.() -> Unit,
    ) {
        require(name.isNotBlank()) { "Field name cannot be blank" }
        require(!fieldNames.contains(name)) { "Duplicate field name: $name" }
        fieldNames.add(name)
        val fieldBuilder = FieldBuilder(name)
        fieldBuilder.init()
        fields.add(FieldSpec(name, fieldBuilder.label, fieldBuilder.ruleList))
    }

    internal fun build(): FormDefinition = FormDefinition(fields.toList())
}

/**
 * DSL builder for a single field; rule methods add validation rules.
 */
public class FieldBuilder internal constructor(
    /** Name of the field being built. */
    public val name: String,
) {
    /** Human-readable label of the field, defaults to the field name. */
    public var label: String = name

    private val rules = mutableListOf<Rule>()
    internal val ruleList: List<Rule> get() = rules.toList()

    private fun addRule(rule: Rule) {
        rules.add(rule)
    }

    /** The field must not be blank. */
    public fun required() = addRule(RequiredRule())

    /** The field must have at least [min] Unicode code points. */
    public fun minLength(min: Int) = addRule(MinLengthRule(min))

    /** The field must have at most [max] Unicode code points. */
    public fun maxLength(max: Int) = addRule(MaxLengthRule(max))

    /** The field must be a syntactically valid email address. */
    public fun email() = addRule(EmailRule())

    /** The field must match the given [regex]. */
    public fun pattern(regex: Regex) = addRule(PatternRule(regex))

    /** The field must be an integer within the inclusive range [min]..[max]. */
    public fun range(
        min: Int,
        max: Int,
    ) = addRule(RangeRule(min, max))

    /** The field must equal the value of [otherFieldName]. */
    public fun matches(otherFieldName: String) = addRule(MatchesRule(otherFieldName))

    /**
     * Adds an asynchronous rule. The [checker] runs after a debounce and may suspend.
     *
     * @param messageKey machine-readable key for the error message.
     * @param params fixed parameters to include with the error.
     * @param checker suspend function that returns `true` if the value is valid.
     */
    public fun asyncRule(
        messageKey: String,
        params: Map<String, String> = emptyMap(),
        checker: suspend (value: String, fieldValues: Map<String, String>) -> Boolean,
    ) {
        addRule(
            object : AsyncRule {
                override val messageKey: String = messageKey
                override val params: Map<String, String> = params

                override suspend fun check(
                    value: String,
                    fieldValues: Map<String, String>,
                ): Boolean = checker(value, fieldValues)
            },
        )
    }
}

/**
 * Top-level function to build a [FormDefinition] using the DSL.
 */
public fun form(init: FormBuilder.() -> Unit): FormDefinition = FormBuilder().apply(init).build()
