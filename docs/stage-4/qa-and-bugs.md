# Stage 4 QA evidence and bug report

## Recorded results

| Check | Evidence |
|---|---|
| Android build and static checks | The recorded local run completed the unit-test, lint, and debug build tasks successfully. The app changes were committed as `d831f3b`. |
| Firestore emulator | Nine tests passed, including group attachment access and rejection of invalid or unauthorized writes. |
| Device coverage | Reimo reported the app working on a phone and tablet. Feature-by-feature results and exact OS versions were not recorded. |
| Group camera photo | Sending initially returned `PERMISSION_DENIED`. After the updated Firestore rules were published, Reimo confirmed that sending worked. |
| Network loss and recovery | Connections briefly showed Unavailable, then Offline. Direct chat reported that it could not resolve the Firestore host and Send was unavailable. Direct messages appeared again after reconnecting. Previously loaded group history remained visible, and the sender could initiate a send. Recipient delivery and later synchronization were not verified. |

[App screenshots](../screenshots/)

## Defect log

| Issue | Severity | Reproduction and result | Owner | Status |
|---|---|---|---|---|
| Group photo rejected | Major | Open a group, take a photo using the attachment menu, and tap Send. The prior live rules rejected the write. | Reimo Zukker | Resolved in the live test project by publishing the updated rules. Retest passed. |
| Direct chat offline error exposes a backend hostname | Minor | Disconnect the device, then open a direct chat. Firestore’s error is shown verbatim. Restore the network and verify history returns. | Reimo Zukker | Known limitation. Recovery observed. |
| Group send outcome while offline is unclear | Moderate | Open an already loaded group offline and tap Send. Check sender and recipient before and after reconnecting. | Reimo Zukker | Recipient verification pending. |

## Checks still needed for final QA

- Record Android versions, screen sizes, and the exact build identifier for both demo devices.
- Record results for sign-in, requests, blocking, direct and group messaging, attachments, and theme persistence. Include one denied permission and one layout check with the keyboard open.
- Record rough launch and chat loading times and any crashes during the demo rehearsal. Independent peer feedback has not been supplied.
- Verify group delivery after reconnection with a second signed-in device. Record the sender and recipient outcomes separately.

## Analytics and crash reporting

After integrating both Firebase SDKs, the local Android unit-test, lint, and debug build tasks passed. On 2 December 2026, Firebase Analytics DebugView received the custom `chat_opened` event with [`chat_type=direct`](evidence/analytics-direct.png) and [`chat_type=group`](evidence/analytics-group.png). The custom event sends only the conversation type as an app-supplied parameter. Analytics also records automatic events such as app launches and sessions.

[Crashlytics](evidence/crashlytics-test.png) received one intentional `RuntimeException` labeled `Connect Stage 4 Crashlytics test` from `MainActivity.onCreate` in version 0.1.0. This verifies crash reporting from the temporary test build. The dashboard percentages reflect the test window and do not measure release stability.

Before sharing the candidate APK, remove the temporary crash trigger, rebuild, and verify normal launch on the demo devices.
