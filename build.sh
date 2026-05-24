#!/bin/sh
export JAVA_HOME="${JAVA_HOME:-/c/Program Files/Java/jdk-24}"
DIR="$(cd "$(dirname "$0")" && pwd)"
exec "$DIR/gradlew" -p "$DIR" \
    :shared:linkReleaseSharedAndroidNativeArm64 \
    :shared:linkReleaseSharedAndroidNativeArm32 \
    --offline --no-daemon --console=plain
