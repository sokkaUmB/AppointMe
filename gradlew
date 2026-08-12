#!/bin/sh
set -e

# Carica la directory del wrapper
APP_HOME="$(cd "$(dirname "$0")" && pwd)"

# Trova il jar del wrapper
if [ -f "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" ]; then
    exec java -cp "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain "$@"
else
    echo "ERROR: gradle-wrapper.jar non trovato!"
    exit 1
fi
