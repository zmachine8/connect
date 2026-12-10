# Connect

Connect is a native Android course prototype for username-based direct and group messaging without sharing a phone number. The main flow is **sign in or create an account → People → Chat → send text or an attachment**.

## Stage 4 · Test & Launch

The project timeline and learning across all course weeks and stages are summarized in [the course and project progress report](docs/course-progress-report.md).

Implemented in the current source:

- Firebase email/password registration, sign in, session-based start destination and sign out;
- Firestore profiles, connection requests and username-prefix search across registered users, with existing connections sorted first;
- connection requests, accepting or declining requests, and a user-controlled block list;
- editing your display name and unique username, with a setting to close incoming connection requests;
- group creation with existing connections and persistent group chat with photos, camera capture, location and documents;
- live Online/Offline labels for people, requests and search results, using Firebase Realtime Database presence;
- dot indicators for unread one-to-one and group conversations, cleared when the conversation is opened;
- optional Firebase Cloud Messaging push notification function source (deployment requires Blaze);
- deterministic private conversations and persistent text messages;
- camera/gallery photo selection, preview and captions;
- document sharing up to 200,000 bytes and one location fix per share action with an accuracy estimate before sending;
- selectable Warm Ember, Cool Slate, Sunny Campus, Autumn Library and Twilight Courtyard themes, with the choice saved in Preferences DataStore;
- Lato typography, a faceted launcher icon, and a branded launch screen;
- compact layouts based on available height, including keyboard insets;
- screen ViewModels, saved chat/profile drafts and attachment cache references;
- Android CI for unit tests, lint and debug builds, plus separate Firestore emulator rules tests.

Connect is a course prototype. Direct chats load the latest 30 messages. Chat history pagination, uploaded profile photos, and end-to-end encryption are outside the current scope. In-app unread indicators use Firestore listeners. Optional Android push notifications require deploying the Cloud Functions on Blaze. The invitation uses Android’s share sheet and currently has no public download link. See [integration and limitations](CONNECT-INTEGRATION.md).

## People, usernames, and groups

The People screen has Connections, Groups, and Access. Access contains Requests and Blocked tabs, with Requests selected by default. Dot indicators mark unread direct/group conversations and incoming requests. Find people searches registered usernames by prefix, with existing connections sorted before other results. New accounts choose a username during registration; existing accounts can claim one in Profile. Groups can be created before members are added. Open the Members icon in a group chat to see its members and owner. Owners can add by username and remove members there. Group chats support text, photos, camera capture, location and documents. Publish the updated Firestore rules before testing owner-only member removal or group attachments.

Profile includes display name, username, a setting to close incoming connection requests, theme selection, and Firebase password-reset email. The Firestore schema adds `/usernames/{lowercaseUsername}`, `/groups/{groupId}`, and `/groups/{groupId}/messages/{messageId}`. Publish the updated `firestore.rules` in Firebase Console before using usernames, request privacy, or group chats. The Sign In screen also links to the password reset form.

## Build and run

Use Android Studio, Android SDK API 36 and an emulator/device with Android 8.0 (API 26) or newer. The application ID is `ee.ut.connect`.

The CI uses JDK 17. JDK 21 is the locally tested command-line option; do not assume the system's newest Java version works with Gradle 8.13.

1. Clone the repository and check out the branch to review.
2. Open the repository in Android Studio and set the Gradle JDK to a supported version.
3. Check that `app/google-services.json` corresponds to the intended Firebase development project. This client configuration is present in the repository; do not replace it with service-account credentials.
4. In that Firebase project, enable Email/Password authentication and create a Firestore database.
5. Publish the repository's `firestore.rules` using Firebase Console → Firestore Database → Rules. Committing this file does not deploy it.
6. Set up Realtime Database presence as described in [presence setup](docs/presence-setup.md). This feature needs a Realtime Database instance and its rules; committing the rules file does not deploy it.
7. Deploy Firestore rules for unread dots as described in [message notifications setup](docs/message-notifications-setup.md). Push notifications are optional and require the Firebase Blaze plan.
8. Sync Gradle and run the `app` configuration.

No Firebase Cloud Storage bucket is used. Photos and documents are capped and stored as Firestore blobs. This avoids requiring a Storage billing upgrade, but usage still depends on Firebase project quotas; it is not a guarantee of unlimited free service.

