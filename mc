#!/bin/sh
# Runs Gradle (the build tool) for this mod.
#
#   ./mc runClient    start Minecraft with the mod loaded
#   ./mc build        build the mod jar into build/libs/
#   ./mc genSources   decompile Minecraft so you can read its code in your editor
#
# If a JDK has been unpacked into .jdk/ it is used, and Gradle's downloads are kept in
# .gradle-home/, so everything stays inside this folder. Without .jdk/ this falls back
# to whatever Java 25 is installed on the computer.
cd "$(dirname "$0")" || exit 1
for home in "$PWD"/.jdk/*/Contents/Home; do
	if [ -d "$home" ]; then
		export JAVA_HOME="$home"
		export GRADLE_USER_HOME="$PWD/.gradle-home"
	fi
done
exec ./gradlew "$@"
