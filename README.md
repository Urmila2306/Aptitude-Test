# Online Aptitude Test Platform (Android Edition)

A high-fidelity, highly secure, proctored **Online Aptitude Test Platform** developed using Kotlin, Jetpack Compose, and Room local/offline data persistence. 

Designed for both candidates and administrators, this assessment suite features real-time on-device proctoring, immersive full-screen locks, auto-saving logic, detailed statistics, and custom Canvas-drawn visual analytics.

---

## 📁 Folder Structure

```
AptitudeTest/
│
├── app/
│   ├── build.gradle.kts          # App dependencies & configurations
│   ├── src/
│   │   ├── main/
│   │   │   ├── AndroidManifest.xml
│   │   │   ├── java/com/example/
│   │   │   │   ├── MainActivity.kt       # Dynamic layouts, network, and FLAG_SECURE
│   │   │   │   ├── Greeting.kt           # Test helper Composable
│   │   │   │   │
│   │   │   │   ├── data/
│   │   │   │   │   ├── model/
│   │   │   │   │   │   └── Entities.kt    # Candidates, Questions, Responses, Admin, Settings
│   │   │   │   │   ├── database/
│   │   │   │   │   │   ├── Daos.kt        # Interfaces for DB queries
│   │   │   │   │   │   ├── AppDatabase.kt # Room database instance
│   │   │   │   │   │   └── DatabaseSeeder.kt # 30 preloaded questions & settings seeder
│   │   │   │   │   └── repository/
│   │   │   │   │       └── TestRepository.kt # Repository encapsulation layer
│   │   │   │   │
│   │   │   │   ├── viewmodel/
│   │   │   │   │   └── TestViewModel.kt   # Central state machine & timer engine
│   │   │   │   │
│   │   │   │   └── ui/
│   │   │   │       ├── theme/             # Color tokens & typography
│   │   │   │       └── screens/
│   │   │   │           ├── LoginScreen.kt       # Candidate & token entry point
│   │   │   │           ├── RegisterScreen.kt    # Particulars capture & token generator
│   │   │   │           ├── InstructionsScreen.kt # Exam regulations & rule acknowledger
│   │   │   │           ├── ExamScreen.kt        # Assessment sheet, timer, palette, proctoring
│   │   │   │           ├── ResultScreen.kt      # Accuracies, performance canvas chart, reviews
│   │   │   │           ├── AdminLoginScreen.kt  # Pre-filled access for admin
│   │   │   │           └── AdminScreen.kt       # Live statistics, CSV importer, configurations
│   │   │   └── res/
│   │   │       ├── drawable/
│   │   │       │   └── banner_logo.jpg     # Generated high-tech banner graphic
│   │   │       └── values/
│   │   │           └── strings.xml         # Contains app launcher label
│   │   └── test/                           # JVM Robolectric and screenshot testing suite
│   └── proguard-rules.pro
│
├── metadata.json                 # AI Studio Project metadata
├── settings.gradle.kts           # Root build definition
└── README.md                     # Documentation
```

---

## 🔒 Security & Proctoring Features

To deter cheating, this Android assessing environment implements deep-level proctoring rules:
1. **Focus Loss Detection (System-Wide)**: Uses the Android lifecycle events to capture when the application goes to the background (`ON_PAUSE`). Minimizing the app, switching tasks, opening notifications, or locking the device increments the warning counters.
2. **Text Capture Prevention (`FLAG_SECURE`)**: Automatically injects `WindowManager.LayoutParams.FLAG_SECURE` into the Window during the active exam screen. This disables screenshotting and screen recording across the OS level.
3. **No Copy/Selection**: All questions and option texts are rendered in standard unselectable Composables, completely eliminating Copy, Cut, Paste, and Text Selection.
4. **Alphanumeric Unique Tokens**: Generates unique, single-use candidate tokens during registration. Re-using a submitted token is blocked to prevent duplicate entries.
5. **Back Button Hijacking**: Overrides system back presses using Jetpack Compose's `BackHandler`. Pressing back triggers an urgent alert; proceeding submits the exam immediately.

---

## 🧠 Preloaded Aptitude Questions (30 MCQs)

The platform seeds a comprehensive 30-question assessment spanning three core domains:
*   **Quantitative Aptitude** (Arithmetic, work-time, speed-distance, ratios, simple interest)
*   **Logical Reasoning** (Sequences, coding-decoding, directions, blood relations, syllogisms)
*   **Verbal Ability** (Synonyms, antonyms, spelling, idioms, grammar)

---

## 💻 Tech Stack & Architecture

*   **Jetpack Compose**: Modern declarative UI design.
*   **Room Database**: High-speed offline-first SQLite persistence.
*   **KSP (Kotlin Symbol Processing)**: Fast compile-time database code generation.
*   **MVVM Architecture**: Strict separation of concerns (Model, View, ViewModel, Repository).
*   **Kotlin Flows & StateFlows**: Reactive state-driven rendering.

---

## ⚙️ Installation & Deployment

### 1. Prerequisites
*   Android Studio Ladybug (or newer)
*   JDK 17 or above
*   Android SDK Platform 34+

### 2. Running Locally
1.  Clone this project.
2.  Open the project directory in Android Studio.
3.  Let Gradle sync finish.
4.  Run on any physical device or virtual emulator (API Level 24+).

### 3. Demo Credentials
*   **Admin Email**: `admin@test.com`
*   **Admin Password**: `admin123`
*(Demographic statistics, csv parsing, and settings toggles are immediately accessible on sign-in).*

---

## 🛠️ Troubleshooting

*   **Firebase Integration**: To connect this platform to a live cloud database (Firebase Firestore), uncomment the `firebase-firestore` block in `/app/build.gradle.kts` and place your registered `google-services.json` inside the `/app/` directory.
*   **Warnings submitted the test too quickly**: Access the **Admin Portal**, navigate to **Proctor Config**, and increase **Maximum Warnings Allowed** or toggle off **Force Instant Terminate**.
