# LifeLink

LifeLink is an Android blood-donor and seeker app backed by Firebase, with a separate
desktop web console for administrators.

## Firebase project setup

1. Create a Firebase project and register the Android app with package name
   `com.lifelink.app`.
2. Download `google-services.json` into `app/`.
3. Enable Email/Password in **Authentication → Sign-in method** and create Firestore.
4. Register a **Web App** in the same project for the admin console.
5. After creating the first administrator in Firebase Authentication, create
   `users/{uid}` in Firestore with that account's `uid`, `email`, and `role: "admin"`.
   Do not grant the admin role through a public sign-up flow.

## Deploy Firebase rules, indexes, and functions

Install Node.js 20 and Firebase CLI, authenticate, then deploy from the repository root:

```powershell
npm install --prefix functions
npm run lint --prefix functions
firebase login
firebase deploy --only firestore:rules,firestore:indexes,functions
```

The project selected by `.firebaserc` must be the same Firebase project used by the
Android app and admin web app. Functions use the Node 20 runtime. The daily donation
reminder uses Cloud Scheduler; Firebase may require the project to use the Blaze
billing plan and to enable the Cloud Scheduler API before deployment. Review Firebase
pricing and quotas before enabling scheduled delivery.

Cloud Functions create the notification inbox records and send FCM data messages for
matching blood requests, donor responses, and fulfilled requests. Clients cannot create
notification documents directly. The reminder runs daily at 09:00 Asia/Colombo and
deduplicates reminders by donor and month. Its default interval is 120 days since the
last recorded donation; administrators can set an interval from 60 to 365 days under
**Settings**. The reminder message asks donors to confirm eligibility with a local
blood center.

## Run the Android app

Open the repository in Android Studio, sync Gradle, and run the app. Android 13+
requires notification permission; users can change notification preferences in their
profile and notification permission in Android system settings.

## Reusable Android widgets

The Java widgets live in `app/src/main/java/com/lifelink/app/widgets/`. ViewBinding is
enabled for the Android app, whose `Theme.LifeLink` uses the Material 3 theme. Reusable
XML resources use the `widget_` prefix in `app/src/main/res/layout/`. Android resource
type directories cannot be nested, so resource files stay flat and use the `widget_`
prefix rather than paths such as `layout/widgets/` or `drawable/widgets/`.
The LifeLink palette and shared dimensions are in `res/values/`; bundled Inter font
files and their SIL Open Font License are in `res/font/` and `assets/fonts/OFL.txt`.

Widgets do not access Firebase. Supply donor, request, and donation data through their
model setters (`DonorCard.setDonor`, `BloodRequestCard.setRequest`, and
`DonationHistoryCard.setDonation`) and connect user actions through the provided
listeners. Other widgets expose focused setters and callbacks for host activities or
fragments to connect navigation, data repositories, and feedback. The donor, request,
donation-history, and notification-bell widgets reuse the existing item layouts to
avoid duplicate screen resources.

Build the Android app and widget resources with `:app:assembleDebug` from Android
Studio or Gradle.

## Run the standalone admin dashboard

From `admin-web/`, create a local environment file from the example and fill in the
Firebase Web App configuration from Firebase Console:

```powershell
Copy-Item .env.example .env.local
npm install
npm run dev
```

Add the local development hostname and any production dashboard hostname to Firebase
Authentication's authorized domains. The admin console verifies `users/{uid}.role`
before loading administrative data. Donor verification/suspension/deletion and request
approval/status changes are callable Cloud Functions that enforce this role again on
the server. Hospital and application-setting writes are protected by Firestore rules.
Build the dashboard with `npm run build`.

## Firestore data model

- `users/{uid}`: account role, contact and account status.
- `users/{uid}/fcmTokens/{token}`: authenticated Android device token.
- `users/{uid}/savedDonors/{donorUid}`: private saved-donor list.
- `donors/{uid}`: donor name, blood group, district, availability, verification, and
  donation statistics.
- `donors/{uid}/private/contact`: donor phone, subject to the donor's privacy setting.
- `bloodRequests/{id}`: seeker, patient, hospital, district, units, urgency, status,
  and creation time.
- `donorResponses/{requestId}/donors/{donorUid}`: donor responses.
- `donations/{id}`: donation records used for donor history and admin reports.
- `notifications/{id}`: server-created in-app notifications and read state.
- `hospitals/{id}`: administrator-managed hospital directory.
- `settings/app`: notification preferences, application details, and reminder interval.

## Validation commands

```powershell
npm run build --prefix admin-web
npm run lint --prefix functions
```

Run the Android `assembleDebug` task from Android Studio.
