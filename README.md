# JobPilot AI - Full Auto Job Application Agent

An Android AI agent app that automatically applies to jobs in the background using its own browser. Like Meta AI, but its main job is job application automation.

## 🎯 Features

- **Chat Interface** - Talk to JobPilot like Meta AI/WhatsApp
- **Agent Live View** - Watch the agent apply to jobs in real-time (WebView + PIP mode)
- **Job Search** - Multi-source job search (Naukri, Indeed, LinkedIn, Workday, Foundit)
- **Application Tracker** - Dashboard with stats, status tracking, Workday Job IDs
- **Profile Vault** - Complete editable profile with resume, skills, answers bank, agent settings
- **Background Service** - Foreground service with WebView for headless automation
- **AI Scoring** - NVIDIA NIM (Llama 3.1 8B) for job match scoring
- **Auto-Apply** - "Apply to 30 jobs" and it handles everything

## 🏗️ Architecture

```
JobPilotAI/
├── app/                          # Android App (Kotlin + Jetpack Compose)
│   ├── src/main/java/com/jobpilot/ai/
│   │   ├── data/                 # Data Layer (Room, Retrofit, Repository)
│   │   ├── domain/               # Domain Layer (Models, Repository Interfaces, UseCases)
│   │   ├── presentation/         # Presentation Layer (ViewModels, Compose Screens)
│   │   ├── service/              # Foreground Service, WebView Manager, Agent Controller
│   │   ├── di/                   # Hilt Dependency Injection Modules
│   │   └── util/                 # Utilities
│   └── src/main/res/             # Resources (XML, Drawables, Values)
├── backend/                      # Python FastAPI Backend
│   ├── main.py                   # API Server
│   ├── requirements.txt          # Python Dependencies
│   └── Dockerfile                # Container Configuration
├── docker-compose.yml            # Full Stack Deployment
└── build-apk.sh                  # Build Script
```

## 🛠️ Tech Stack

### Android App
- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3
- **Architecture**: MVVM + Clean Architecture
- **Navigation**: Navigation Compose
- **Database**: Room
- **Network**: Retrofit + OkHttp
- **Background**: Foreground Service + WorkManager
- **Browser**: Android WebView + JavaScript Interface
- **Images**: Coil
- **DI**: Hilt
- **AI**: NVIDIA NIM API (meta/llama-3.1-8b-instruct)

### Backend
- **Framework**: FastAPI
- **Database**: PostgreSQL (production) / In-memory (dev)
- **Cache**: Redis
- **Container**: Docker + Docker Compose

## 🚀 Quick Start

### Prerequisites
- Android Studio Hedgehog+ (or command line tools)
- JDK 17+
- Python 3.11+ (for backend)
- Docker & Docker Compose (optional)

### Build Android App

```bash
cd JobPilotAI
chmod +x build-apk.sh
./build-apk.sh
```

The debug APK will be at `app/build/outputs/apk/debug/app-debug.apk`

### Run Backend

```bash
cd backend
pip install -r requirements.txt
uvicorn main:app --reload --port 8000
```

Or with Docker:
```bash
docker-compose up -d
```

Backend will be available at `http://localhost:8000`

### Install on Device

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## ⚙️ Configuration

### NVIDIA NIM API Key

Edit `app/src/main/java/com/jobpilot/ai/di/NetworkModule.kt`:

```kotlin
private const val NIM_API_KEY = "YOUR_NVIDIA_NIM_API_KEY"
```

Get your API key from: https://integrate.api.nvidia.com/

### Default Profile

The app comes pre-configured with a default profile (Imran Basha - Java Backend Developer). Edit in Profile Vault screen.

### Agent Settings

Configure in Profile Vault → Agent Settings:
- Daily application limit (default: 30)
- Max per site (default: 10)
- Minimum match score (default: 70%)
- Auto mode vs Ask-me mode
- Enabled job sites
- Headless mode
- Delay between applications

## 📱 Screens

### 1. Chat Screen (Home)
- Meta AI-like chat interface
- Quick suggestion chips
- Voice input support
- "Apply to jobs" triggers auto-apply

### 2. Agent Live Screen
- Real-time WebView of agent browser
- Status card with progress
- Pause/Resume/Stop controls
- Log feed with timestamps
- PIP mode support

