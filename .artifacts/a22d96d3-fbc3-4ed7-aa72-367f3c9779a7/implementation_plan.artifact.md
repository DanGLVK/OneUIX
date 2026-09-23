# Implementation Plan - Pull Latest Upstream Changes to Compose Codebase

This plan outlines the steps to merge the latest changes from `origin/main` (v1.7.0) into the current branch, with a focus on integrating the new split Detail Panes while maintaining the custom "One UI" styling in the Compose codebase.

## Proposed Changes

### [Merge & Structural Integration]

#### [MERGE] `origin/main` into `main`
- Merge the latest upstream commits, including:
    - New features (Immersive mode QS tile, hide recents close all button, etc.).
    - Structural refactoring (Split `SystemUI.kt` and `DetailPane*` files).
    - Build system updates (AGP 9.4.0, Compose BOM 2026.08.00).

#### [MODIFY] [OneUILayout.kt](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/java/io/github/soclear/oneuix/ui/component/OneUILayout.kt)
- Ensure the custom layout component is preserved and optimized for the new version.

### [Compose Codebase Refinement]

#### [MODIFY] New `DetailPane*` files
- Upstream introduced many new split detail panes (e.g., `DetailPaneBrowser`, `DetailPaneCalendar`, etc.) using a simple `PackagePane`.
- Update all these new files to use `OneUILayout` to maintain visual consistency with the existing custom UI.

#### [MODIFY] [SettingScreen.kt](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/java/io/github/soclear/oneuix/ui/SettingScreen.kt)
- Update the navigation and pane selection logic to accommodate the newly split panes.

### [Dependency Updates]

#### [MODIFY] [libs.versions.toml](file:///home/dan2/AndroidStudioProjects/OneUIX/gradle/libs.versions.toml)
- Finalize updates to the latest available stable/preview versions:
    - `compose-bom`: `2026.09.00`
    - `agp`: `9.4.0`
    - `foundation`: `1.12.1`

## Verification Plan

### Automated Tests
- Run `./gradlew assembleDebug` to verify compilation and dependency resolution.

### Manual Verification
- Inspect the new UI categories in the app to ensure they correctly use the `OneUILayout` header and styling.
- Verify that the new "Immersive Mode" and "Hide Recents Close All" toggles are present and functional in the UI.
