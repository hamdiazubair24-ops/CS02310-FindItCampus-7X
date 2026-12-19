# FindIt Campus – shared photos without Firebase Storage

This version does not use Firebase Storage. It stores compressed JPEG data in Firestore documents in `itemPhotos`. Up to five photos are selected for a report. The app compresses each image to a maximum target of 420 KB before Base64 encoding.

## Required one-time Firebase action
1. Open Firebase Console for the project matching `app/google-services.json`.
2. Open Firestore Database → Rules.
3. Replace the rules with the contents of `firebase/firestore.rules` and Publish.
4. Keep Realtime Database feedback rules separate; do not paste Firestore rules into Realtime Database.

## Important limits
- Firestore has a 1 MiB maximum document size. Each photo is stored separately and compressed before upload.
- Firestore free quota is limited. Many large photos can use quota quickly; the app therefore limits each report to five compressed photos.
- This is a free-tier-compatible design, not unlimited free hosting. Monitor Firestore usage in Firebase Console.
- Existing reports that used local phone URIs cannot magically transfer those files to Firestore. Edit those reports and select the photos again to share them with other devices.

## Report lifecycle
The report owner can mark an item as Resolved after confirming safe return. The Delete my report button remains available to the owner after resolution. Deleting a report also deletes its associated `itemPhotos` documents.
