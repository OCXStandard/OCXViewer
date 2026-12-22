---
name: release-notes
description: Draft the OCX Viewer release notes for a version from git history and archived OpenSpec changes, add them to CHANGELOG.md and print a GitHub release text. Use when the user asks for release notes, a changelog entry or "what changed since <tag>".
argument-hint: "[version | unreleased] [from-ref] [to-ref]"
disable-model-invocation: true
allowed-tools: Bash(git log:*) Bash(git diff:*) Bash(git tag:*) Bash(git describe:*) Bash(git show:*) Bash(git status:*) Bash(git rev-parse:*) Bash(git for-each-ref:*)
---

# Release notes for OCX Viewer

Arguments: `$ARGUMENTS` — all optional, in this order:

1. **version**: e.g. `0.6.1`. Default: `<version>` of the root `pom.xml` without `-SNAPSHOT`.
   `unreleased` instead of a version updates the `## [Unreleased]` section.
2. **from-ref**: start of the range (exclusive). Default: the newest tag reachable from to-ref,
   `git describe --tags --abbrev=0 <to-ref>`. If there is no tag, ask the user.
3. **to-ref**: end of the range. Default: `HEAD`.

## Readers

The notes are for people using the viewer: naval architects, CAD and PLM engineers checking OCX
(3Docx) files exchanged between design tools, and OCX Interoperability Forum participants.
Write for them: what they can now see, do or rely on. They do not know class names.

## 1. Collect, do not write yet

- `git status --short`: if there are uncommitted changes, say so. Notes describe committed
  history only, never the working tree.
- `git log --no-merges --format='%h %ad %s%n%b' --date=short <from>..<to>` and
  `git diff --stat <from>..<to>`.
- **OpenSpec changes** completed in the range:
  `git diff --name-only --diff-filter=A <from>..<to> -- openspec/changes/archive/`
  gives the archived change folders. Read each `proposal.md` ("Why", "What Changes") and, if
  needed, `design.md`. These are the best source for user-facing wording. Changes still under
  `openspec/changes/` (not archived) are not finished: leave them out.
- Commit messages here are often terse, repeated or bundle several topics (e.g. one message
  listing five unrelated fixes). When a message is vague, read the diff of that commit
  (`git show --stat <hash>`, then the relevant files) to find out what actually changed.
- Version-relevant facts: changes to supported OCX schema versions (`ocx-schema-version`,
  bundled XSDs), units, file loading, validation (XSD / Schematron), packaging (`jpackage`, MSI,
  ZIP), minimum JDK, and dependency upgrades in the `pom.xml` files.

## 2. Classify

Group every user-visible change into these sections, omitting empty ones:

- **Added**: new pages, views, actions, supported elements or schema versions.
- **Changed**: different behaviour or look of existing features.
- **Fixed**: bugs. Describe the symptom the user saw ("arcs over 180° were drawn as a straight
  line"), not the code fix.
- **Removed**
- **Security**: e.g. hardening of XML parsing against external entities.
- **Known issues**: only problems that are known *and* still open in this version, such as
  failing interop test files documented in `README.md`.

Then a short **Under the hood** section for build, test, dependency and refactoring changes that
users do not see but packagers or contributors care about (e.g. Maven plugin upgrades).
Leave pure housekeeping (typos, formatting, renames without effect) out.

## 3. Rules

- Every line must trace back to a commit, a diff or an archived OpenSpec change in the range.
  Never invent features, numbers or issue references.
- When unsure whether something is user-visible, or what a change means, do not guess: list it
  in your final reply under "Please check", not in the notes.
- One line per item, starting with a verb or the feature name; at most two sentences.
  Name the page or menu as it appears in the UI (e.g. *Tolerances page*, *Actions › XML Schema
  Check*), OCX element names in code font (`Equipment`, `CircumArc3D`), schema versions as
  `3.2.0`.
- No commit hashes, class names or file paths in Added / Changed / Fixed.
- English, plain and factual, no marketing words ("powerful", "seamless").

## 4. Write

1. Create `CHANGELOG.md` in the repository root if it does not exist, using the layout of
   [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).
2. Insert the new section directly below `## [Unreleased]`, newest first:
   `## [0.6.1] - YYYY-MM-DD` (today's date, or the date of to-ref if it is a tag).
   For `unreleased`, replace the content of `## [Unreleased]` instead.
3. Update the compare links at the end of the file:
   `[0.6.1]: https://github.com/OCXStandard/OCXViewer/compare/v0.6.0...v0.6.1` and
   `[Unreleased]: https://github.com/OCXStandard/OCXViewer/compare/v0.6.1...HEAD`.
4. Do not touch older sections.

## 5. Reply

- Print the new section as a GitHub release body (same content, without the `## [x.y.z]`
  heading), ready for `gh release create v<version> --notes-file <file>`.
- List what you could not classify under "Please check".
- State the range used (`<from>..<to>`, number of commits, archived OpenSpec changes read).

Never commit, tag, push or create the GitHub release yourself: the user does that after
reviewing the notes.
