# BigSister 
> **A privacy first alternative to life360**

> [!NOTE]
> Big Sister is watching you...


## [Requirements Definition](REQUIREMENTS.md)

## [Design Specification](DESIGN.md)

## Development

### AI Usage Disclosure
**All** LLM use on this project is forbidden. All code must be 100% human written. You may **not** use AI for code review.


## Project Information
This is a Kotlin Multiplatform project targeting Android, iOS.

* [/iosApp](./iosApp/iosApp) contains an iOS application. Even if you’re sharing your UI with Compose Multiplatform,
  you need this entry point for your iOS app. This is also where you should add SwiftUI code for your project.

* [/shared](./shared/src) is for code that will be shared across your Compose Multiplatform applications.
  It contains several subfolders:
  - [commonMain](./shared/src/commonMain/kotlin) is for code that’s common for all targets.
  - Other folders are for Kotlin code that will be compiled for only the platform indicated in the folder name.
    For example, if you want to use Apple’s CoreCrypto for the iOS part of your Kotlin app,
    the [iosMain](./shared/src/iosMain/kotlin) folder would be the right place for such calls.
    Similarly, if you want to edit the Desktop (JVM) specific part, the [jvmMain](./shared/src/jvmMain/kotlin)
    folder is the appropriate location.

### Running the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these commands and options:

- Android app: `./gradlew :androidApp:assembleDebug`
- iOS app: open the [/iosApp](./iosApp) directory in Xcode and run it from there.

### Running tests

Use the run button in your IDE's editor gutter, or run tests using Gradle tasks:

- Android tests: `./gradlew :shared:testAndroidHostTest`
- iOS tests: `./gradlew :shared:iosSimulatorArm64Test`

### Troubleshooting
If during compilation of the kotlin app, you get a NullPointerException, you will need to install
"NDK (Side by Side)" from the SDK Tools tab of the Android Studio "SDK Manager".

<a href="https://brainmade.org/">
    <img src="assets/brainmade-mark.png" height=100/>
</a>

<a href="https://0rwx.com/">
    <img src="assets/AI-0-dark.png" width=100/> 
</a>
