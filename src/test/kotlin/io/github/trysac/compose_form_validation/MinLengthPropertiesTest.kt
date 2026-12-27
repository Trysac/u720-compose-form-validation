package io.github.trysac.compose_form_validation

import net.jqwik.api.ForAll
import net.jqwik.api.Property
import net.jqwik.api.constraints.IntRange
import net.jqwik.api.constraints.StringLength

class MinLengthPropertiesTest {
    @Property
    fun minLengthCountsCodePointsCorrectly(
        @ForAll @StringLength(max = 10) value: String,
        @ForAll @IntRange(min = 1, max = 10) min: Int,
    ) {
        val rule = MinLengthRule(min)
        val codePoints = value.codePointCount(0, value.length)
        assert(rule.isValid(value, emptyMap()) == (codePoints >= min))
    }
}
