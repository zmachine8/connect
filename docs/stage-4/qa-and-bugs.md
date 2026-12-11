# Stage 4 QA evidence and bug report

## Recorded results

| Check | Evidence |
|---|---|
| Android build and static checks | The recorded local run completed the unit-test, lint, and debug build tasks successfully. The app changes were committed as `d831f3b`. |
| Firestore emulator | Nine tests passed, including group attachment access and rejection of invalid or unauthorized writes. |
| Android emulator UI | All 11 Maestro navigation flows passed on 2 December 2026. They covered username search, direct chat identity, group attachment options, group creation cancellation, Access tabs, draft preservation, and all five themes after restart. See the [JUnit report](evidence/maestro-navigation-emulator.xml). |
| Physical devices and cross-account messaging | **Samsung Galaxy A01 Core (SM-A013G)** ran the sender batch. Both direct and group messages remained visible after restarting Connect (2/2). **Xiaomi Pad 7 (2410CRP4CG)** ran the recipient batch under the second account. Both direct and group messages were visible there (2/2). See [Samsung sender report](evidence/maestro-sender-samsung-sm-a013g.xml) and [Xiaomi recipient report](evidence/maestro-recipient-xiaomi-2410crp4cg.xml). |
| Group camera photo | Sending initially returned `PERMISSION_DENIED`. After the updated Firestore rules were published, Reimo confirmed that sending worked. |
| Network loss and recovery | Connections briefly showed Unavailable, then Offline. Direct chat reported that it could not resolve the Firestore host and Send was unavailable. Direct messages appeared again after reconnecting. Previously loaded group history remained visible, and the sender could initiate a send. Recipient delivery and later synchronization were not verified. |
| Direct and group chat states | On the final APK, both chat types showed a loading indicator, “No messages yet” for empty conversations, and “Try again” after a load error. Repeated taps on Send during an in-progress send created only one message. |
| Location sharing | “Getting location…” appeared while the app waited for coordinates. |
| Offline delivery in direct and group chat | While disconnected, the sender saw “Pending” on each outgoing test message. After the sender reconnected, the recipient received each message exactly once. |

[App screenshots](../screenshots/)

## Defect log

| Issue | Severity | Reproduction and result | Owner | Status |
|---|---|---|---|---|
| Group photo rejected | Major | Open a group, take a photo using the attachment menu, and tap Send. The prior live rules rejected the write. | Reimo Zukker | Resolved in the live test project by publishing the updated rules. Retest passed. |
| Direct chat offline error exposes a backend hostname | Minor | Disconnect the device, then open a direct chat. Firestore’s error is shown verbatim. Restore the network and verify history returns. | Reimo Zukker | Fixed in final build. |
| Group send outcome while offline is unclear | Moderate | Open an already loaded group offline and tap Send. Check sender and recipient before and after reconnecting. | Reimo Zukker | Fixed and verified. |

## Physical test devices

| Device | Android version during QA | Display diagonal | Native resolution | Maestro role |
|---|---|---:|---|---|
| Samsung Galaxy A01 Core (SM-A013G) | Android 10 | 5.3 in | 720 × 1480 px | Sender |
| Xiaomi Pad 7 (2410CRP4CG) | Android 16 | 11.2 in | 3200 × 2136 px | Recipient |

Android versions are from the test devices. Display specifications are nominal panel dimensions. [Samsung display reference](https://r2.community.samsung.com/t5/Galaxy-A/D%C3%BCnden-Bug%C3%BCne-Galaxy-A-Serisi/td-p/8160959/page/2) · [Xiaomi display specifications](https://www.mi.com/global/product/xiaomi-pad-7/specs/)

## Final APK

- **Filename:** `Connect-stage4-16a74eb.apk`
- **Source commit:** `16a74eb1f5a868739a571d192387ccb24d48aee4`
- **Verification:** Install this exact APK and confirm normal launch on both demo devices.

## Remaining QA evidence

- **Account and permissions:** Record any remaining checks for sign-in, sending and accepting requests, blocking, and denying location permission. The emulator verified the Requests and Blocked empty states. It also checked draft preservation while dismissing the keyboard. Record any additional layout observations from the physical devices with the keyboard open.
- **Attachments:** Group camera sending was retested successfully after the rules fix, and Maestro verified the four menu options. Record any outstanding recipient-side attachment checks on the final APK.
- **Demo rehearsal:** Record rough launch and chat-loading times, any crashes, and any independent feedback received.

## Analytics and crash reporting

After integrating both Firebase SDKs, the local Android unit-test, lint, and debug build tasks passed. On 2 December 2026, Firebase Analytics DebugView received the custom `chat_opened` event with [`chat_type=direct`](evidence/analytics-direct.png) and [`chat_type=group`](evidence/analytics-group.png). The custom event sends only the conversation type as an app-supplied parameter. Analytics also records automatic events such as app launches and sessions.

[Crashlytics](evidence/crashlytics-test.png) received one intentional `RuntimeException` labeled `Connect Stage 4 Crashlytics test` from `MainActivity.onCreate` in version 0.1.0. This verifies crash reporting from the temporary test build. The dashboard percentages reflect the test window and do not measure release stability.

Before sharing the candidate APK, remove the temporary crash trigger, rebuild, and verify normal launch on the demo devices.
