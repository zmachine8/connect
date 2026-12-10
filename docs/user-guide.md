# Connect user guide

Connect is an Android messaging prototype for finding people by username and chatting without exchanging phone numbers. Use the APK provided for the course demo on Android 8.0 or later.

1. Open Connect. Create an account with an email address, password, display name, and unique username, or sign in with an existing account.
2. On **People**, search for a username and send a connection request. The recipient opens **Access → Requests** and accepts it. The connection appears under **Connections**.
3. Tap the connection to open a direct chat. Write a message or tap **+** for **Photos**, **Camera**, **Location**, or **Document**. Preview a photo or document before sending. Location sharing asks for permission, gets a fresh fix, and shows its estimated accuracy before you share. Tap **Show OpenStreetMap preview** on a location message to load its map in the chat. Documents can be up to 200,000 bytes.
4. To chat as a group, open **Groups** and create a group. Open its chat and tap the **Group members** icon in the top bar. The owner can add members by username and remove them there. The group uses the same attachment menu as direct chat.
5. In **Profile**, edit your display name or username, set whether you accept new requests, or choose a theme. To block someone, use the three-dot menu. Review blocked users under **Access → Blocked**.

Use **Forgot password?** next to **Create account** on Sign In to request a reset email.

Chats can show saved history during a network interruption. **Pending** indicates a local message awaiting Firestore confirmation. If the chat cannot load, reconnect and tap **Try again**.

See the [app screenshots](screenshots/).
