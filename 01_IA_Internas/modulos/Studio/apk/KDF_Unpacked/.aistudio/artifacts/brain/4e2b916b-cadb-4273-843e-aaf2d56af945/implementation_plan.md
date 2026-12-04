# Implementation Plan: KDF Studio IA - Phase 2 Improvements

## Phase 1: Foundation, UI & Navigation
- **Header Refinement**: Update top branding icon to function as the menu button (Hamburger/Logo).
- **Navigation Shortcuts**: Implement "New Chat" and "Chat History" (Share/Delete/Save) in the main interface.
- **Go-Back Navigation**: Ensure proper backstack handling (predictive back navigation) for all screens.

## Phase 2: Termux Engine Overhaul
- **Dedicated Screen**: Build a dedicated screen fully simulating a real Termux environment.
- **Terminal Features**:
    - Add control button for settings, tools, and packages.
    - Implement `agy` command trigger for 'Antigravity'.
    - Implement real-time syntax error detection with actionable resolutions in the terminal.

## Phase 3: Multi-modal Generation & Planning
- **Generar Plan Engine**: Implement a two-part planner:
    1. Technical Architecture Planning.
    2. Feature Checklist Generation.
- **Generation & Referencing**: Enhance Image, Video, and Music creation tools to accept reference files (images, audio, video, code).
- **Output Handling**: Display results (images/videos/sounds) directly in the chatbot interface with download capabilities.

## Phase 4: Interaction & Accessibility Polish
- **UI Components**:
    - Replace speech button with a small speaker icon (play/pause).
    - Refine copy/share buttons to small icons.
    - Implement context-aware suggestion buttons for file interactions.
