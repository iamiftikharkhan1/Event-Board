# Event Board - A Firebase-Based Community Events App

<p align="center">
  <img src="docs/images/event-board-logo.png" alt="Event Board logo" width="18%">
</p>

<p align="center"><strong>Discover local events, share plans, and bring people together.</strong></p>

## Objective

**Event Board** is a simple Android community app for publishing and discovering upcoming events. Signed-in members can post an event image, title, category, date/time, and helpful event details. The live feed supports search by event title or category, while **My Events** allows each member to manage only the events they created.

## Overview

The project uses **Kotlin**, **XML layouts**, Firebase Authentication, and Cloud Firestore. It follows a small, standard single-activity/fragment architecture appropriate for an Android student project. The interface follows a blue high-contrast design: input text and hints are black, while primary action button labels are white.

To support a no-paid-service Firebase setup, Event Board does not use Cloud Storage. A selected event image is resized and JPEG-compressed into a small data URI that is saved with the Firestore event document. This approach is suitable for a small demo/classroom app, not a high-volume production image service.

## Features

### Account Management

- Register with a unique username, email address, password, and confirmation password.
- Reserve case-insensitive usernames using `usernames/{lowercaseUsername}`.
- Sign in with Firebase email/password authentication.
- Restore a remembered Firebase session when the app reopens.
- Send a password-reset email from the Login screen.
- Change password after confirming the current password.
- Securely log out from the navigation drawer.

### Event Management

- Add one event image, event title, category, date/time, and details.
- Preview the selected event image before sharing.
- Validate event title (2–60), category (2–30), date/time (3–40), and details (10–1024).
- JPEG-compress selected local images before saving them to Firestore.
- View only the current user's event posts in **My Events**.
- Edit event title, category, date/time, details, or image through an inline editor.
- Delete an event after a confirmation dialog.

### Discovery

- Browse a live RecyclerView feed of shared events.
- Cards display event image, title, category, date/time, author, creation date, and details.
- Search while typing by **event title** or **category**.
- Search is case-insensitive: `Music`, `music`, and `MUSIC` return the same results.
- Pull down to refresh the event feed.

### Security and Navigation

- Navigation drawer: Feed, Add Event, My Events, Change Password, and Log Out.
- Firestore security rules require authentication for all data access.
- Only the creator of an event can update or delete it.
- User profiles remain private; event cards carry only the public display username needed for the feed.

## User Workflow

### New Member

1. Open the app and select **Create an account**.
2. Enter a unique username, valid email address, password, and matching confirmation password.
3. Firebase Authentication creates the account; a Firestore transaction reserves the lowercase username.
4. The user is directed to the Event Feed.

### Signed-In Member

1. Browse the Event Feed or search by event title/category, such as Music, Workshop, Sports, or Community.
2. Open the drawer and select **Add Event**.
3. Choose a local JPG/PNG event image and enter the title, category, date/time, and details.
4. Select **Share Event** to publish it to the live Firestore feed.
5. Open **My Events** to edit or delete personal event posts.
6. Use **Change Password** or **Log Out** when needed.

## Firebase Data Design

```text
users/{uid}
  uid, username, usernameLowercase, email, createdAt

usernames/{lowercaseUsername}
  uid, username

events/{eventId}
  uid, username
  eventTitle, eventTitleLowercase
  category, categoryLowercase
  eventDate, description, eventImageBase64
  createdAt, updatedAt
```

## Architecture

- **Kotlin + XML:** Kotlin manages app behaviour; XML defines the Android UI.
- **Single Activity + Fragments:** `MainActivity` hosts the toolbar/drawer. Fragments cover Login, Register, Feed, Add Event, My Events, and Change Password.
- **Repository pattern:** `FirebaseRepository` centralizes Firebase Auth and Firestore work outside UI fragments.
- **Firebase Authentication:** Creates accounts, signs users in/out, maintains sessions, handles reset email, reauthentication, and password changes.
- **Cloud Firestore:** Stores profiles, username reservations, and event posts. Snapshot listeners keep Feed and My Events current.
- **ImageCodec:** Opens a system document picker, keeps read permission when available, reduces image size, compresses it as JPEG, and produces a Firestore-safe data URI.
- **Firestore Security Rules:** Enforce sign-in and per-event ownership at the server.

## Screenshots

> These blue images are UI mock-ups based on the implemented XML layouts. Replace them in `docs/images/` with emulator screenshots if real runtime screenshots are needed for publishing.

### Account Screens

| Login | Create Account | Change Password |
|---|---|---|
| <img src="docs/images/login.png" alt="Login screen" width="220"> | <img src="docs/images/register.png" alt="Create account screen" width="220"> | <img src="docs/images/change_password.png" alt="Change password screen" width="220"> |

### Browse and Navigate

| Event Feed and Search | Navigation Drawer |
|---|---|
| <img src="docs/images/feed.png" alt="Event feed screen" width="250"> | <img src="docs/images/drawer.png" alt="Navigation drawer" width="250"> |

### Share and Manage Events

| Add Event | My Events / Inline Edit |
|---|---|
| <img src="docs/images/create_event.png" alt="Add event screen" width="250"> | <img src="docs/images/my_events.png" alt="My events screen" width="250"> |

## Getting Started

1. Download or clone this project.
2. Open the outer **`EventBoard`** folder in Android Studio—do not open only `app`.
3. Allow Gradle sync to finish.
4. Create a Firebase project and register an Android app with this package name:

   ```text
   com.eventboard.app
   ```

5. Download the Firebase file and place it here:

   ```text
   EventBoard/app/google-services.json
   ```

6. Firebase Console → Authentication → Sign-in method: enable **Email/Password**.
7. Create a **Cloud Firestore** database in Production mode.
8. Firebase Console → Firestore Database → Rules: publish the contents of:

   ```text
   firebase/firestore.rules
   ```

9. Select an Android 7.0/API 24+ emulator or device and click **Run ▶**.

> Use the **Firestore Database Rules** editor, not Realtime Database Rules. This project uses Cloud Firestore only.

## Requirements

- Android Studio with JDK 17 support
- Android SDK/emulator or physical Android device running API 24+ (Android 7.0+)
- Internet access for Gradle and Firebase services
- Firebase project with Email/Password Authentication and Cloud Firestore enabled
- Your Firebase `app/google-services.json` file (not included in the ZIP)

## Project Structure

```text
EventBoard/
├── app/
│   ├── src/main/java/com/eventboard/app/
│   │   ├── data/       # EventPost model and Firebase repository
│   │   ├── ui/         # Activity, fragments, RecyclerView adapter
│   │   └── util/       # Image compression and view helpers
│   └── src/main/res/   # XML layouts, theme, navigation, menus, drawables
├── docs/images/        # README logo and UI mock-ups
├── firebase/
│   ├── firestore.rules
│   └── storage.rules   # Storage disabled; Firestore-only project
├── README.md
└── build.gradle.kts
```

## Testing Checklist

- [ ] Invalid registration data and duplicate usernames show clear feedback.
- [ ] Restarting while signed in opens the Event Feed.
- [ ] An event cannot be shared without image, title, category, date/time, and valid details.
- [ ] Search is case-insensitive and matches both event title and category.
- [ ] A member can edit/delete only events they created.
- [ ] Incorrect current password is rejected during password change.
- [ ] Log out returns to Login; Back does not reopen authenticated pages.

## Author

**[Your Name]**  
**[Your Roll or Student ID]**  
**[Course Name]**  
*Department of [Department Name], [Institution Name]*  
**Year:** 2026