### 3. Jobs Screen
- Search + filters (location, role, salary, remote)
- Job cards with match score (green/yellow/red)
- Source badges (Naukri/Indeed/Workday)
- Apply/Save buttons

### 4. Tracker Screen
- Dashboard cards: Applied/Interview/Rejected/Pending
- Status tabs
- Workday Job ID tracking
- Click for full details + JD + Resume used

### 5. Profile Vault Screen
- Editable personal info, skills, projects, links
- Resume upload (PDF)
- Answers bank editor
- Agent settings panel

## 🔧 Background Agent Flow

```
User: "Apply to 30 Java jobs today"
        ↓
ChatViewModel → StartAutoApplyUseCase
        ↓
AgentForegroundService (Foreground Service + WakeLock)
        ↓
AgentWebViewManager (Hidden WebView)
        ↓
Loop for each job:
  1. Navigate to job URL
  2. Wait for page load
  3. Click "Apply" button
  4. Fill form (name, email, CTC, notice, resume)
  5. Submit
  6. Log result
  7. Delay (configurable)
```

## 🌐 API Endpoints

### Jobs
- `POST /api/jobs/search` - Search jobs
- `GET /api/jobs/{id}` - Get job details
- `GET /api/jobs/sources` - Get supported sources

### Profile
- `GET /api/profile` - Get profile
- `POST /api/profile` - Save profile

### Applications
- `GET /api/applications` - List applications
- `GET /api/applications/stats` - Get stats
- `PATCH /api/applications/{id}/status` - Update status

### AI
- `POST /api/ai/score-match` - Score job match
- `POST /api/nim/chat` - NVIDIA NIM chat proxy

### Agent
- `POST /api/agent/auto-apply` - Start auto-apply
- `GET /api/agent/session/{id}` - Get session status
- `GET /api/agent/logs` - Get agent logs

## 📦 Project Structure Details

### Data Layer
```
data/
├── local/
│   ├── dao/           # Room DAOs
│   ├── entity/        # Room Entities
│   ├── converter/     # TypeConverters
│   └── JobPilotDatabase.kt
├── remote/
│   ├── api/           # Retrofit Interfaces
│   ├── model/         # API Models
│   └── datasource/    # Remote DataSources
└── repository/        # Repository Implementations
```

### Domain Layer
```
domain/
├── model/             # Domain Models
├── repository/        # Repository Interfaces
└── usecase/           # UseCases
```

### Presentation Layer
```
presentation/
├── chat/              # Chat Screen + ViewModel
├── agentlive/         # Agent Live Screen + ViewModel
├── jobs/              # Jobs Screen + ViewModel
├── tracker/           # Tracker Screen + ViewModel
├── profile/           # Profile Screen + ViewModel
└── common/            # Navigation, Shared Components
```

## 🔐 Permissions Required

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />
<uses-permission android:name="android.permission.WAKE_LOCK" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
<uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />  <!-- PIP -->
```

## 🎨 Customization

### Themes
Edit `app/src/main/res/values/themes.xml` and `colors.xml`

### Default Profile
Modify `ProfileEntity.kt` default values

### Job Sources
Add new sources in `JobRemoteDataSource.kt` and `AgentController.kt`

### AI Prompts
Customize scoring prompts in `JobRepositoryImpl.kt`

## 🐛 Troubleshooting

### Build Issues
```bash
# Clean and rebuild
./gradlew clean assembleDebug

# Invalidate caches (Android Studio)
File → Invalidate Caches / Restart
```

### WebView Not Loading
- Check internet permission
- Verify `android:usesCleartextTraffic="true"` in Manifest
- Check WebView ChromeClient implementation

### Background Service Killed
- Ensure Foreground Service notification is showing
- Check battery optimization settings
- Verify `FOREGROUND_SERVICE_DATA_SYNC` permission

### NIM API Errors
- Verify API key in NetworkModule
- Check network connectivity
- Review NIM API rate limits

## 📄 License

MIT License - Feel free to use and modify.

## 🤝 Contributing

1. Fork the repository
2. Create feature branch
3. Commit changes
4. Push to branch
5. Open Pull Request

## 📞 Support

For issues and questions, please open a GitHub issue.

---

**Built with ❤️ for job seekers everywhere**