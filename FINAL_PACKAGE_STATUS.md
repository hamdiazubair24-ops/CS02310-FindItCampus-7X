# FindIt Campus – updated source package status

## Implemented in this package
- Up to five report photos selected from the gallery; camera can add a photo within the same limit.
- Photos are compressed off the UI thread and stored as separate Firestore documents. No Firebase Storage SDK or upload code is included.
- Signed-in students can read shared report photos in the report details screen.
- Report owners can mark an item as safely returned/resolved. They can still delete the post afterwards. Deletion also removes its attached photo documents.
- Viewers can contact the owner for either a Lost or Found report using the correct button label and email subject.
- Firestore rules for `itemPhotos` are included in `firebase/firestore.rules`.

## Checks completed in this packaging environment
- All 36 project XML files parse successfully.
- `app/google-services.json` and `firebase/database.rules.json` parse as valid JSON.
- No Firebase Storage SDK/dependency/reference exists in Java source, Gradle build files or version catalog.
- ZIP integrity is checked after packaging.

## Checks NOT completed
- Android Gradle build: blocked because Gradle 9.6.0 could not be downloaded from `services.gradle.org` (DNS/network unavailable).
- Firebase Firestore rules have not been published to the user's Firebase Console.
- Two-account/two-device photo sharing and deletion lifecycle have not been run.
- APK has not been generated.
- Real app screenshots, public GitHub URL and team-specific details are still required in the draft document and presentation.

This is an updated Android Studio source package, not a verified final SLATE submission. Do not submit it as a fully tested final package until the outstanding checks above are completed.
