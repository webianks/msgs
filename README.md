[![Android Arsenal](https://img.shields.io/badge/Android%20Arsenal-HatkeMessenger-brightgreen.svg?style=flat)](https://android-arsenal.com/details/3/4991)
[![Open Source Love](https://badges.frapsoft.com/os/v1/open-source.svg?v=102)](http://www.apache.org/licenses/LICENSE-2.0)
[![License](https://img.shields.io/badge/License-Apache--2.0-brightgreen.svg)](https://github.com/webianks/msgs/blob/master/LICENCE)

# Msgs
SMS app for Android, built on the platform SMS APIs.

<img src="https://github.com/webianks/msgs/blob/master/screens/ic_launcher.png" height="128" width="128" >

# Screens
<img src="https://github.com/webianks/msgs/blob/master/screens/screen1.png" align="left" height="700" width="400" >
<img src="https://github.com/webianks/msgs/blob/master/screens/screen2.png"  height="700" width="400" >

# What it does

A small SMS app for Android, written in Kotlin. It started as a demo of Android's SMS APIs and was
modernised in 2026 for Android 17 (API 37).

- Conversation list with contact names, unread counts and search (names, numbers and message text)
- Chat view with your sent and received messages, sending status and failed-message indicator
- Send SMS, including long (multipart) messages; pick recipients from contacts
- Incoming message notifications with a "Mark as read" action
- Works as the default SMS app: handles `sms:`/`smsto:` links, shared text and "reply with message" from the phone app
- Delete messages and whole conversations; copy message text
- Back up all messages to a JSON file anywhere the system file picker reaches (device, SD card, Google Drive…) and restore it
- Jetpack Compose UI with Material 3 Expressive: expressive motion, shape-morphing buttons, segmented lists, flexible app bars, loading indicators and wavy progress
- Dynamic colour, dark theme and edge-to-edge layout

# Building

Requirements: Android Studio with JDK 17+ and the Android 17 SDK (platform 37.2, needed by Compose).

```
./gradlew :app:assembleDebug        # build
./gradlew :app:testDebugUnitTest    # unit tests
```

Receiving messages, deleting and restoring require the app to be the default SMS app; it asks for
this on first launch. Minimum Android version is 10 (API 29).

# Tech

Kotlin (AGP 9 built-in Kotlin), Gradle version catalog, Jetpack Compose with Material 3 Expressive,
AndroidX Activity and Lifecycle/ViewModel, Kotlin coroutines and Flow. Data is read directly from
the system SMS provider (`Telephony.Sms`) and kept up to date with a `ContentObserver`.

# Note
This is not meant as a full messenger replacement: MMS (pictures, group messages) is not supported yet.

# License
```
 Copyright 2017 Ramankit Singh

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
