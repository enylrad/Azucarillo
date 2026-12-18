# Publishes the current version as a GitHub Release with its signed APK, which the in-app updater
# downloads (see core/update). Every release and its tag stay, as the version history; only the
# newest $Keep versions keep their APK, and older ones lose it once the new one is up.
#
#   1. On develop: raise versionCode and versionName in app/build.gradle.kts and write
#      release-notes/<versionName>.md (shown in the app's update dialog).
#   2. Merge develop into master through a pull request (the ruleset blocks direct pushes), then tag:
#        git checkout master; git pull; git tag v<versionName>
#        git push origin v<versionName>
#   3. $env:GH_TOKEN = gh auth token -u enylrad
#      powershell -NoProfile -ExecutionPolicy Bypass -File scripts\publish-release.ps1
#
# Before uploading, the signed APK is installed on an emulator and opened, and the release stops if
# the app closes itself (R8 can break things only the release build has). It uses a running
# emulator or starts the AVD $Avd, never a real phone (installing would wipe its app data).
# -SkipSmokeTest leaves that out; -SmokeTestOnly builds and tests without publishing.
#
# Needs keystore.properties at the project root (never committed) and gh logged in with an account
# that can write to the repository.
param(
    [string]$Repo = "enylrad/Azucarillo",
    [string]$Avd = "Test_Phone",
    [int]$Keep = 3,
    [switch]$SkipSmokeTest,
    [switch]$SmokeTestOnly
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$appName = "Azucarillo"
$package = "es.enylrad.azucarillo"

$gradleFile = Get-Content "app/build.gradle.kts" -Raw
if ($gradleFile -notmatch 'versionName\s*=\s*"([^"]+)"') { throw "No versionName in app/build.gradle.kts" }
$version = $Matches[1]
$tag = "v$version"
if ($SmokeTestOnly) { Write-Host "Testing $appName $version (not publishing)" } else { Write-Host "Publishing $appName $version ($tag) to $Repo" }

if (-not (Test-Path "keystore.properties")) { throw "keystore.properties not found: the APK has to be signed with the release key." }
$notes = "release-notes/$version.md"
if (-not (Test-Path $notes)) { throw "Write $notes first: it is the text of the update dialog." }
if (-not $SmokeTestOnly) {
    git fetch --quiet origin master --tags
    $remoteTag = git ls-remote --tags origin "refs/tags/$tag"
    if (-not $remoteTag) { throw "Tag $tag is not on origin yet: push it first." }
    $head = git rev-parse HEAD
    if ($head -ne (git rev-parse "$tag^{commit}")) { throw "HEAD is not ${tag}: check out the release commit first." }
    # Releases are cut from master only; develop holds work in progress.
    git merge-base --is-ancestor $head origin/master
    if ($LASTEXITCODE -ne 0) { throw "$tag is not on origin/master: merge develop into master and push it first." }
    if (git status --porcelain --untracked-files=no) { throw "The working tree has changes: the APK must be built from $tag as committed." }
}

# Gradle needs a JDK; Android Studio's bundled one will do.
if (-not $env:JAVA_HOME) {
    $jbr = "C:\Program Files\Android\Android Studio\jbr"
    if (Test-Path $jbr) { $env:JAVA_HOME = $jbr }
}
& .\gradlew.bat testDebugUnitTest :core:common:test :quality:test :app:assembleRelease
if ($LASTEXITCODE -ne 0) { throw "Tests or assembleRelease failed" }
$apk = "app/build/outputs/apk/release/app-release.apk"
if (-not (Test-Path $apk)) { throw "No signed APK at $apk (is keystore.properties complete?)" }

# Installs the signed APK on an emulator, opens it and checks it is still running a few seconds later.
function Test-ReleaseStarts([string]$ApkPath) {
    $sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA "Android\Sdk" }
    $adb = Join-Path $sdk "platform-tools\adb.exe"
    $emulator = Join-Path $sdk "emulator\emulator.exe"
    if (-not (Test-Path $adb)) { throw "adb not found at $adb (or pass -SkipSmokeTest)" }

    function Get-Emulator { & $adb devices | Select-String '^(emulator-\d+)\s+device' | ForEach-Object { $_.Matches[0].Groups[1].Value } | Select-Object -First 1 }
    $serial = Get-Emulator
    $started = $false
    if (-not $serial) {
        Write-Host "Starting emulator $Avd for the smoke test"
        Start-Process $emulator -ArgumentList "-avd $Avd -no-snapshot-save -no-audio" -WindowStyle Minimized | Out-Null
        $started = $true
        $deadline = (Get-Date).AddMinutes(4)
        while (-not ($serial = Get-Emulator)) {
            if ((Get-Date) -gt $deadline) { throw "Emulator $Avd did not come up" }
            Start-Sleep -Seconds 3
        }
        while ((& $adb -s $serial shell getprop sys.boot_completed) -ne "1") {
            if ((Get-Date) -gt $deadline) { throw "Emulator $Avd did not finish booting" }
            Start-Sleep -Seconds 3
        }
    }
    try {
        Write-Host "Smoke test on $serial"
        # A debug build there has another signature, so the release can't install over it.
        & $adb -s $serial uninstall $package | Out-Null
        & $adb -s $serial install $ApkPath
        if ($LASTEXITCODE -ne 0) { throw "Installing the release APK failed" }
        & $adb -s $serial logcat -b all -c
        & $adb -s $serial shell am start -W -n "$package/.MainActivity" | Out-Null
        Start-Sleep -Seconds 8
        $crash = & $adb -s $serial logcat -b crash -d
        $running = & $adb -s $serial shell pidof $package
        if ($crash -match "FATAL EXCEPTION" -or -not $running) {
            $crash | Select-Object -First 40 | ForEach-Object { Write-Host $_ }
            throw "The release build closes on start: not publishing."
        }
        Write-Host "Smoke test passed: the release opens and keeps running."
    } finally {
        if ($started) { & $adb -s $serial emu kill | Out-Null }
    }
}

