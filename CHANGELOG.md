# Changelog

All notable changes to Perseus will be documented in this file.

Perseus follows semantic versioning once a stable `1.0.0` API is published. Before `1.0.0`, minor versions may include source or binary breaking API changes.

## 0.1.2

### Changed

- Library bytecode now targets JVM 11 instead of 21, so apps targeting JVM 11 or 17 can call the inline APIs.

### Fixed

- Keys nested inside a class or sealed interface now restore from saved state and Fragment arguments. Previously the whole stack fell back to its initial scope.
- Removing or replacing a scope without a result now completes its pending handle as `Cancelled` instead of leaving `awaitResult` suspended.
- Closed screens and scopes no longer leave unobserved result streams in memory.

## 0.1.1

- Centralized library version in `gradle.properties`.
- Switched dependency coordinates from JitPack to Maven Central (`com.yigitozgumus.perseus`).

## 0.1.0

### Added

- Main-thread enforcement for navigation mutations.
- Typed one-shot result APIs with explicit `Success` and `Cancelled` states.
- Result cancellation when entries/scopes are removed before sending a result.
- `LaunchMode.SingleTop`, `PopUpTo`, and `replaceWith` navigation primitives.
- Official Fragment helpers for `requirePerseusKey` and `perseusViewModels`.
- CI workflow covering build, unit tests, lint, and a Maven Central publish dry run.
- Maven Central publish configuration for core and interop release publications.
- Maven POM metadata for core and interop artifacts.

### Changed

- Deprecated `NavigationHandle.observeResult()` in favor of typed result completion APIs.

### Fixed

- Back behavior policies now install a host-level back handler at stack roots, so root blocking and tab-root switching work even when `NavDisplay` has no entry to pop.
