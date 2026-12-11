#!/bin/sh
# SPDX-License-Identifier: Apache-2.0
# Bootstrap the official Gradle wrapper JAR on Linux and verify it before use.
set -eu

project_dir=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
wrapper_dir="$project_dir/gradle/wrapper"
wrapper_jar="$wrapper_dir/gradle-wrapper.jar"
wrapper_sha256=3b8a25775a69158b5ad2b1d17a80a88dc7b40a352a73eb27d06c612a7ce68e98

verify_wrapper() {
    printf '%s  %s\n' "$wrapper_sha256" "$1" | sha256sum --check --status
}

if [ ! -f "$wrapper_jar" ]; then
    temporary_jar=$(mktemp "$wrapper_dir/gradle-wrapper.XXXXXX")
    trap 'rm -f -- "$temporary_jar"' EXIT
    curl --fail --silent --show-error --location --connect-timeout 10 --max-time 60 \
        --output "$temporary_jar" \
        https://raw.githubusercontent.com/gradle/gradle/v9.8.2/gradle/wrapper/gradle-wrapper.jar
    if ! verify_wrapper "$temporary_jar"; then
        printf '%s\n' 'Gradle Wrapper download failed SHA-256 verification.' >&2
        exit 1
    fi
    mv -f -- "$temporary_jar" "$wrapper_jar"
fi

if ! verify_wrapper "$wrapper_jar"; then
    printf '%s\n' 'Gradle Wrapper JAR failed SHA-256 verification.' >&2
    exit 1
fi

java_command=java
if [ -n "${JAVA_HOME:-}" ]; then
    java_command="$JAVA_HOME/bin/java"
fi
exec "$java_command" -classpath "$wrapper_jar" org.gradle.wrapper.GradleWrapperMain "$@"
