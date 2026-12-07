**English** | [简体中文](README_ZH_HANS.md)

# Yumehub

> **Yumehub** takes **Yume** from **@YumeYuka** and **hub** from **GitHub**.

Yumehub is an open-source third-party client for GitHub Mobile on Android, built to address the
official app's shortcomings. It supports all GitHub Mobile features and aims to replace the
official client. Beyond the core client features, we may add extensibility features in
the future.

## Background

For a long time, the official GitHub Android app has offered a terrible experience, and the
maintainers seem to have no intention of fixing it. To promote Copilot, they even replaced
navigation-bar features with Copilot Chat. This disruption to the existing navigation can be seen
throughout the app.

The UI regressions are only part of the problem. Performance is even harder to accept: whenever you
open a repository or pull request, a loading spinner appears before the content does. Rather than
wait for the official app to be fixed and optimized, we decided to rewrite it from the ground up.

## Status

v1.0.0 is the first public release. It covers the day-to-day client features listed below;
parity with every GitHub Mobile feature is the long-term goal, not a v1 promise. Check
[CHANGELOG.md](../CHANGELOG.md) for what each release contains.

## Features

- GitHub OAuth sign-in with two-factor approval and multiple accounts
- Home with favorites and your work items, explore feed, discovery and search
- Repositories: files, branches, commit history, releases with in-app downloads, Actions and discussions
- Issues and pull requests: lists, filters, detail, comments, metadata, checks, diffs and commits
- Notifications, profiles, followers and starred repositories
- Native Markdown rendering and a code viewer/editor
- English and Simplified Chinese UI, link handling for github.com URLs

## Install

Download the signed `arm64-v8a` APK from the
[Releases](https://github.com/YumeYuka/Yumehub/releases) page and verify it against
`SHA256SUMS.txt`. Requires Android 13 (API 33) or newer.

## Build

```bash
git clone --recurse-submodules https://github.com/YumeYuka/Yumehub.git
cd Yumehub
bash ./gradlew :app:assembleDebug
```

Dependencies from GitHub Packages (Miuix, Lucide) need a token: set `gpr.user` and
`gpr.key` in `local.properties`, or export `GITHUB_ACTOR` and `GITHUB_TOKEN`. See
[CONTRIBUTING.md](../CONTRIBUTING.md) for validation and [RELEASING.md](RELEASING.md) for
cutting a release.

## License

[AGPLv3](../LICENSE)

