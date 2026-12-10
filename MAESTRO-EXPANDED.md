# Connect expanded UI QA

This suite adds 17 Maestro flows in four batches. Extract it into the repository root and use the explicit batch paths below. The earlier three flows can coexist at the root of `.maestro/`.

## 1. Signed-in navigation and persistence · 11 flows

Use an online emulator with the current Connect APK. Sign in with an account that has an accepted connection, an existing group, no pending requests, and no blocked people. Use unique, simple fixture names visible in the lists. Set the prefix to at least two characters. Disconnect other devices or explicitly select the emulator with the Maestro CLI.

```bash
export CONTACT_NAME=Zukker CONTACT_USERNAME=zmachine CONTACT_PREFIX=zma GROUP_NAME=team
export RUN_ID="$(date +%Y%m%d-%H%M%S)"
mkdir -p docs/stage-4/evidence
maestro test -e CONTACT_NAME="$CONTACT_NAME" -e CONTACT_USERNAME="$CONTACT_USERNAME" \
  -e CONTACT_PREFIX="$CONTACT_PREFIX" -e GROUP_NAME="$GROUP_NAME" \
  --format JUNIT --output "docs/stage-4/evidence/connect-ui-${RUN_ID}.xml" .maestro/navigation/
```

This checks direct chat navigation and identity, username prefix search, the group attachment menu, canceling group creation, Requests and Blocked empty states, preserving an unsent draft when closing the keyboard via the attachment button, and persistence across a restart for each of the five themes. It changes the test device's theme and finishes each theme flow on Profile.

## 2. Sender · 2 flows

Use disposable conversations. These tests send two actual messages and check that they remain visible after stopping and reopening Connect. Use a fresh RUN_ID for every sender run.

```bash
maestro test -e CONTACT_NAME="$CONTACT_NAME" -e CONTACT_USERNAME="$CONTACT_USERNAME" \
  -e GROUP_NAME="$GROUP_NAME" -e RUN_ID="$RUN_ID" \
  --format JUNIT --output "docs/stage-4/evidence/connect-sender-${RUN_ID}.xml" .maestro/writes/
```

## 3. Recipient · 2 flows

After the sender passes, switch to a second account on a different emulator session or sign out and sign in as the recipient. The second account must be the sender's accepted contact and a member of the same group. Substitute the **sender's** name and username and keep the **same RUN_ID**. This verifies that both messages reach the second account.

```bash
maestro test -e CONTACT_NAME='Sender display name' -e CONTACT_USERNAME=sender_username \
  -e GROUP_NAME="$GROUP_NAME" -e RUN_ID="$RUN_ID" \
  --format JUNIT --output "docs/stage-4/evidence/connect-recipient-${RUN_ID}.xml" .maestro/recipient/
```

## 4. Signed-out authentication · 2 flows

Manually sign out, then run this batch. It checks empty sign-in validation and navigation from sign-in to registration and back. No credentials are needed in the scripts.

```bash
maestro test --format JUNIT --output "docs/stage-4/evidence/connect-auth-${RUN_ID}.xml" .maestro/sign-in/
```

Record device model, Android version, APK commit and the actual pass/fail results. The three original flows passed in 37 seconds. The added flows were checked against app source and still require emulator execution. The group menu check verifies the choices on screen. Actual camera capture and attachment delivery, offline recovery, and denied permissions remain separate QA scenarios.
