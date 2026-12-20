# RAPHAEL

**RAPHAEL** is a premium black-and-gold Android AI assistant built with **Kotlin + Jetpack Compose**.  
It combines a geometric holographic identity with practical assistant features: chat, voice input, web research, file workspace management, task tracking, API configuration, and safety-reviewed command execution.

> **Status:** Full native Android source project is ready. APK is built via GitHub Actions (this repo includes CI + release workflows).

---

## Highlights

- **Premium visual identity**: black & gold theme, dark cosmic background, animated geometric Raphael core (concentric rings + rotating diamond + glowing center).
- **Horizontal dashboard**: central AI core, command center chat, activity monitor, tasks, files, and research panels.
- **Real AI chat**: OpenAI-compatible `/chat/completions` integration with streaming responses.
- **Voice interaction**: microphone speech-to-text input (Android speech recognizer).
- **Bring your own API**: add providers, custom base URL, model name, and active provider selection.
- **Secure key storage**: API keys stored locally using Android EncryptedSharedPreferences (Keystore-backed). Keys are masked in UI and never written to logs/chat.
- **Safety-first actions**: confirmation before destructive/risky actions, command risk review, Safe Mode, file-save diff summary.
- **Workspace files (SAF)**: user-selected folder access only (list/read/create/edit/delete) with explicit confirmations.
- **Research**: quick web lookup + “Summarize with AI”.
- **Task manager**: local Room-backed TODO / In Progress / Done tracking.
- **Activity monitor**: transparent log of what RAPHAEL is doing.

## Screens / Modules

- **Dashboard** — AI core, chat, quick status, activity feed
- **Tasks** — plan and track work
- **Files** — SAF workspace browser/editor
- **Research** — web results, AI summary, reviewed terminal
- **Settings** — providers, API keys, model/base URL, safety controls, system prompt

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Architecture:** modular packages (`ui`, `data`, `security`, `workspace`) + ViewModel/Flow
- **Local data:** Room (tasks/messages/activity), DataStore (settings)
- **Networking:** OkHttp + SSE streaming, Moshi
- **Security:** AndroidX Security Crypto (EncryptedSharedPreferences), Android Keystore
- **File access:** Storage Access Framework (SAF)

## Project Structure

```text
app/src/main/java/com/raphael/assistant/
  ai/                  # (reserved for future tool/agent extensions)
  data/
    local/             # Room DB + DataStore settings
    model/             # App models
    remote/            # AI client (OpenAI-compatible) + web search
    repository/        # Repository layer
  security/            # Encrypted secret store + command/action guard
  ui/
    components/        # Raphael core + shared UI components
    navigation/        # App navigation
    screens/           # Dashboard + Settings screens
    theme/             # Black/gold theme
  workspace/           # SAF file workspace
```

## Build locally

### Requirements
- Android Studio (latest stable recommended)
- JDK 17
- Android SDK 34
- Android 8.0+ device/emulator (API 26+)

### Steps
```bash
# from project root
gradle wrapper        # if gradle-wrapper.jar is missing
./gradlew assembleDebug
```

APK output:
```text
app/build/outputs/apk/debug/app-debug.apk
```

## Download APK (GitHub Releases)

This repo includes a release workflow (`.github/workflows/release.yml`).

When a tag like `v1.0.0` is pushed, GitHub Actions will:
1. Build the debug APK
2. Attach `raphael-debug.apk` to the GitHub Release

You can also run the workflow manually from the **Actions** tab and download the artifact.

## Configure AI provider

1. Open **RAPHAEL > Settings**
2. Add/select a provider
3. Set:
   - **Base URL** (OpenAI-compatible), e.g. `https://api.openai.com/v1`
   - **Model**, e.g. `gpt-4o-mini`
   - **API key** (stored encrypted locally)
4. Tap **Save provider** and **Set active**

Compatible examples: OpenAI, OpenRouter, local Ollama (`http://<host>:11434/v1`), or any OpenAI-compatible endpoint.

## Safety model

- Safe Mode is **ON by default**.
- Terminal commands are **reviewed** before execution (risk assessment shown).
- Destructive command patterns are blocked when Safe Mode is enabled.
- File edits/deletes require confirmation (save shows a change summary).
- File access is limited to folders the user selects via SAF.
- Web content is treated as untrusted input.
- API keys are not logged and not echoed in chat.

## Permissions

- `INTERNET` — API calls / web research
- `RECORD_AUDIO` — voice input (requested when used)

## Roadmap (good next steps)

- [ ] MCP server/plugin integration UI
- [ ] Chat history sessions + export
- [ ] Tool-calling agent actions with granular permission prompts
- [ ] Better markdown/code rendering in chat
- [ ] Signed release build + CI keystore secrets
- [ ] Unit/UI tests expansion

## Contributing

PRs and improvements are welcome.
1. Fork the repo
2. Create a branch
3. Make changes
4. Open a pull request

## License

MIT — see [LICENSE](./LICENSE).