Local checks on Arch Linux:

```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk \
./gradlew testDebugUnitTest lintDebug assembleDebug
```

Firestore rules tests (Node.js/npm and a compatible Java runtime are required):

```bash
cd rules-tests
npm ci
JAVA_HOME=/usr/lib/jvm/java-21-openjdk npm test
```

These tests use the `demo-connect` emulator project, not production data. They run separately from Android CI.

## Final documentation

- [User guide](docs/user-guide.md)
- [Developer guide](docs/developer-guide.md)
- [Stage 4 submission checklist](docs/stage-4/README.md)

## Stage 4 verification

The tested app changes are recorded in commit `d831f3b`. The Android unit-test, lint, and debug build tasks completed successfully in the recorded local run, and all nine Firestore emulator rules tests passed. Manual checks were carried out on an Android phone and tablet. Group camera sharing was retested successfully after the updated rules were published to the live Firebase project.

In the manual offline check, Connections briefly showed **Unavailable**, then **Offline**. Opening a direct chat displayed a Firestore host-resolution error, and the send button was unavailable. The group chat still displayed its previously loaded messages and accepted a send action on the device. Delivery to another device during the outage was not checked. Direct chat history appeared again after reconnecting.

Firebase Analytics and Crashlytics were verified in the diagnostics test build. See the [dashboard evidence](docs/stage-4/qa-and-bugs.md#analytics-and-crash-reporting).

[View Connect screenshots](docs/screenshots/)

## Architecture and state

- [Current architecture](docs/architecture.md)
- [State lifetime and recreation checks](docs/state-management.md)
- [Test procedure and evidence](docs/testing.md)

Compose renders observable state. Users and Chat use Firebase repositories. Login and Profile own Firebase operations directly in their ViewModels; repository extraction remains a maintainability improvement. Camera, pickers, location and external file opening remain at the Android/UI boundary.

## Team and workflow

Raigo Leesment, Mairon Mihkelsoo, Robin Murumets, Kermo Mätlik and Reimo Zukker.

### Stage 4 responsibilities

| Role | Member(s) |
|---|---|
| Development Lead | Raigo Leesment |
| Design Co-Leads | Mairon Mihkelsoo and Robin Murumets |
| Quality Co-Leads | Reimo Zukker and Kermo Mätlik |

Reimo also covers Product duties, including prioritizing release fixes. His Stage 4 work includes UI and theme polish, group attachments, Firestore rules verification, and device testing.

These assignments complete each member’s individual role rotation. Stage 4 has two shared roles because Product was shared in both Stages 2 and 3.

### Stage 3 responsibilities

| Role | Member |
|---|---|
| Product Co-Leads | Raigo Leesment and Kermo Mätlik |
| Design Lead | Reimo Zukker |
| Development Lead | Mairon Mihkelsoo |
| Quality Lead | Robin Murumets |

The [course and project progress report](docs/course-progress-report.md) records the team’s earlier work. Develop on feature branches, run checks, request peer review, and merge through a pull request.

### Previous stage roles

**Stage 1**

| Role | Member(s) |
|---|---|
| Product Lead | Reimo Zukker |
| Design Lead | Raigo Leesment |
| Quality Lead | Mairon Mihkelsoo |
| Development Co-Leads | Robin Murumets and Kermo Mätlik |

**Stage 2**

| Role | Member(s) |
|---|---|
| Product Co-Leads | Mairon Mihkelsoo and Robin Murumets |
| Design Lead | Kermo Mätlik |
| Quality Lead | Raigo Leesment |
| Development Lead | Reimo Zukker |

## Assets and attribution

- **Connect logo:** The faceted C artwork was generated with ChatGPT from Reimo Zukker’s design brief. Reimo adapted it for the Android launcher icon, splash screen, and sign-in screen.
- **Theme backgrounds:** The five landscape and campus illustrations were generated with ChatGPT from Reimo Zukker’s design briefs and integrated into the theme picker and app backgrounds.
- **Fonts:** Lato is used in the current UI. Licence files for Lato and the earlier Cinzel font are in [docs/font-licenses](docs/font-licenses/).

## Contact

Reimo Zukker · rzukker@outlook.com
