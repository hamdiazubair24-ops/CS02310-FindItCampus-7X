# FindIt Campus – project status

This package contains source-code changes for the remaining app features. It is **not certified as a final submission** until the Android build, Firebase deployment and real-device tests listed below pass.

## Changes included in this package
- Up to five gallery photos can be selected for one Lost/Found report; the camera flow can add another photo within the same five-photo limit.
- Selected photos are compressed to JPEG (target maximum 420 KB each) and stored as separate Firestore `itemPhotos` documents. No Firebase Storage SDK or Storage upload is used.
- Signed-in students can read the photo documents; only the owner can create/delete their report photos under the supplied Firestore rules.
- Item details loads and displays the report's shared Firestore photos.
- Deleting a report removes its photo documents first, then the report.
- The owner can confirm that an item has been safely returned and mark the report `Resolved`. The owner can still delete the post afterwards; a confirmation dialog explains that all attached photos will also be deleted.
- Existing report edit, feedback, menu, navigation and notifications code has been retained.

## Required external steps (cannot be performed from this ZIP)
1. Open the project in Android Studio and allow Gradle sync to finish.
2. Publish `firebase/firestore.rules` in the Firestore Rules tab of the Firebase project matching `app/google-services.json`. Do not paste these rules into Realtime Database.
3. Test with two different signed-in accounts/devices: account A creates a report with several photos; account B opens it and sees all photos; account A marks it resolved and then deletes it; account B can no longer see the report.
4. Test all sign-up/login/logout, feedback, CRUD, navigation, menus, filters, image URL, gallery, camera and notification paths.
5. Generate the debug/release APK after a successful build.
6. Replace placeholders in the project document and slides with verified team details, real app screenshots and the public GitHub URL.
7. Push the project to the required public GitHub repository and confirm each team member's commits.

## Build verification
A build has **not** been certified in this preparation environment. The Gradle wrapper requires Gradle 9.6.0 from `services.gradle.org`; the previous attempt failed because that host could not be reached. Do not assume compilation or runtime success until Android Studio completes a build.

## Known limits
- Firestore free quota is limited; this approach avoids Firebase Storage but does not provide unlimited free image hosting. Keep photos compressed and monitor Firestore usage.
- Existing records that only contain local `content://` image URIs cannot be shared with other devices automatically. Edit those reports and select the photos again.
- Notifications in the current app are foreground/home-screen notifications, not reliable background push notifications.
- Project document, slides, APK, screenshots and GitHub information remain drafts/placeholders until completed by the team.
