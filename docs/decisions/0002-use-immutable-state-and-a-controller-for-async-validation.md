# Use immutable state and a controller for async validation

Status: accepted (generated, pending human review)

## Context

The library must support both synchronous and asynchronous validation rules, with debouncing for async checks and immediate feedback for sync rules, while remaining testable and UI-agnostic.

## Decision

Separate the form definition (FormDefinition) from the immutable state (FormState) and a controller (FormController) that manages a StateFlow and coroutine-based async validation. Sync rules are evaluated in FormState.onChange; async rules are scheduled by the controller with debouncing and stale result cancellation.

## Consequences

The state remains pure and easily testable; async complexity is isolated in the controller. The controller requires a CoroutineScope, which must be provided by the caller. Error visibility rules are enforced in FormState.visibleErrors.
