plugins {
    alias(libs.plugins.azucarillo.jvm.library)
}

dependencies {
    testImplementation(libs.konsist)
}

tasks.test {
    doNotTrackState("It reads the whole repository, so any change in it may break a rule")
}
