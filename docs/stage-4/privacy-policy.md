# Connect privacy notice

Draft for the Mobile Application Development course prototype. Contact Reimo Zukker at rzukker@outlook.com with privacy questions or requests.

## What Connect processes

- Firebase Authentication processes your email address and sign-in credentials for account access.
- Connect stores your display name, username, request preferences, connections, blocks, and group membership. Signed-in users can find profiles by username.
- Message content, photos, documents, and locations you choose to share are stored in Firestore. Direct chat participants and group members can access content in conversations they belong to. Messages are not end-to-end encrypted.
- When you choose to show an OpenStreetMap preview, Connect requests the map tile covering the shared location. Opening the location in an external map shares its coordinates with that map service.
- Connect uses Realtime Database for presence and Firestore for unread-message state. The app integrates Firebase Cloud Messaging and can register an installation token for push delivery.
- Theme preferences and some draft state are stored on your device. Temporary photo and document files may be cached on the device.

Camera capture and file selection happen when you choose the relevant attachment action. Location is requested when you choose to share it. Connect shares an approximate location with that conversation. Firebase Analytics records app usage events, including automatic app and session events and a custom event when a user opens a chat. The custom event sends only whether the chat is direct or group. Firebase Crashlytics collects crash diagnostics, such as stack traces and app and device information, to help investigate failures. Connect does not explicitly attach usernames, message text, files, or shared locations to those diagnostic events.

Google Firebase provides the backend services. See [Firebase privacy and security information](https://firebase.google.com/support/privacy).

The course prototype has no in-app account deletion feature or published retention schedule. Contact rzukker@outlook.com to request account or data removal. Other participants may already have copied content shared with them.
