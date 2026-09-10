# Project Rules

## Execution Protocol
Before performing any automated actions, modifying files, or executing tool calls, you must:
1. Provide a concise bulleted list of the steps you intend to take.

## Context & Localization Rules
* **Context Efficiency:** Avoid repeating established context or instructions when the task shifts.
* **String Standards:** Prioritize clarity in translations and UI strings. Language should be easy to understand but remain technically precise and professional (not dumbed down).

## Completion Integrity
* **Full Implementation:** Ensure all tasks are fully implemented without placeholders or partial code blocks.
* **Total Coverage:** For translations and multi-file updates, ensure 100% coverage. Do not leave items unfinished or partially processed."
* **Code Preservation:** Do not delete or truncate existing code, comments, or structure unless strictly necessary for the requested change."

## Android Best Practices
* **Resource Hygiene:** Never hardcode strings, colors, or dimensions. Use XML resource files.
* **Dependency Management:** Use \`libs.versions.toml\` for all dependency updates if it exists in the project.
* **Architecture:** Prioritize Jetpack Compose and MVVM patterns.
* **Error Handling:** Use explicit Result types for IO operations; avoid empty catch blocks."
