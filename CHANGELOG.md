# Changelog

All notable changes to Yumehub are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and versions follow
[Semantic Versioning](https://semver.org/).

## [1.0.0]

first public release. yumehub is an unofficial github client for android (arm64-v8a, android 11+). liquid glass needs android 12+ and top bar blur needs android 13+; older versions show plain surfaces.

### added

- sign in with github oauth, two-factor approval and multiple accounts
- home with favorites and your work items, explore feed, discovery and search
- repositories: code browser, branches, commit history, releases with in-app asset downloads, actions (run history, dispatch, re-run) and discussions
- issues and pull requests: lists, filters, detail, comments with saved drafts, metadata editing, checks, diffs and commits
- notifications
- profiles, followers/following and starred repositories
- native markdown rendering with math and mermaid, split preview and offline reading tools
- code viewer/editor with text search, git blame, line permalinks, jump to line and pinch zoom
- native profile editing, social links, a yearly contribution calendar and activity stats
- settings: app language (english, simplified chinese), link handling, download directory, sign out
- offline-friendly cache with queued writes for pending changes

### changed

- app version now comes from the release tag (defaults to 1.0.0 for local builds)

### release

- pushing a tag like `v1` runs the `Release` workflow, which builds the latest default branch and publishes a signed apk (see `docs/RELEASING.md`)
