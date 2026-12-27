# Security notes

## Threat model

`io.github.trysac:compose-form-validation` is a pure Kotlin/JVM library with no network, file I/O, persistence or Android/Compose code. It processes caller-supplied field strings, `Regex` instances and async checker functions.

Defended:

- Blank or duplicate field names are rejected by `FormBuilder.field` with `IllegalArgumentException`. `FormController.onChange` and `FormController.onBlur` reject unknown field names with `IllegalArgumentException`.
- Non-cancellation exceptions from an async checker are caught by `FormController` and reported as `RuleResult("check_failed")` with no parameters; the exception message is not exposed. Cancellation of the controller coroutine is propagated; a timeout raised by the rule is reported as `check_failed`.
- When a field value changes, the previous async job is cancelled and a result whose field value no longer matches is dropped. Pending state is cleared on abnormal job completion.
- Validation produces machine-readable keys and parameters (`RuleResult`), not rendered user-facing text.

Not defended:

- The library does not sanitize or escape field values or rule parameters. Display and translation are caller responsibilities.
- Caller-supplied `Regex` rules and async checker functions run with the caller's authority and scheduling. The library imposes no timeout and cannot bound their cost or side effects.
- Field values have no general size limit beyond configured `maxLength`; there is no rate limiting, encryption, authentication, authorization, audit logging or protection of secrets in field values.
- `accessibilityText` formats message keys and parameters directly; it does not translate or localize them.
- The `email` rule uses a fixed regular expression and skips empty values; `range` parses the value as an integer. These are format checks, not a security boundary.

Supply-chain and build risks: the library uses only `kotlinx-coroutines-core` at runtime and `kotlinx-coroutines-test` for tests; dependency versions and build gates are part of the repository build configuration.

## Publishing

Releases are git tags; publishing to Maven Central needs a namespace account and a signing key, which are never stored in the repository.

To report a vulnerability, use the repository's private vulnerability reporting or issue tracker.
