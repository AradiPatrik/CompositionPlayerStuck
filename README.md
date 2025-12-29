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

Recording
https://github.com/user-attachments/assets/442d3acd-7800-428f-9a39-b9a4de285e42



- **With media3_version = 1.8.0:**
  - Expected: Random trims get applied, and the video is played back until the end with no issues (behaves correctly).
  - Note: you need to remove ExperimentalApi annotations from the MainActivity to compile

Recording
https://github.com/user-attachments/assets/473334df-303e-45e9-95f8-bdc763cbbdbb


## Findings
After running `git bisect`, the issue was found to be introduced in the media library at the commit: `8481a5bad75e3b0e326909f82f7a22c57518829d`
