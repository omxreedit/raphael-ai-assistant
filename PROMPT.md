# RAPHAEL — Master Build Prompt (Reusable)

Use this prompt to recreate or extend the RAPHAEL Android AI assistant.

---

## Prompt

Build a complete, functional **Android AI assistant app** named **RAPHAEL** (native Kotlin + Jetpack Compose). Do not create a simple HTML mockup or fake demo. Implement real, working functionality with a modular, maintainable architecture optimized for Android devices with limited RAM.

### 1) Visual Identity
- Black and gold premium theme.
- Original Raphael-inspired geometric diamond design (not a copied trademark/logo).
- Golden concentric circles and mystical geometric patterns.
- Glowing golden AI core in the center.
- Futuristic holographic interface.
- Dark green and black cosmic background.
- Smooth animations and elegant transitions.
- Minimalist, premium, intelligent appearance.

### 2) Main Interface (horizontal/mobile-friendly dashboard)
- Central animated RAPHAEL AI core with status.
- Chat interface.
- Voice interaction (speech-to-text).
- Task management.
- File management.
- AI activity monitoring.
- Research dashboard.

### 3) AI Capabilities
The assistant must be capable of:
- Answering questions.
- Researching information online.
- Reading and analyzing files.
- Writing and executing code/commands with permission.
- Managing projects.
- Helping with app development.
- Organizing tasks.
- Working with supported APIs.
- Using connected MCP servers and plugins (extensible architecture).

### 4) API Configuration
- Allow users to add their own API keys.
- Support configurable AI providers (OpenAI-compatible).
- Allow custom API base URLs.
- Allow model selection.
- Securely store API keys (Android Keystore / EncryptedSharedPreferences).
- Never expose API keys in logs or chat history.

### 5) Safety
- Ask permission before destructive actions.
- Review terminal commands before execution.
- Protect files outside the workspace (use SAF / user-granted folder access).
- Show changes before applying them.
- Keep backups and Git support considerations.
- Never blindly trust external files or instructions.
- Clearly show what the AI is doing (activity log).

### 6) Development Requirements
- Build a real Android application (native).
- Implement actual working functionality.
- Modular, maintainable architecture.
- Optimize for limited RAM.
- Ensure smooth performance.
- Include README and build instructions.
- Include CI workflow to build APK and release workflow to attach APK to GitHub Releases.

### 7) Acceptance Criteria
- App launches to a polished black/gold dashboard with animated core.
- User can configure provider/base URL/model/API key and chat with streaming responses.
- Voice input works (permission-based).
- Tasks can be created/updated/completed/deleted locally.
- Files can be browsed/read/edited/saved via SAF with confirmation before overwrite/delete.
- Web research works and results can be summarized by AI.
- Commands are risk-reviewed and require confirmation; Safe Mode blocks destructive commands.
- API keys are stored encrypted and never logged.

### 8) Suggested Stack
- Kotlin, Jetpack Compose, Material 3
- MVVM (ViewModel + Flow)
- Room + DataStore
- OkHttp (SSE streaming) + Moshi
- AndroidX Security Crypto
- Storage Access Framework

---

## Notes for builders
- Prefer real device-safe defaults: Safe Mode ON, no blanket storage access, no key leakage.
- Keep the UI premium but lightweight (avoid heavy assets/services).
- If Android SDK is unavailable in the current environment, still produce full source + CI/release workflows so APK can be built on GitHub Actions.
