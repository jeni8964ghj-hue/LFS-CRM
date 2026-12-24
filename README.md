# LSP CRM – Android WebView app

This Android project opens the live CRM website at **https://oneservepoint.com/**. It does not duplicate or replace your website/backend.

## What is included
- Android app project ready to upload to GitHub.
- The supplied green/blue logo is used as the Android launcher icon.
- Android document picker support for the CRM's `<input type="file" multiple>` controls.
- Multiple PDF, image, and office-document selection is supported by Android's system picker.
- HTTPS-only WebView access to `oneservepoint.com`.

## Document permission behavior
The app uses Android's system document picker (`ACTION_OPEN_DOCUMENT`). Android grants access only to the files the user selects, so broad storage permissions such as `READ_EXTERNAL_STORAGE` or `MANAGE_EXTERNAL_STORAGE` are intentionally not requested. This is the safer Android-supported way to upload documents.

## Build APK using GitHub
1. Create a new GitHub repository.
2. Upload all files and folders from this project.
3. Open the repository's **Actions** tab.
4. Run **Build Android APK** (or push to the `main` branch).
5. Open the completed workflow run, then download the **LSP-CRM-debug-apk** artifact.
6. Install the APK on your Android phone. Android may ask you to allow installation from the browser/file manager.

## Important: backend/document upload
The uploaded HTML currently sends selected files as Base64 JSON to a relative endpoint named `api.php` (`API_URL = "api.php"`). The HTML itself does not contain the server-side `api.php` implementation. Therefore this Android project fixes the Android file chooser/selection bridge, but cannot verify or repair Google Drive / Google Sheets storage behavior without the matching `api.php` (or Apps Script backend) source and its deployment URL.

Before building, confirm that `https://oneservepoint.com/api.php` is the correct live endpoint and that the API is deployed on the same domain. If the CRM HTML and API are hosted at different URLs, update `API_URL` in the website HTML and redeploy it.

The web page's file inputs currently allow up to 25 files and 15 MB total. Base64 encoding increases request size by roughly one third, so the backend must accept the resulting payload size and save each file successfully. Test with a small PDF and image first.

## App details
- App label: LSP CRM
- Package: `com.oneservepoint.crm`
- Version: 1.0
- Website: `https://oneservepoint.com/`

The original HTML supplied for this task is retained in `web/` as a reference copy. The APK loads the live website so updates published to the website appear in the app without rebuilding the APK.


## Storage permission behavior (updated)
When Staff selects Upload Document, the app requests the Android media/storage permissions supported by the device, then opens the system document picker. Android 13+ uses media permissions; Android 12 and below uses READ_EXTERNAL_STORAGE. Android's system document picker still controls access to each selected PDF/document. A broad all-files permission is intentionally not requested because Android does not require it for this upload flow.
