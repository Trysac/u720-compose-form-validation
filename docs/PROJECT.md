# Project record

## Objective

Provide a plain Kotlin/JVM form validation library with typed rules, asynchronous validation with debouncing, immutable observable state, errors shown only after blur or submit, first-invalid-field reporting in definition order, and accessibility text. The library has no UI components, text formatting while typing or translation files.

## Scope

- In scope: the public API `form`, `FormBuilder`, `FieldBuilder`, `FormDefinition`, `FieldSpec`, `FormState`, `FormController`, `Rule`, `SyncRule`, `AsyncRule`, `RuleResult`, `SubmitResult` and `accessibilityText`.
- In scope: synchronous rules `required`, `minLength`, `maxLength`, `email`, `pattern`, `range` and `matches`; custom asynchronous rules through `asyncRule`; debounced async validation with pending state and stale-result handling; immutable `FormState` updates; visibility of errors after blur or submit; `SubmitResult.Valid` and `SubmitResult.Invalid`.
- Out of scope: visual components, text formatting while typing, and translation files.
- Out of scope: the Android SDK, Jetpack Compose and Kotlin Multiplatform plugins; the build is a plain Kotlin/JVM library.
- Out of scope: uploading releases to a registry; publishing metadata and dry runs are prepared but no upload is performed.

## Timeline

| Date | Event                                                 |
| ---- | ----------------------------------------------------- |
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Measured values only; a value that has not been measured stays "pending measurement".

| Metric                  | Value               |
| ----------------------- | ------------------- |
| Tokens (input / output) | 1961818 / 136036    |
| Hours (human)           | pending measurement |
| Cost (USD)              | 0.1826              |
