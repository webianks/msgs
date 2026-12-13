<img src="screens/ic_launcher.png" height="90" width="90" alt="Msgs icon">

# Msgs
A small SMS app for Android, built on the platform SMS APIs. It started as a demo of Android's SMS
APIs and was modernised in 2026 for Android 17 (API 37), with a Jetpack Compose UI in
Material 3 Expressive.

# Screens

| Inbox | Swipe right to archive | Swipe left to delete |
|:---:|:---:|:---:|
| <img src="screens/inbox.png" width="260" alt="Inbox"> | <img src="screens/swipeToArchive.png" width="260" alt="Swipe right to archive"> | <img src="screens/swipeToDelete.png" width="260" alt="Swipe left to delete"> |
| **One-tap code copy** | **Rocket send** | **Archived** |
| <img src="screens/chatWithCode.png" width="260" alt="Copy a verification code"> | <img src="screens/chatComposer.png" width="260" alt="Floating composer with the rocket send button"> | <img src="screens/archived.png" width="260" alt="Archived conversations"> |
| **New message** | **Dark theme** | **Dark chat** |
| <img src="screens/newMessage.png" width="260" alt="New message screen"> | <img src="screens/inboxDark.png" width="260" alt="Inbox in dark theme"> | <img src="screens/chatDark.png" width="260" alt="Chat in dark theme"> |

All names and messages in the screenshots are made up. The screenshots use the app's blue fallback colours; on Android 12+ the app takes its colours from your wallpaper.

# Features

**Fun bits**
- **Swipe to archive or delete.** Swipe right to archive (with Undo), swipe left to delete. The action colour fills in and its icon springs up once the swipe passes the threshold. Archived chats live under ⋮ → Archived and come back to the inbox when a new message arrives.
- **One-tap code copy.** Verification codes (OTPs) are spotted in incoming messages: copy them from a chip under the message or straight from the notification. The copy is marked sensitive so Android hides it from the clipboard preview.
- **Reply from the notification.** Notifications show the conversation (MessagingStyle) with Reply and Mark as read actions, so you can answer without opening the app.
- **Rocket send.** The send button springs in, spins and launches when you send.
- **Block a number.** From the chat menu or by long-pressing a conversation, using the phone's own block list (shared with the Phone app). ⋮ → Blocked numbers opens the system list.

**Messaging**
- Conversation list with contact names, unread counts and search (names, numbers and message text)
- Chat view with grouped bubbles, sending status and a failed-message indicator
- Send SMS, including long (multipart) messages, with a live SMS-parts counter; pick recipients from contacts
- Works as the default SMS app: handles `sms:`/`smsto:` links, shared text and "reply with message" from the phone app
- Delete messages and whole conversations; copy message text
- Back up all messages to a JSON file anywhere the system file picker reaches (device, SD card, Google Drive…) and restore it
- Fast start: the last list is cached and shown instantly while the fresh one loads

**Look and feel**
- Jetpack Compose UI with Material 3 Expressive: expressive motion, shape-morphing buttons, segmented lists, flexible app bars, loading indicators and wavy progress
- Shape-shifting avatars (Material shapes) with a pastel palette per contact
- Dynamic colour, dark theme and edge-to-edge layout

# Building

Requirements: Android Studio with JDK 17+ and the Android 17 SDK (platform 37.2, needed by Compose).

```
./gradlew :app:assembleDebug              # build
./gradlew :app:testDebugUnitTest          # unit tests
./gradlew :app:updateReadmeScreenshots    # re-render the screenshots above into screens/
```

The screenshots are rendered from the real screens with demo data by
[Paparazzi](https://github.com/cashapp/paparazzi), so no device or emulator is needed
(`app/src/test/java/com/webianks/msgs/ui/ReadmeScreenshots.kt`).

Receiving messages, deleting, blocking, replying from a notification and restoring require the app
to be the default SMS app; it asks for this on first launch. Minimum Android version is 10 (API 29).

# Tech

Kotlin (AGP 9 built-in Kotlin), Gradle version catalog, Jetpack Compose with Material 3 Expressive,
AndroidX Activity and Lifecycle/ViewModel, Kotlin coroutines and Flow. Data is read directly from
the system SMS provider (`Telephony.Sms`) and kept up to date with a `ContentObserver`. Blocking uses
`BlockedNumberContract`. Read state and archived conversations are kept on the device, because only
the default SMS app may write to the provider and it has no archive flag.

# Note
This is a demo of Android's SMS APIs, not a full messenger replacement: MMS (pictures, group
messages) is not supported.

# License
```
 Copyright 2017-2026 Ramankit Singh

 Licensed under the Apache License, Version 2.0 (the "License");
 you may not use this file except in compliance with the License.
 You may obtain a copy of the License at

 http://www.apache.org/licenses/LICENSE-2.0

 Unless required by applicable law or agreed to in writing, software
 distributed under the License is distributed on an "AS IS" BASIS,
 WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 See the License for the specific language governing permissions and
 limitations under the License.
   
 ```
