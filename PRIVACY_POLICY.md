# FrameShift Privacy Policy

**Last updated:** December 26, 2026
**Applies to:** FrameShift for Android, version 2.0 (`com.aistudio.frameshift.qvrtxk`)

> **The short version:** FrameShift is a local-only app. It has no account system, holds no `INTERNET` permission, makes no network requests, and contains no ads, analytics, or tracking. Your photos and videos never leave your device unless *you* choose to save or share a converted file. We collect no personal data, sell nothing, and share nothing.

## 1. Who we are

FrameShift is an Android app for viewing and converting videos and images (e.g. MOV, HEIC/HEIF and MP4 to MP4, and HEIC/HEIF to JPEG, PNG, or WebP) directly on your device, with hardware-accelerated transcoding and custom export presets.

Questions about this policy can be sent to [priyanshurathod.22.cse@iite.indusuni.ac.in](mailto:priyanshurathod.22.cse@iite.indusuni.ac.in).

## 2. Information the app processes on your device

To provide its features, FrameShift processes the following information **locally on your device only**:

- **Media files you choose.** Using Android's system photo picker (up to 20 items at a time), the system document picker, or files you open or share into FrameShift from another app. Chosen files are copied into FrameShift's private internal storage so they can be viewed and converted. FrameShift does not browse your media library and does not request broad storage or media permissions.
- **File metadata.** Names, formats, dimensions, duration, codec, frame rate, bitrate, size, and image EXIF information (such as orientation and camera settings) are read on your device to display media information and to perform conversions and generate thumbnails.
- **Conversion history and presets.** A local record of jobs you run (source and output file names and formats, sizes, timestamps, settings used, status and progress) and any custom export presets you create.
- **App preferences.** Settings such as theme, hardware acceleration, default output formats and quality, "preserve metadata", and "auto-save to gallery".
- **Files FrameShift creates.** Thumbnail images (in the app cache), working copies of imported media, and converted output files, all stored in the app's private storage. Converted files are additionally saved to your gallery (in `Pictures/FrameShift` or `Movies/FrameShift`) only when you tap Save, or when you have turned on the auto-save option.

### About metadata in converted files

If "Preserve metadata" is enabled (it is on by default; you can turn it off in Settings or for an individual job), some EXIF metadata from source images — including camera make and model, capture settings, date/time, and GPS location tags if they are present in the original file — may be copied into the JPEG files FrameShift creates on your device. Please review this setting before sharing converted files publicly.

## 3. Permissions

FrameShift's own manifest declares no storage, location, camera, or network permissions. File access happens through the Android system pickers, which grant access only to the items you select. The final merged manifest also includes `ACCESS_NETWORK_STATE` and `WAKE_LOCK`, contributed automatically by the AndroidX/Media3 libraries the app is built with; the wake lock is used so that playback and conversions are not interrupted by the device sleeping. FrameShift holds no `INTERNET` permission and makes no network requests of any kind.

## 4. How information is used

Information processed on your device is used solely to operate FrameShift's features for you: displaying your media, showing its technical details, converting files, remembering your presets and preferences, and keeping your conversion history. It is not used for advertising, profiling, analytics, or tracking.

## 5. Sharing and disclosure

We do not sell, share, or disclose your information to anyone — FrameShift has no servers and sends no data anywhere. Your files can leave the app only through actions *you* initiate:

- saving a converted file to your gallery (after which it is a normal gallery file, subject to Android's media permissions);
- sharing a file through the Android share sheet to an app or person you choose.

Android cloud backup of FrameShift's app data is disabled, so your in-app library, history, and preferences are not uploaded to a cloud backup.

## 6. Third-party libraries and services

FrameShift contains no accounts, advertising, analytics, crash-reporting, or social-media services, and no Firebase components. It is built with local-processing libraries (AndroidX/Jetpack Compose, Media3/ExoPlayer, Coil, and Room), which run entirely on your device and do not transmit your data to us or to their developers.

## 7. Data retention and deletion

Imported media, converted files, thumbnails, history, presets, and preferences are kept in the app's private storage on your device for as long as you keep them. You can delete individual items and jobs in the app at any time. In *Settings → Clear Local Data*, FrameShift permanently deletes its imported and exported files, thumbnails, vault records, and conversion history. Copies you previously saved to your gallery remain in the gallery until you delete them there, and uninstalling the app removes all of FrameShift's private on-device data.

## 8. Security

Your media and app records are stored in the app's private internal storage, which is not accessible to other apps under normal Android sandboxing. When you share a file, FrameShift uses Android's FileProvider mechanism with a temporary, read-only grant for the specific file and destination you chose.

## 9. Children's privacy

FrameShift is a general-purpose media tool and is not directed at children. Because the app collects no personal information off your device, it does not knowingly collect personal information from anyone, including children.

## 10. Your rights

Because FrameShift collects no data off your device and operates no servers, there is no copy of your information held by us to access, export, correct, or delete on request. Everything the app stores is on your device and under your control using the deletion options described in Section 7. If you have any question about this policy, contact us at [priyanshurathod.22.cse@iite.indusuni.ac.in](mailto:priyanshurathod.22.cse@iite.indusuni.ac.in).

## 11. Changes to this policy

If this policy changes, the updated version will be posted on this page with a new "Last updated" date. Your continued use of FrameShift after a change takes effect constitutes acknowledgement of the updated policy.

## 12. Contact

FrameShift developer
Email: [priyanshurathod.22.cse@iite.indusuni.ac.in](mailto:priyanshurathod.22.cse@iite.indusuni.ac.in)
Project: [github.com/priyanshu00007/Frameshift](https://github.com/priyanshu00007/Frameshift)
