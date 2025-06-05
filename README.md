# Gradle Build Guide

This document explains how to use Gradle to build your Android application.

## Basic Gradle Commands

1. **Check Gradle Version**
   ```bash
   gradlew --version
   ```

2. **Clean the Project**
   ```bash
   gradlew clean
   ```

3. **Build the Debug Version**
   ```bash
   gradlew assembleDebug
   ```

4. **Build the Release Version**
   ```bash
   gradlew assembleRelease
   ```

5. **Install the Debug Version on a Device/Emulator**
   ```bash
   gradlew installDebug
   ```

6. **Uninstall the App**
   ```bash
   gradlew uninstallDebug
   ```

## Common Tasks
- The build files will be generated in: `app/build/outputs/apk/`
- To modify build configurations, edit: `build.gradle` files
- To change Gradle settings, edit: `gradle.properties`

For more information, see the official documentation: https://developer.android.com/studio/build