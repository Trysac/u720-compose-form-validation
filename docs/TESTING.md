# Testing

## Running

```sh
java scripts/Gradle.java test   # JUnit 5 and jqwik tests
java scripts/Check.java         # all project gates
```

## Policy

- Tests are JUnit 5 and jqwik tests in package `io.github.trysac.compose_form_validation`; they use no network and no external service.
- Async controller tests use `kotlinx-coroutines-test` with `runTest`, `advanceTimeBy`, `runCurrent` and `StandardTestDispatcher`.
- Tests assert observable public API behavior: returned values, `IllegalArgumentException`, `RuleResult` message keys and parameters, `SubmitResult` variants, `pending`, `visibleErrors` and `accessibilityText`.
- `MinLengthPropertiesTest` is a jqwik property test for code-point counting; the other test classes are example-based.

## Tiers

Only local JVM tests exist. There are no conformance tests, no tests that require external tools or downloads, and no device, emulator or iOS tests.

## Layout

Tests live in `src/test/kotlin/io/github/trysac/compose_form_validation/`:

- `FormDefinitionTest.kt`: the DSL builds a `FormDefinition` with declared rules; duplicate and blank field names throw `IllegalArgumentException`.
- `RulesTest.kt`: `required`, `minLength` (including code points), `maxLength`, `email`, `pattern`, `range` and `matches`.
- `FormStateTest.kt`: initial values and sync errors, immutable `onChange` and `onBlur`, error visibility before and after blur or submit, `onSubmit` valid and first-invalid-field order, `RuleResult` parameters, and revalidation of a `matches` field when its source changes.
- `FormControllerTest.kt`: `StateFlow<FormState>`, async debounce timing, pending state, dropping stale results, `check_failed` on async exception, submit waiting for async checks, submit showing errors without prior blur, submit returning valid after async completion, async rules on untouched fields, and pending cleared when the scope is cancelled.
- `AccessibilityTest.kt`: `accessibilityText` with label, error, pending state and error parameters.
- `MinLengthPropertiesTest.kt`: jqwik property that `minLength` counts code points.
