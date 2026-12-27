# compose-form-validation

A Kotlin/JVM form validation library. It defines fields and rules with a DSL, keeps form state immutable, exposes a `StateFlow<FormState>` through `FormController`, supports debounced asynchronous rules, and returns machine-readable validation errors.

## Features

- DSL: `form { field("email") { required(); email() } }`; rules are `required`, `minLength`, `maxLength`, `email`, `pattern(Regex)`, `range(min, max)`, `matches(otherFieldName)`, and `asyncRule(messageKey, params, checker)`.
- `FormDefinition` holds fields in declaration order, each with a name, label (defaults to the name) and declared rules.
- `FormState` is immutable: `onChange`, `onBlur` and `markSubmitted` return a new state.
- `visibleErrors(fieldName)` returns no errors until the field has been blurred or a submit has been marked.
- `FormState.onSubmit()` returns `SubmitResult.Invalid(firstInvalidField)` using definition order, or `SubmitResult.Valid(values)`.
- Rules produce `RuleResult(messageKey, params)`, for example `min_length` with `{min=8}`, never fixed user-facing text.
- `FormController(definition, scope, debounceMillis = 300L)` exposes `StateFlow<FormState>`. Async rules are debounced on change, previous jobs are cancelled, a result is dropped if the value changed while it ran, the field is marked `pending`, and `submit()` waits for pending or missing async rules.
- Async checker exceptions become `RuleResult("check_failed")` without leaking the exception message; cancellation of the controller coroutine propagates.
- `minLength` and `maxLength` count Unicode code points.
- `accessibilityText(state, fieldName)` combines label, `validating` when pending, and visible errors.

## Installation

The library is not published to a registry. Build it from the repository; the build is a plain Kotlin/JVM library and does not include the Android SDK, Jetpack Compose or Kotlin Multiplatform plugins.

## Usage

```kotlin
import io.github.trysac.compose_form_validation.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
fun main() {
    val definition = form { field("email") { required(); email() } }
    val controller = FormController(definition, CoroutineScope(Dispatchers.Default))
    controller.onChange("email", "test@example.com")
    controller.onBlur("email")
    println(controller.state.value.visibleErrors("email"))
}
```

Public API: `form`, `FormBuilder`, `FieldBuilder`, `FormDefinition`, `FieldSpec`, `FormState`, `FormController`, `Rule`, `SyncRule`, `AsyncRule`, `RuleResult`, `SubmitResult`, `accessibilityText`.

Errors and limits:

- `FormBuilder.field` throws `IllegalArgumentException` when a field name is blank or already used. `FormController.onChange` and `FormController.onBlur` throw `IllegalArgumentException` for a field name not in the definition.
- `FormController` takes `debounceMillis` (default `300L`); `asyncRule` takes a `messageKey`, optional `params` and a suspending checker `(value, fieldValues) -> Boolean`.
- `email` skips an empty value and otherwise uses `^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$`; `range` parses the value with `toIntOrNull`; `matches` compares the exact string with the named other field; `pattern` uses the supplied `Regex`.
- `visibleErrors` is empty until the field is touched or the state is marked submitted. `FormController.submit()` marks the state submitted, waits for async rules, and returns `SubmitResult`.
- The library contains no UI, no focus handling, no text formatting while typing and no translation files.

## What was tested

The tests run on the JVM only, using JUnit 5 and jqwik. Nothing has been run on an Android device, an emulator or iOS. Asynchronous controller tests use Kotlin coroutine virtual time.

## How to verify

```sh
java scripts/Gradle.java test   # JUnit 5 and jqwik tests
java scripts/Check.java         # all project gates
```

Security notes are in [docs/SECURITY.md](docs/SECURITY.md).