if (-not $SkipSmokeTest) { Test-ReleaseStarts $apk }
if ($SmokeTestOnly) { Write-Host "Smoke test only: nothing published."; return }

$out = "build/$appName-$version.apk"
New-Item -ItemType Directory -Force "build" | Out-Null
Copy-Item $apk $out -Force

gh release create $tag $out --repo $Repo --title "$appName $version" --notes-file $notes --verify-tag --latest
if ($LASTEXITCODE -ne 0) { throw "gh release create failed" }
Write-Host "Published $tag with $out"

# Only the newest $Keep versions keep their APK, to save space; older releases keep their notes and
# tag, as the version history. Ordered by version, not by date, so a release recreated later or a
# hotfix of an older line doesn't count as newer.
$releases = gh release list --repo $Repo --limit 200 --json tagName,isDraft | ConvertFrom-Json
if ($LASTEXITCODE -ne 0) { throw "gh release list failed" }
$published = $releases | Where-Object { -not $_.isDraft }
$old = $published | Sort-Object { [version]$_.tagName.TrimStart("v") } -Descending | Select-Object -Skip $Keep
foreach ($release in $old) {
    $assets = (gh release view $release.tagName --repo $Repo --json assets | ConvertFrom-Json).assets
    if ($LASTEXITCODE -ne 0) { throw "gh release view $($release.tagName) failed" }
    foreach ($asset in $assets) {
        Write-Host "Deleting $($asset.name) from $($release.tagName)"
        gh release delete-asset $release.tagName $asset.name --repo $Repo --yes
        if ($LASTEXITCODE -ne 0) { throw "gh release delete-asset $($asset.name) failed" }
    }
}
Write-Host "Kept every release; only the newest $Keep have an APK."
