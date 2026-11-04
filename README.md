# ResQLink — Offline-First Disaster Management & Mesh Emergency Platform

[![Android](https://img.shields.io/badge/Platform-Android-3DDC84.svg?style=flat&logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF.svg?style=flat&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4.svg?style=flat&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Nearby Connections](https://img.shields.io/badge/Mesh%20Network-Nearby%20Connections-orange.svg)](https://developers.google.com/nearby/connections/overview)
[![License](https://img.shields.io/badge/License-Apache%202.0-lightgrey.svg)](LICENSE)

**ResQLink** is an offline-first disaster response and emergency coordination platform engineered for communication blackouts caused by earthquakes, floods, hurricanes, and infrastructure failures.

When cellular towers and internet backbones fail, ResQLink operates fully autonomously on Android devices using multi-hop Peer-to-Peer (P2P) mesh networking via Bluetooth and Wi-Fi Direct. Critical distress signals, triage vitals, hazard perimeters, and emergency maps function 100% locally without cloud dependencies.

---

## Key Capabilities

### 1. Offline SOS Beacon & Triage
* **One-Touch Beacon**: Broadcast distress signals with GPS coordinates, battery percentage, timestamp, and message.
* **Safety Countdown**: Audible cancellation window to prevent accidental emergency broadcasts.
* **Local Persistence**: Instant storage in local Room SQLite database with mesh broadcast propagation.

### 2. 100% Offline Vector Maps (MapLibre + PMTiles)
* **Zero Internet Required**: Native vector map rendering with embedded local PMTiles data.
* **GPS Tracking**: Real-time blue marker following live GPS location with persistent zoom support.
* **Hazard & Evacuation Zones**: Visual representation of danger perimeters and relief shelters.

### 3. Multi-Hop P2P Mesh Relay
* **Ad-Hoc Mesh**: Discovers and connects nearby devices via Google Nearby Connections (`P2P_CLUSTER`) and Wi-Fi Direct without internet or manual pairing.
* **Store-and-Forward**: Forwards distress alerts across peer nodes with loop deduplication and hop capping.
* **Background Daemon**: Foreground service keeps mesh discovery and relay operational during emergencies.

### 4. Offline First Aid & Medical ID
* **Emergency Guide**: Instant local access to first-aid procedures (CPR, bleeding control, burns, fractures).
* **Offline Medical Card**: Local medical telemetry and offline QR code generation for emergency responders.

---

## Architecture & Technology Stack

ResQLink follows **Clean Architecture** with **MVVM (Model-View-ViewModel)** and unidirectional data flow.

| Layer | Technologies |
| :--- | :--- |
| **Language & Platform** | Kotlin • Android SDK (minSdk 26, targetSdk 35) |
| **UI Framework** | Jetpack Compose • Material 3 |
| **Asynchronous Engine** | Kotlin Coroutines • StateFlow |
| **Dependency Injection** | Dagger Hilt |
| **Local Persistence** | Room Database (SQLite) • DataStore Preferences |
| **Mesh Networking** | Google Nearby Connections API (`P2P_CLUSTER`) • Wi-Fi Direct UDP Broadcast |
| **Offline Mapping Engine** | MapLibre Native SDK • Offline PMTiles & Vector Styles |

---

## Repository Structure

```
ResQLink/
└── app/
    ├── src/main/java/com/resqlink/app/
    │   ├── data/                 # Room DAOs, Entities, Mesh & Location
    │   ├── domain/               # Domain Models, Repositories, Use Cases
    │   ├── presentation/         # Jetpack Compose Screens (Home, Map, SOS, Analytics...)
    │   ├── di/                   # Dagger Hilt DI Modules
    │   └── service/              # SosForegroundService (Persistent Mesh Daemon)
    ├── src/main/assets/          # Offline Map PMTiles, Styles & Fonts
    └── build.gradle.kts          # App dependencies & configurations
```

---

## Building & Running from Source

### Prerequisites
* **Android Studio Ladybug (2024.2+)** or **Koala (2024.1+)**
* **JDK 17**
* **Android SDK 35**

### Build Debug APK
```bash
git clone https://github.com/Neeraj-Z/ResQLink.git
cd ResQLink
./gradlew :app:assembleDebug
```

---

## License

This project is licensed under the Apache 2.0 License.
