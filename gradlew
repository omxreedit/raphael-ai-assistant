#!/usr/bin/env sh
# Gradle wrapper bootstrap script (minimal). Requires Java and Gradle distribution.
# On systems with Android Studio/Gradle installed, prefer running: gradle wrapper && ./gradlew assembleDebug
APP_HOME=$(dirname "$0")
APP_HOME=$(cd "$APP_HOME" && pwd)
WRAPPER_JAR="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
if [ -f "$WRAPPER_JAR" ]; then
  exec java -jar "$WRAPPER_JAR" "$@"
fi
echo "gradle-wrapper.jar not found."
echo "Install Android Studio / Gradle, then run: gradle wrapper"
echo "After that build with: ./gradlew assembleDebug"
exit 1
