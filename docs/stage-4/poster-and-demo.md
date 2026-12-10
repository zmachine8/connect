# Connect poster and demo brief

## Poster content

**Connect · Find people by username.** Connect helps people who need to coordinate without exchanging phone numbers, such as classmates working together. Show **Find by username → Accept request → Start a chat**, with People and chat screenshots.

**Implementation.** Kotlin and Compose render the interface. Firebase Authentication handles login. Firestore stores conversation data and enforces access through rules. Realtime Database supplies presence. DataStore keeps the selected theme locally.

**Testing and fixes.** Nine Firestore emulator tests passed. Phone and tablet checks were reported. Group camera photos worked after publishing the updated rules. Direct chat recovered after a network interruption. Group delivery during an outage still needs verification.

**Privacy and limits.** Conversation access is restricted by membership rules, and location sharing is user initiated. Messages lack end-to-end encryption. Firebase Analytics verified direct and group chat events, and Crashlytics received an intentional test crash. See the [dashboard evidence](qa-and-bugs.md#analytics-and-crash-reporting).

**Notifications on Spark.** Connect shows unread dots in the app. Background Android push requires Cloud Functions on Blaze, so it is unavailable in this Spark deployment.

**Stage 4 roles.** Raigo Leesment, Development Lead. Mairon Mihkelsoo and Robin Murumets, Design Co-Leads. Reimo Zukker and Kermo Mätlik, Quality Co-Leads. Reimo also covered Product duties, implemented UI and attachment updates, and performed QA checks. Add only verified individual Stage 4 contributions to the final poster.

Use [final app screenshots](../screenshots/) in the poster layout.

## Live demo

1. On two Android devices, sign in with separate test accounts. Find the second account by username, send a request, and accept it.
2. Open the conversation and send a message. Show its arrival. Open an existing group and send a camera photo, then verify it appears on the other device.
3. Open an existing conversation online first. Turn off network access on the sender and show cached history and the connection message. Send one message, show Pending, then reconnect and check that the recipient receives it once. Repeat in a group.
4. Show the theme selector and mention the tested permissions, one fixed defect, and the Spark limit on background push notifications.
