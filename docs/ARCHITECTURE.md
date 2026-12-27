# Architecture

## Overview

The library separates form definition, immutable state, and a controller for asynchronous validation.

- `FormDefinition` is an immutable description of fields and their rules, built with a type-safe DSL.
- `FormState` is a data class holding current values, touched flags, submission flag, sync and async errors, pending flags, and field order. All mutating methods return a new state.
- `FormController` manages the state flow and coordinates async validation using a `CoroutineScope`. It debounces async rule checks and ensures stale results are dropped by cancelling previous jobs.
- `Rule` is an interface with `SyncRule` and `AsyncRule` subinterfaces. Sync rules are evaluated immediately; async rules are evaluated after a debounce and may suspend.
- `SubmitResult` is a sealed class representing either a valid submission with final values or an invalid one with the first invalid field name.
- `accessibilityText` generates a string suitable for a semantics description, combining label, pending state, and visible errors.

## Key decisions

- **Code point counting** for `minLength` and `maxLength` to correctly handle Unicode characters.
- **Error visibility** requires either a blur or a submit attempt per field.
- **Async rule ordering**: when multiple async rules exist for a field, all are run in order after debounce; if any fail, the error is added. Thrown exceptions are converted to `check_failed`.
- **Immutability**: all state changes go through `copy` on the data class; no mutable collections are exposed.
