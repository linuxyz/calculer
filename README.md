# PARI Calculer

Android calculator powered by [PARI/GP](https://pari.math.u-bordeaux.fr/) 2.19.1.

This bootstrap milestone provides:

- A reproducible Android NDK build of PARI/GP for `arm64-v8a` and `x86_64`
- A thread-safe `PariEngine` JNI runtime (`libcalculer_jni.so`)
- A minimal Jetpack Compose screen for evaluating GP expressions
- Native, JVM, and emulator instrumented tests
- GitHub Actions CI that builds the APK and runs emulator tests

## Prerequisites

- JDK 17 or newer (CI uses JDK 21)
- Android SDK with platform 37, NDK `30.0.16248370`, and CMake `4.4.5`
- `perl`, `make`, and a C compiler for the PARI host/native tests

## Build PARI/GP

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
./scripts/build-pari.sh
```

The script downloads `pari-2.19.1.tar.gz`, verifies SHA-256
`419553b11ff8c3ecb8e9031b7d91d7cee003a5d721e685fcb499565c96fe2943`,
and falls back to the Debian source mirror if the official Bordeaux server is unavailable.
Headers and libraries are installed under `app/src/main/cpp/third_party/pari/<abi>/`.

## Build and test

```bash
./scripts/run-native-tests.sh
./gradlew testDebugUnitTest lintDebug assembleDebug
./gradlew connectedDebugAndroidTest
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## License

This project is licensed under GPL-3.0. PARI/GP is licensed under GPL-2.0-or-later.
