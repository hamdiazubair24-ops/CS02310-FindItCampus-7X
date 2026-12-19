# FindIt Campus – University Lost and Found Management System

A native Android application built with **Java and XML**. Students can report lost or found belongings, browse reports, search and filter items, contact the reporter, edit or delete their own reports, and share feedback.

## Project information

- Course: Mobile Application Development (CS02310)
- App: FindIt Campus
- Section: **[ADD SECTION]**
- Instructor: **[ADD INSTRUCTOR NAME]**
- Team members and SAP IDs: **[ADD ALL TEAM MEMBERS AND SAP IDs]**
- Public GitHub repository: **[ADD PUBLIC REPOSITORY URL]**

> Replace every square-bracket placeholder before submitting. Do not invent team details or a GitHub link.

## Main features

- Animated splash screen and custom FindIt Campus launcher icon
- Separate Sign Up, Login and Forgot Password screens
- Firebase Authentication and saved login session
- Home screen with Dashboard, My Reports and Profile bottom-navigation fragments
- RecyclerView, Adapter, ViewHolder and CardView item rows
- Search by item name, location or description; Lost/Found and category filters
- Add, view, edit, resolve and delete lost/found reports
- DatePickerDialog and TimePickerDialog
- Gallery image selection, camera capture and optional online image URLs
- Glide image loading for local image URIs and online image URLs
- Firestore live report updates and user profile records
- Realtime Database feedback feature
- SharedPreferences for the notification preference
- Three-dot PopupMenu with working navigation, refresh, feedback and logout actions
- Toolbar Up and Android system Back navigation

## Technology

- Android Studio, Java and XML
- Firebase Authentication
- Firebase Cloud Firestore
- Firebase Realtime Database
- AndroidX, Material Components, RecyclerView, CameraX and Glide

## Open the project

1. Extract the ZIP file.
2. In Android Studio, choose **Open** and select the extracted `FindIt Campus` project folder (the folder containing `settings.gradle.kts`).
3. Allow Android Studio to sync Gradle. Internet is required the first time so Gradle and dependencies can download.
4. Connect an Android phone with USB debugging enabled or start an emulator.
5. Select the `app` run configuration and press **Run**.

## Firebase setup required

The project includes `app/google-services.json` for the Firebase project currently configured in the source. If you use a different Firebase project, download its Android `google-services.json` and replace the existing file.

In Firebase Console:

1. Enable **Authentication → Email/Password**.
2. Create or enable **Cloud Firestore**.
3. Create or enable **Realtime Database** in the Singapore region used by `FeedbackActivity`.
4. Publish the rules in `firebase/firestore.rules` to Firestore Rules.
5. Publish the rules in `firebase/database.rules.json` to Realtime Database Rules.

The rules files are provided for review and must be published in Firebase Console; placing them in the ZIP does not publish them automatically. Never use open test rules for a public app.

## Lab coverage map (CS02310 project guideline)

| Lab | Topic | FindIt Campus evidence |
|---|---|---|
| 1–2 | Java theory and OOP | `Item.java`, constructors, getters/setters, `ArrayList`, `HashMap`, try/catch around file and camera operations |
| 3 | Android Studio and first app | Java Activities, XML layouts, `findViewById`, click listeners and Toast feedback |
| 4 | ImageView, Intent, lifecycle and wave UI | Item images, Activity navigation, `onStart`/`onStop`, Glide and splash wave background |
| 5 | Splash, app icon, Sign Up and Sign In | `MainActivity`, adaptive launcher icon, `SignUpActivity`, `LoginActivity` |
| 6 | Bottom navigation and fragments | `HomeActivity`, `DashboardFragment`, `MyReportsFragment`, `ProfileFragment` |
| 7 | RecyclerView, ListView and ScrollView | `ItemAdapter`, `ItemViewHolder`, `item_card.xml`, feedback ListView and long-form ScrollViews |
| 8 | Intent data and SharedPreferences | Item ID extras, camera result extra and saved notification/login preferences |
| 9 | Firebase Realtime Database | `FeedbackActivity` reads and writes feedback |
| 10 | Firestore integration and live data | `FirebaseRepository` and `addSnapshotListener()` |
| 11 | Firebase Authentication | Sign up, login, auth-state check, password reset and logout |
| 12 | Firestore CRUD | Add, read, edit, delete, resolve, confirmation dialog, search and filters |

## Important limitations / checks before submission

- Gallery and camera photos are compressed and saved as separate Firestore `itemPhotos` documents, so other signed-in students can view them on their own devices. This implementation does not use Firebase Storage.
- The app's Firebase rules must be published in the correct Firebase project.
- A successful Gradle build, emulator run, physical-device run, and crash-free test must be completed in Android Studio. This workspace could not download the Gradle distribution because network access to `services.gradle.org` was unavailable.
- The submission APK, real running-app screenshots, public GitHub repository and team-specific details must be added after the app is run and verified. Do not treat sample item pictures as screenshots of the running app.

## Submission test checklist

See `docs/TESTING_CHECKLIST.md` for the step-by-step checks to perform in Android Studio and on a device.

## Draft submission materials included

The `submission_materials` folder contains a draft project document (PDF and editable DOCX), a 20-slide presentation draft, and use-case/architecture diagrams. These are working drafts, not final evidence: replace all placeholders, confirm the team details and GitHub URL, and insert real screenshots after the app has been run.

The APK is not included yet. See `submission_materials/APK_NOT_GENERATED.txt` for the reason and the Android Studio steps to generate it after a successful build.


## Shared report photos (Firebase Spark-compatible approach)
- A report can include up to five photos from the gallery or camera.
- Photos are resized/compressed to JPEG and stored as separate documents in Firestore `itemPhotos`; each is kept below the 1 MiB Firestore document limit.
- Signed-in students can read report photos; only the report owner can create or delete them.
- This implementation does not use Firebase Storage. Firestore quotas and billing limits still apply; keep images small and use the free quota responsibly.
- The report owner can mark a report as safely returned/resolved and can still delete the report and its associated photo documents afterwards.

### Firebase setup required
Publish `firebase/firestore.rules` in Firebase Console → Firestore Database → Rules. The app must use the Firestore database belonging to the Firebase project configured in `app/google-services.json`. The Realtime Database `feedback` rules are a separate feature and do not control Firestore report photos.
