# CartlogAI (Prime Apollo v4)

CartlogAI is a cutting-edge, cross-platform AR Shopping Assistant designed to bridge physical interactions with online marketplaces. By combining real-time computer vision, voice commands, and an intelligent backend system, users can seamlessly search for products across Amazon and eBay by simply pointing their camera at real-world items and using voice interactions.

## 🚀 Key Features

### Frontend (React & Vite Web App)
- **Computer Vision Engine**: Live camera feed analysis to interpret user intent. Includes **Hand Tracking & Gesture Control**, allowing users to scroll through product results simply by making a fist and moving their hand up or down.
- **Voice-Activated Commands**: Hands-free operation using natural language. Wake word detection ("Hey Cart"), search triggers ("I want this"), cross-navigation ("show wishlist", "open profile"), and quick actions ("save this", "email me the results").
- **Immersive Glassmorphism UI**: High-end overlay UI that displays side-by-side search results from eBay and Amazon directly over the camera feed, creating a seamless augmented reality experience.
- **Interactive Dashboards**: Comprehensive views for Search History, Saved Wishlists, and User Profile.
- **Floating Navigation Dock**: Quick access to Camera, History, Wishlist, and Profile screens without disrupting the flow.

### Backend (FastAPI & Agentic Architecture)
- **Multi-Agent Protocol (MCP)**: Utilizes specialized local HTTP servers for context-aware tasks:
  - **Research Agent**: Cross-references user queries with actual product release dates and availability to prevent hallucinated product searches.
  - **eBay & Amazon Agents**: Connects directly to marketplace APIs or scrapers to fetch live deals and prices.
- **Intelligent LLM Search Assistant**: Powered by OpenRouter (Gemini 2.5 Flash Lite), capable of processing multimodal input (text + base64 images) to formulate highly accurate marketplace queries.
- **RAG Memory System**: An Embedding Service securely stores and retrieves a user's conversational history, ensuring the assistant remembers context between different sessions.
- **Smart User Preferences**: Shoppers can define sizes, preferred OS, condition preferences, budget ranges, and custom notes that are automatically injected into the LLM system prompt to instantly refine searches.
- **Server-Driven UI (A2UI)**: The backend dynamically constructs UI payload formats alongside search results for flexible rendering.
- **Notification & Sharing Engine**: Users can trigger automated email reports of their marketplace findings.
- **Secure Authentication & DB**: JWT-based auth flow and SQLAlchemy-managed SQLite persistence (`app.db`).

### iOS Native App (SwiftUI)
- **Native Experience Parity**: Fully implemented native screens for Auth, History, Wishlist, and Profile management.
- **Meta Smart Glasses Integration**:
  - Engineered with the **Meta Wearables Device Access Toolkit (MWDAT)** framework.
  - **Glasses Pairing Management**: Seamlessly handle Bluetooth connections and session lifecycle.
  - **Background Audio Streaming**: Routes the glasses' microphone via Bluetooth SCO profile to feed audio to the phone.
  - **On-Device Wake-Word Detection**: Incorporates Picovoice Porcupine to detect "Hey Cart" natively on the iOS device, without requiring cloud processing.
  - **Hardware Photo Capture**: Triggers a one-shot photo via the glasses' camera, completely bypassing the phone's native camera.
- **XcodeGen Architecture**: Driven by a `project.yml` configuration ensuring consistent and reproducible `CartlogAI.xcodeproj` generation.

### Android Native App (Kotlin)
- **Feature Parity**: Full native companion app supporting Auth, Dashboard, and History.
- **Advanced Camera Controls**: Multi-lens camera-switching logic, flashlight toggles for low-light object scanning, and native speech-to-text voice searching.
- **Wearables Ready**: Structured to integrate the Android Meta Wearables DAT SDK mirroring the iOS architecture.

## 🛠 Tech Stack
- **Frontend**: React, Vite, TailwindCSS, Lucide React
- **Backend**: Python 3, FastAPI, SQLAlchemy, SQLite, OpenAI/OpenRouter (Gemini), HTTPX
- **iOS**: Swift 6, SwiftUI, AVFoundation, Picovoice Porcupine, XcodeGen
- **Android**: Kotlin, Android SDK, Gradle

---

*Designed and developed for a seamless AR-first shopping experience.*
