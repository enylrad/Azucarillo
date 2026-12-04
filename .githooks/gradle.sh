# Shared by the hooks: runs Gradle from the repository root with a JDK.
# Android Studio's JDK is used when JAVA_HOME isn't set (see "Build and test" in CLAUDE.md).
cd "$(git rev-parse --show-toplevel)" || exit 1
if [ -z "$JAVA_HOME" ]; then
    for jdk in "/c/Program Files/Android/Android Studio/jbr" \
        "/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
        "/opt/android-studio/jbr"; do
        if [ -d "$jdk" ]; then
            export JAVA_HOME="$jdk"
            break
        fi
    done
fi

gradle() {
    sh ./gradlew --quiet "$@"
}
