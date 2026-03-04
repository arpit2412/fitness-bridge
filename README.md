# fitness-bridge

Bridge Apple Fitness+ workouts to Pixel Watch / Wear OS. Auto-starts matching workouts on your watch when you begin a guided video on iPad.

```
iPad (Apple Fitness+)  ──TCP──>  Pixel Phone (Relay)  ──Wearable API──>  Pixel Watch (Workout)
```

## The Problem

If you use an iPad for Apple Fitness+ guided workouts but wear a Pixel Watch, the two ecosystems are completely walled off. Apple Watch auto-starts matching workouts when you play a Fitness+ video. Pixel Watch can't do this because it can't pair with an iPad at all.

## How It Works

Three apps work together over your local WiFi:

1. **iPad Companion** (Swift/SwiftUI) - Detects when you start a workout and sends a command over TCP
2. **Phone Relay** (Kotlin/Jetpack Compose) - Discovers the iPad via Bonjour/mDNS, receives commands, forwards to the watch via Google's Wearable Data Layer API
3. **Watch App** (Kotlin/Wear OS) - Receives commands and starts the matching workout using Health Services ExerciseClient

All communication stays on your local network. No cloud, no account, no internet required.

## Supported Workout Types

All Apple Fitness+ workout types are mapped to Wear OS equivalents:

| Apple Fitness+ | Wear OS |
|---|---|
| HIIT | High Intensity Interval Training |
| Yoga | Yoga |
| Strength | Strength Training |
| Cycling | Biking |
| Rowing | Rowing |
| Running | Running |
| Walking | Walking |
| Dance | Dancing |
| Pilates | Pilates |
| Core | Calisthenics |
| Meditation | Meditation |
| Cooldown | Stretching |
| Kickboxing | Kickboxing |
| Swimming | Swimming Pool |

Plus 35+ additional mappings for non-Fitness+ workout types. Unmapped types fall back to generic `Workout`.

## Requirements

- **iPad** running iPadOS 17+ with Apple Fitness+
- **Pixel Phone** (or any Android phone) paired with your watch
- **Pixel Watch 3** (or any Wear OS 3+ watch with Health Services)
- **Android Studio** Ladybug (2024.2+)
- **Xcode** 15+
- All devices on the **same WiFi network**

## Setup

### 1. Clone

```bash
git clone git@github.com:arpit2412/fitness-bridge.git
cd fitness-bridge
```

### 2. Build the Android Apps (Phone + Watch)

```bash
cd android-companion
```

1. Open the `android-companion/` folder in **Android Studio**
2. Wait for Gradle sync to complete (downloads all dependencies)
3. You'll see two modules: `app` (phone) and `wear` (watch)

**Install phone app:**
```bash
# Connect Pixel Phone via USB
./gradlew :app:installDebug
```

**Install watch app** (pick one method):

```bash
# Option A: ADB over WiFi (watch must have WiFi debugging enabled)
# On watch: Settings > Developer options > ADB debugging > Debug over WiFi
adb connect <watch-ip>:5555
./gradlew :wear:installDebug
```

```bash
# Option B: ADB through phone (watch connected via Bluetooth)
adb -s <phone-serial> shell am start -a com.google.android.wearable.app.DEBUG
```

After installing, open **"PW Bridge"** on the watch and grant all permissions (Body Sensors, Activity Recognition, Location).

### 3. Build the iPad App

```bash
cd ipad-companion/PixelWatchBridge
open PixelWatchBridge.xcodeproj
```

1. In Xcode, set your **Signing Team** (free Apple Developer account works)
2. If you see missing file errors, do: **File > Add Files to "PixelWatchBridge"** and add the `PixelWatchBridge/` source folder
3. Under **Signing & Capabilities**, verify **HealthKit** capability is present (add it if not)
4. Select your iPad as the target device
5. **Build & Run** (Cmd+R)
6. Grant Local Network and HealthKit permissions when prompted

### 4. Connect

