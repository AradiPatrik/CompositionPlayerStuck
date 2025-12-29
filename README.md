# CompositionPlayerStuck

This repository is a simple self contained reproduction of the issue described in: [androidx/media#2952](https://github.com/androidx/media/issues/2952)

## Description

When using `media3_version = 1.9.0`, applying random trims to the media causes the composition player to get stuck.

### Steps to Reproduce

1. Run the app.
2. Tap on **Apply random trims**.

### Observed Behavior

- **With media3_version = 1.9.0:**
  - Actual: After applying random trims, the first 2 videos play, then the composition player gets stuck.
  - Expected: Random trims get applied, and the video is played back until the end with no issues.

- **With media3_version = 1.8.0:**
  - Expected: Random trims get applied, and the video is played back until the end with no issues (behaves correctly).

## Findings

After running `git bisect`, the issue was found to be introduced in the media library at the commit: `8481a5bad75e3b0e326909f82f7a22c57518829d`
