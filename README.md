# 🚀 V2Ray Turbo

### A Modern Android VPN Client Powered by Xray Core

\<p align="center">
&#x20; \<strong>Fast. Modern. Powerful.\</strong>
\</p>

\<p align="center">
&#x20; A modern Android VPN application built with Kotlin, Jetpack Compose, and the powerful Xray Core engine through libXray.
\</p>

\<p align="center">
&#x20; \<img src="[https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge\&logo=android\&logoColor=white)" alt="Android"/>
&#x20; \<img src="[https://img.shields.io/badge/Language-Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white](https://img.shields.io/badge/Language-Kotlin-7F52FF?style=for-the-badge\&logo=kotlin\&logoColor=white)" alt="Kotlin"/>
&#x20; \<img src="[https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge\&logo=jetpackcompose\&logoColor=white)" alt="Jetpack Compose"/>
&#x20; \<img src="[https://img.shields.io/badge/Core-Xray-00AEEF?style=for-the-badge](https://img.shields.io/badge/Core-Xray-00AEEF?style=for-the-badge)" alt="Xray Core"/>
\</p>

---

## ✨ Overview

**V2Ray Turbo** is a modern Android VPN client designed to make managing and connecting to Xray-powered proxy servers simple, intuitive, and efficient.

Built with modern Android technologies and powered by **Xray Core via libXray**, the application combines a clean user interface with powerful connection management and network testing tools.

Whether you want to manage multiple server configurations, test connection latency, or monitor network performance, V2Ray Turbo brings everything together in one application.

## ⚡ Features

- **Modern Dashboard** — A clean interface for managing your VPN connection and monitoring network activity.
- **Multi-Protocol Support** — Support for popular proxy protocols and configurations.
- **Server Management** — Import, organize, select, and manage server profiles.
- **Ping Testing** — Test server connectivity and latency, compare results, and sort configurations by response time.
- **Speed Test** — Measure download speed, upload speed, ping, and jitter through an active VPN connection.
- **Real-Time Network Monitoring** — Monitor upload and download activity while connected.
- **Quick Settings Tile** — Connect or disconnect directly from Android Quick Settings.
- **Connection Notifications** — Persistent VPN notification with connection status and network speed information.
- **Modern UI** — Built with Jetpack Compose and a custom dark visual design.

## 🌐 Supported Protocols

| Protocol       | Support |
| -------------- | ------- |
| VMess          | ✅       |
| VLESS          | ✅       |
| Trojan         | ✅       |
| Shadowsocks    | ✅       |
| SOCKS / SOCKS5 | ✅       |
| HTTP / HTTPS   | ✅       |

### Supported Transports & Security

The application includes support for multiple Xray transport and security configurations, including:

- TCP / RAW
- WebSocket
- gRPC
- XHTTP
- TLS
- Reality

Actual compatibility depends on the protocol, transport, security settings, and Xray Core capabilities.

## 📱 Screenshots

\<p align="center">
&#x20; \<i>Screenshots coming soon.\</i>
\</p>

\<!-- Add your screenshots to the screenshots/ directory and replace the placeholders below.

\<p align="center">
&#x20; \<img src="screenshots/dashboard.png" width="220"/>
&#x20; \<img src="screenshots/profiles.png" width="220"/>
&#x20; \<img src="screenshots/speed-test.png" width="220"/>
&#x20; \<img src="screenshots/settings.png" width="220"/>
\</p>
\-->

## 🛠️ Built With

V2Ray Turbo is developed using modern Android development technologies.

| Technology               | Purpose                                    |
| ------------------------ | ------------------------------------------ |
| Kotlin                   | Primary programming language               |
| Jetpack Compose          | Modern declarative UI                      |
| Material 3               | UI components                              |
| MVVM                     | Application architecture                   |
| Kotlin Coroutines & Flow | Asynchronous operations and reactive state |
| Room Database            | Local profile storage                      |
| Android VPN Service      | VPN tunnel integration                     |
| Xray Core / libXray      | Proxy engine                               |

## 🏗️ Project Architecture

The application follows a modular architecture with clear separation of responsibilities.

```text
V2RayTurbo/
├── app/
│   ├── src/
│   │   └── main/
│   │       ├── java/
│   │       │   └── reza/bz/v2rayturbo/
│   │       │       ├── core/
│   │       │       ├── data/
│   │       │       ├── domain/
│   │       │       ├── feature/
│   │       │       ├── platform/
│   │       │       └── ui/
│   │       ├── res/
│   │       └── AndroidManifest.xml
│   └── libs/
│       └── libXray.aar
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

*The directory tree above illustrates the main architectural areas; exact contents may vary between versions.*

## 📥 Installation

### Download APK

1. Open the [Releases](https://github.com/Reza-Bakhshzaei/V2RayTurbo/releases) page.
2. Download the latest APK.
3. Install it on your Android device.
4. Import your server configurations and connect.

**Note:** Android may ask you to allow installation from unknown sources when installing an APK downloaded from GitHub.

## 🔧 Build From Source

### Requirements

- Android Studio
- JDK compatible with the project Gradle configuration
- Android SDK
- Git

### Clone the repository

```bash
git clone https://github.com/Reza-Bakhshzaei/V2RayTurbo.git
cd V2RayTurbo
```

### Build the application

On Windows:

```powershell
.\gradlew.bat assembleDebug
```

On Linux / macOS:

```bash
./gradlew assembleDebug
```

The generated APK will be available under:

```text
app/build/outputs/apk/debug/
```

**libXray dependency:** The project requires the compatible libXray AAR in `app/libs/`. Make sure the required library is available before building. Follow the applicable libXray licensing and distribution requirements.

## 🔐 Privacy & Security

V2Ray Turbo is designed to establish VPN connections through the Android VPN Service API and Xray Core.

- Server configurations are managed locally by the application.
- VPN traffic is routed according to the active Xray configuration.
- Connection and network statistics are used to display connection information.

Please review the source code and the dependencies before using the application in sensitive environments.

## 🗺️ Roadmap

Planned improvements and potential future features:

- [ ] Enhanced subscription management
- [ ] Improved connection diagnostics
- [ ] Advanced routing controls
- [ ] VPN tethering support
- [ ] Additional network monitoring tools
- [ ] Further UI and performance improvements

## 🤝 Contributing

Contributions, bug reports, feature requests, and suggestions are welcome!

If you want to contribute:

1. Fork this repository.
2. Create a feature branch.
3. Make your changes.
4. Submit a Pull Request.

For major changes, please open an Issue first to discuss your proposal.

## 🐛 Issues & Feedback

Found a bug or have an idea?

[Open an Issue](https://github.com/Reza-Bakhshzaei/V2RayTurbo/issues)

Please include:

- Android version
- Application version
- Steps to reproduce the issue
- Relevant logs, if available

## 📄 License

The project's license and redistribution terms should be specified before publishing. Please also review the licenses of Xray Core, libXray, and all bundled dependencies.

## 👨‍💻 Author

**Reza Bakhshzaei**

Developer of V2Ray Turbo.

- GitHub: [@Reza-Bakhshzaei](https://github.com/Reza-Bakhshzaei)

---

\<p align="center">   \<strong>V2Ray Turbo\</strong>   \<br/>   \<i>Take control of your connection.\</i> \</p>

\<p align="center">   ⭐ If you find this project useful, consider giving it a star! \</p>
