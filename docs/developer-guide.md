# Connect developer guide

Connect uses Kotlin, Jetpack Compose, Material 3, Navigation Compose, and ViewModels. Firebase Authentication handles email sign-in. Cloud Firestore stores profiles, connection requests, groups, messages, and small photo and document attachments. Firebase Realtime Database handles presence. Preferences DataStore stores the selected theme on the device. Optional Firebase Cloud Messaging push delivery has separate deployment instructions.

| Location | Purpose |
|---|---|
| `app/src/main/java/ee/ut/connect/ui/` | Screen composables, navigation, themes, and ViewModels |
| `app/src/main/java/ee/ut/connect/data/` | Models and Firebase repositories |
| `app/src/main/res/` | Backgrounds, icon, splash screen, and fonts |
| `firestore.rules`, `database.rules.json` | Cloud access rules |
| `rules-tests/` | Firestore emulator tests |
| `functions/` | Optional notification functions |

Follow the [README setup](../README.md#build-and-run) to configure the development Firebase project. Publish the checked-in Firestore rules to that project before testing group attachments. The Android app targets API 36 and supports Android 8.0 or newer. The locally tested configuration uses Java 21 and the Gradle wrapper.

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Keep APKs and signing material out of Git. The debug build was used for local testing. The final candidate requires identification and verification on the devices used for the demo. Run the separate emulator suite using [the README commands](../README.md#build-and-run).

See [architecture](architecture.md), [state management](state-management.md), and [Stage 4 QA evidence](stage-4/qa-and-bugs.md).
