plugins {
    alias(libs.plugins.azucarillo.jvm.library)
}

tasks.test {
    doNotTrackState("It reads the whole repository, so any change in it may break a rule")
}
