# Sidra FOX 4.0.0 — Crystal Queen UI & Conversation Upgrade

## Conversation naming
- On the first user message, generic conversation titles are replaced with concise titles derived from that message (maximum 38 characters).
- User-defined titles are never overwritten.
- Tapping the conversation title in the top bar opens the existing rename dialog.
- Existing pin, archive, project move, delete, search, export and persistence functions remain.

## Crystal Queen visual system
- Added deep charcoal/amethyst `crystal` palette with restrained violet and icy-blue accents.
- New installs default to Crystal Queen; existing saved theme preferences remain unchanged.
- Added Crystal Queen to the theme selector. Existing screens inherit the selected palette.

## Selected capabilities present in source
- Voice input and TextToSpeech playback.
- Image attachment and PDF/TXT import.
- Coding, research, teaching, writing, deep-analysis modes.
- Local and project-scoped memory.
- Prompt templates, statistics, assistant customization.
- Added a comparison-oriented mode for alternatives and trade-offs using the configured Qwen engine; not a multi-model benchmark.

## Preservation
- Room schema remains version 6; no destructive migration.
- Existing conversations, messages, knowledge, projects, settings and workspace data remain in place.

## Approved icon
The exact approved feminine Crystal Queen image was not present in the supplied source archive or accessible Library image assets. The existing launcher icon was not replaced with an approximation. The approved image file is still needed for exact integration.

## Build verification
- Android XML parsing and static source wiring checks passed.
- APK compilation was not run: Gradle and Android SDK are not installed here, and the source archive has no Gradle Wrapper.
- GitHub Actions artifact name updated to `Sidra-Fox-4.0.0-debug`.
