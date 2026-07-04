#!/bin/sh
#
# Gradle start up script for UN*X
#
APP_NAME="Gradle"
APP_BASE_NAME=`basename "$0"`
DEFAULT_JVM_OPTS='"-Xmx64m" "-Xms64m"'
JAVA_HOME="${JAVA_HOME:-}"

die() {
    echo ""; echo "ERROR: $*"; echo ""; exit 1
}

warn() {
    echo "$*"
}

DIRNAME=`dirname "$0"`
APP_HOME=`cd "$DIRNAME" && pwd`

CLASSPATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"

JAVA_EXE="$JAVA_HOME/bin/java"
[ -x "$JAVA_EXE" ] || die "JAVA_HOME is set to an invalid directory: $JAVA_HOME"

exec "$JAVA_EXE" $DEFAULT_JVM_OPTS \
  -classpath "$CLASSPATH" \
  org.gradle.wrapper.GradleWrapperMain "$@"