1. **iPad** - Launch "PixelWatch Bridge". Status shows "Waiting for connection..." (it's advertising via Bonjour)
2. **Phone** - Launch "PixelWatch Bridge". It auto-discovers the iPad and connects. Notification shows connection status
3. **Watch** - The listener service runs automatically in the background after install

The phone dashboard should show:
- iPad: **Connected**
- Pixel Watch: **Connected**

### 5. Start a Workout

**Manual (quickest test):** Tap any workout type in the iPad app's Quick Start grid. The watch will start the matching workout within a second.

**Automatic with Shortcuts (recommended for daily use):**

1. On iPad, open the **Shortcuts** app
2. Create a new **Automation** > "When App is Opened" > select **Fitness**
3. Add action: **Open URLs** > `pixelwatchbridge://workout-detected?type=HIIT`
4. Set to **Run Immediately**

Now opening Apple Fitness+ auto-triggers the bridge. Change `HIIT` to match your workout type (`YOGA`, `CYCLING`, `RUNNING`, `STRENGTH_TRADITIONAL`, etc.)

**Automatic with HealthKit:** The app also monitors HealthKit for new workout samples. When any app writes a workout to HealthKit, the bridge detects it and maps the type automatically.

## Architecture

```
┌─────────────────┐         ┌─────────────────┐         ┌─────────────────┐
│   iPad          │         │  Pixel Phone    │         │  Pixel Watch    │
│                 │  TCP    │                 │ Wearable│                 │
│  NWListener     ├────────>│  NsdManager     │ DataLayer                │
│  (port 9876)    │  JSON   │  TcpClient      ├────────>│  Listener       │
│                 │         │  MessageClient  │         │  ExerciseClient │
│  Bonjour        │         │                 │         │                 │
│  _pwbridge._tcp │         │  Foreground     │         │  Health Services│
│                 │<────────┤  Service        │<────────┤  HR/Cal/Duration│
│  HealthKit      │ STATUS  │                 │ STATUS  │                 │
│  Shortcuts URL  │         │                 │         │                 │
└─────────────────┘         └─────────────────┘         └─────────────────┘
```

**Protocol:** Newline-delimited JSON over TCP.
```json
{"version":1,"id":"uuid","timestamp":"ISO8601","command":"START_WORKOUT","workoutType":"RUNNING","metadata":{"source":"apple_fitness"}}
```

Commands: `START_WORKOUT`, `PAUSE_WORKOUT`, `RESUME_WORKOUT`, `STOP_WORKOUT`, `PING`, `PONG`, `ACK`, `STATUS_UPDATE`, `ERROR`

## Project Structure

```
fitness-bridge/
├── android-companion/          # Android Studio project
│   ├── app/                    # Phone relay app (Kotlin)
│   │   └── src/main/java/.../phone/
│   │       ├── service/
│   │       │   ├── BridgeForegroundService.kt   # Ties everything together
│   │       │   ├── NsdDiscoveryService.kt       # Discovers iPad via Bonjour
│   │       │   ├── TcpClientService.kt          # TCP client + keepalive
│   │       │   └── WatchMessageService.kt       # Wearable Data Layer relay
│   │       ├── model/WorkoutCommand.kt          # JSON protocol model
│   │       └── ui/DashboardScreen.kt            # Compose UI
│   └── wear/                   # Watch app (Kotlin)
│       └── src/main/java/.../watch/
│           ├── service/
│           │   ├── ExerciseService.kt           # Health Services ExerciseClient
│           │   └── CommandListenerService.kt    # Wearable message listener
│           └── model/
│               ├── WorkoutCommand.kt
│               └── WorkoutTypeMapper.kt         # 50+ type mappings
├── ipad-companion/             # Xcode project
│   └── PixelWatchBridge/
│       ├── Services/
│       │   ├── NetworkBridgeService.swift        # TCP server + Bonjour
│       │   └── WorkoutDetectionService.swift     # HealthKit observer
│       ├── Models/
│       │   ├── WorkoutCommand.swift              # JSON protocol model
│       │   ├── WorkoutType.swift                 # 48 types + HK mapping
│       │   ├── ConnectionState.swift
│       │   └── WatchStatus.swift
│       ├── Views/
│       │   ├── ContentView.swift                 # Main dashboard
│       │   └── ManualWorkoutView.swift           # Workout picker
│       └── BridgeManager.swift                   # Central coordinator
```

## Troubleshooting

| Problem | Fix |
|---------|-----|
| Phone can't find iPad | Ensure same WiFi. iPad must show "Waiting for connection..." not "Disconnected". Restart the bridge if needed |
| Watch not connected | Ensure watch is paired with phone in Pixel Watch app. Update Google Play Services on both devices |
| "Another exercise is active" | End any existing workout in Google Fit or another app on the watch |
| HealthKit detection not firing | Only works on physical iPad (not simulator). Check Settings > Health > Data Access for PixelWatch Bridge |
| Connection drops mid-workout | Auto-reconnects (up to 10 attempts with backoff). Watch continues the workout independently |
| Xcode file reference errors | Remove and re-add all `.swift` files to the Xcode project |

## Testing on Emulators

You can test the full flow without physical devices:

```bash
# Start synthetic sensor data on watch emulator
adb -s emulator-5554 shell am broadcast -a "whs.USE_SYNTHETIC_PROVIDERS"
```

- iPad simulator: HealthKit is limited, but manual workout triggers work
- Phone + Watch emulators: Use Android Studio's Wear OS emulator paired with phone emulator

## Inspired By

- [WatchWitch](https://github.com/seemoo-lab/watchwitch) - Apple Watch protocol research
- [OpenPods](https://github.com/nicokosi/OpenPods) - AirPods features on Android
- [CAPod](https://github.com/nicokosi/capod) - AirPods companion for Android

## License

MIT
