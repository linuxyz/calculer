# Repository Guidelines

## Documentation

- Write documentation in English by default. Add `.zh-CN` before the file extension for Simplified Chinese documents, as in `README.zh-CN.md`.
- Document current behavior only. Keep historical behavior and implementation notes out of ordinary documentation, and record meaningful changes in `CHANGES.md`.

## Development Workflow

- Use `main` for routine changes without creating a branch or pull request. Ask the maintainer before using a branch and pull request for a substantial change.
- Every UI code change must include corresponding additions or updates to UI tests, including Compose instrumented tests where applicable.
- After any UI-related change, generate an image or SVG showing the affected UI and share it with the maintainer. Wait for explicit approval before committing or pushing the UI change. Use a screenshot when available; otherwise, label the preview as a mockup.
- Use GitHub Actions for Android builds and tests rather than relying on a local Android toolchain. Review emulator screenshots from the corresponding CI run when available.