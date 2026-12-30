# JSS 1.0.4 release checklist

Package `com.kqm.jss` · proposed version code 5 · target API 36

## Release

1. Confirm Play Console has not already used code 5 and that the signing certificate matches the registered upload key.
2. Publish the backend, admin panel and website together. In Lightsail check the running revision, health and persistent PDF mount. Keep the previous container and data backup. Verify the new admin queue before accepting deletion requests.
3. Open https://www.pathologyprasuna.com/privacy-policy and https://www.pathologyprasuna.com/delete-account in a private browser. Verify the monitored mailbox is pathologyprasuna@gmail.com. Use these URLs for the Play Console privacy policy and account deletion fields after publication.
4. Install Android SDK Platform 36 on the signing machine. With network access and the existing private signing configuration, run `apps\android\Build-JSS-Release.cmd`. The script runs tests and builds the signed APK and AAB in Downloads. Keep the keystore and passwords private.
5. Test the APK locally, then upload the AAB to internal testing. Review the Play pre-launch report and test the Play-installed app on a small phone and tablet, including Android 16, large text, gesture navigation, dark theme, rotation and 16 KB page sizes. Resolve any crashes, clipped controls or upload warnings before production.

## App access instructions for Play Console

Enter the existing reviewer email and reusable six-digit code separately in the restricted App access fields. Keep the code out of the public listing.

> Open JSS and finish onboarding. Enter the supplied email and tap Continue. Enter the reusable code supplied here, then tap Verify & Sign In. No email inbox or purchase is required. Open Library and tap Read Book on a sample. Swipe up to turn pages. Use Profile for bookmarks, reading history, settings and support.

## Declarations

- Complete Health apps under Medical Reference and Education. Describe the pathology textbooks as educational material. Avoid claims of diagnosis, prevention or treatment.
- Reconcile Data safety with production services and every SDK. Check email, name, optional profile details, user and device IDs, IP logs, purchase history, app activity, wishlists, reviews, support messages and notifications. Review purposes, sharing, optional fields, encryption and deletion. Local-only notes and bookmarks are separate from server progress.
- Check target audience, content rating including user reviews, ads declaration, listing screenshots, publisher details, rights to all content and medical claims. Use actual current screenshots and disclose the reader-only model.

## Acceptance tests

- Cold launch, onboarding, email login, invalid and valid OTP, profile, second-device conflict and replacement. Verify a normal account still has the one-device restriction.
- Home, Explore, categories, search including no results, wishlist, book details, library sync, notifications with permission allowed and denied, help, policies and publisher information.
- Open all three sample books. Check page navigation, bookmarks, notes, progress and history after closing and reopening. Test network failure and retry.
- Save a note and bookmark in a disposable account. Cancel sign-out once, then confirm. Sign into another account and check that no previous notes, library, wishlist or notifications appear.
- Test a purchased book with a disposable reader. Confirm review rules, pending moderation, approval, reporting, blocking across books and rejection. Process pending and flagged items in Admin > Reviews.
- Test deletion only with disposable accounts. Verify in-app requests appear in Admin > Customers. Verify ownership before recording an email request. Administrators must confirm the exact address before completing removal. Check old sessions stop working and profile, reading data, device links and access are removed. Retain only legally necessary financial records. Check the queue and monitored inbox daily and follow up within the published seven-business-day target.
