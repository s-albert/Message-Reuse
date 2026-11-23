<!--
Sync Impact Report
- Version change: unversioned scaffold -> 1.0.0
- Modified principles: placeholder principles -> Security-First; Kotlin and Compose;
  Documentation; Mandatory Unit Testing; Dependency Currency
- Added sections: Technical Constraints; Development Workflow
- Removed sections: none
- Follow-up TODOs: RATIFICATION_DATE remains TODO because the original adoption date
  is not recorded.
-->

# Message Reuse Constitution

## Core Principles

### I. Security-First
All application behavior MUST protect user data, preserve existing data during
migration, avoid embedded credentials or secrets, and fail explicitly when data
cannot be safely read or written. Changes handling persistence, sharing,
permissions, external intents, or generated content MUST include security-focused
tests or documented justification for why existing tests provide equivalent
coverage. Security tradeoffs MUST be recorded in the change description.

### II. Kotlin and Jetpack Compose
Application code MUST use Kotlin. New or modified UI MUST use Jetpack Compose
unless an existing platform constraint is documented in the change description.
UI state, lifecycle behavior, accessibility, and configuration changes MUST be
handled through established Android and Compose patterns rather than ad hoc
global state. Rationale: a consistent Kotlin and Compose architecture reduces
implementation risk and makes behavior easier to review and test.

### III. Fully Documented Code
Production code MUST document public APIs, non-obvious invariants, security
assumptions, persistence formats, and user-visible behavior. Documentation MUST
be updated in the same change as the behavior it describes. Comments MUST explain
why a decision is necessary; they MUST NOT merely restate code.

### IV. Mandatory Unit Testing
Every behavior change MUST include or update focused unit tests, and all unit
tests MUST pass before integration or release work proceeds. Tests MUST cover
success, invalid input, persistence boundaries, and regressions for affected
logic where those cases apply. Tests MUST be deterministic and MUST NOT depend
on network access, developer-specific files, or test execution order.

### V. Dependency Currency and Integrity
Gradle, Android Gradle Plugin, Kotlin, Compose, and library versions MUST be
reviewed against their current stable releases during dependency maintenance.
Updates MUST preserve compatibility with the supported Android range, use trusted
repositories, and be validated with a clean build, unit tests, and lint. A
version that cannot be adopted safely MUST have its reason and replacement plan
documented rather than being silently left outdated.

## Technical Constraints

The project is a native Android application built with Gradle and Kotlin. The
supported toolchain and platform values MUST remain documented in the repository.
Changes MUST preserve application data formats and in-place upgrade behavior
unless an approved migration plan is included. No signing passwords, private
keys, or other secrets may be committed. User-facing behavior MUST remain
accessible in light and dark themes, with large text and configuration changes
handled without data loss.

## Development Workflow

Each change MUST identify affected principles, include focused tests and
documentation updates, and receive review for security and compatibility impact.
Before merge, contributors MUST run the smallest applicable validation set and
record any intentionally omitted checks. Release-impacting changes MUST also
verify migration, signing, and device acceptance behavior. Reviewers MUST reject
untracked security regressions, missing tests for changed behavior, undocumented
public contracts, and dependency changes without compatibility evidence.

## Governance

This constitution is the highest-level project governance document. If an
implementation practice conflicts with it, the constitution prevails unless an
amendment explicitly changes the governing rule.

Amendments MUST describe the motivation, affected principles, compatibility
impact, and required migration or follow-up work. An amendment is complete only
after the constitution, related documentation, and implementation guidance are
consistent. Every pull request and release review MUST check compliance with the
constitution. Exceptions MUST be explicit, time-bounded, risk-assessed, and
approved by a project maintainer.

Constitution versions use semantic versioning. MAJOR denotes removal or
backward-incompatible redefinition of a principle. MINOR denotes a new principle
or materially expanded governance. PATCH denotes clarifications, wording fixes,
and other non-semantic refinements. The last amended date changes whenever the
constitution changes; the ratification date records its original adoption date.

**Version**: 1.0.0 | **Ratified**: TODO(RATIFICATION_DATE): original adoption date is not recorded | **Last Amended**: 2026-11-23
