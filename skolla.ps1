[CmdletBinding()]
param(
    [Parameter(Position=0)]
    [ValidateSet('doctor','build','test','test-ui','devices','install','run')]
    [string]$Action='doctor',
    [string]$Serial='',
    [switch]$Offline,
    [switch]$CaptureScreenshots
)
$ErrorActionPreference='Stop'
$projectDir=$PSScriptRoot

function Find-Jdk17 {
    $candidates=@($env:JAVA_HOME, "$env:ProgramFiles\Android\Android Studio\jbr")
    foreach($root in @("$env:ProgramFiles\Java", "$env:ProgramFiles\Eclipse Adoptium", "$env:USERPROFILE\.jdks")) {
        if(Test-Path -LiteralPath $root) { $candidates+=Get-ChildItem -LiteralPath $root -Directory | Select-Object -ExpandProperty FullName }
    }
    foreach($candidate in $candidates) {
        if(!$candidate) { continue }
        $release=Join-Path $candidate 'release'
        if((Test-Path -LiteralPath (Join-Path $candidate 'bin\javac.exe')) -and (Test-Path -LiteralPath $release)) {
            if([IO.File]::ReadAllText($release) -match 'JAVA_VERSION="17[.\"]') { return $candidate }
        }
    }
    throw 'JDK 17 belum ditemukan. Atur JAVA_HOME ke folder JDK 17 (bukan bin). Contoh: $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr" bila JBR tersebut versi 17. Lihat README.md.'
}
function Find-AndroidSdk {
    $candidates=@()
    $local=Join-Path $projectDir 'local.properties'
    if(Test-Path -LiteralPath $local) {
        $sdkLine=Get-Content -LiteralPath $local | Where-Object { $_ -match '^sdk\.dir=' } | Select-Object -First 1
        if($sdkLine) { $candidates+=($sdkLine.Substring(8).Replace('\:',':').Replace('\\','\')) }
    }
    $candidates+=@($env:ANDROID_HOME, $env:ANDROID_SDK_ROOT, (Join-Path $projectDir '..\.tools\android-sdk'), "$env:LOCALAPPDATA\Android\Sdk")
    foreach($candidate in $candidates) {
        if($candidate -and (Test-Path -LiteralPath (Join-Path $candidate 'platform-tools\adb.exe'))) { return (Resolve-Path -LiteralPath $candidate).Path }
    }
    throw 'Android SDK Platform-Tools belum ditemukan. Pasang lewat Android Studio > SDK Manager, lalu atur ANDROID_HOME ke folder SDK. Lihat README.md.'
}
function Invoke-Gradle([string[]]$Tasks) {
    $env:JAVA_HOME=Find-Jdk17
    $env:ANDROID_HOME=$script:sdkPath
    $env:PATH=(Join-Path $env:JAVA_HOME 'bin')+';'+(Join-Path $script:sdkPath 'platform-tools')+';'+$env:PATH
    $gradleArgs=@($Tasks)+@('--console=plain')
    if($Offline) { $gradleArgs+='--offline' }
    if($CaptureScreenshots) { $gradleArgs+='-Pandroid.testInstrumentationRunnerArguments.captureSkollaScreenshots=true' }
    Push-Location $projectDir
    try {
        Write-Host ('JDK 17: '+$env:JAVA_HOME)
        $gradleExe=Join-Path $projectDir 'gradlew.bat'
        $bundledGradle=Join-Path $projectDir '..\.tools\gradle-8.13\bin\gradle.bat'
        $bundledCache=Join-Path $projectDir '..\.tools\gradle-user-home'
        if((Test-Path -LiteralPath $bundledGradle) -and (Test-Path -LiteralPath (Join-Path $bundledCache 'caches\modules-2'))) {
            $gradleExe=(Resolve-Path -LiteralPath $bundledGradle).Path
            if(!$env:GRADLE_USER_HOME) { $env:GRADLE_USER_HOME=(Resolve-Path -LiteralPath $bundledCache).Path }
        }
        & $gradleExe @gradleArgs
        if($LASTEXITCODE -ne 0) { throw "Gradle gagal (exit $LASTEXITCODE). Periksa pesan error di atas. Jika cache belum lengkap, jalankan tanpa -Offline dengan internet aktif." }
    } finally { Pop-Location }
}
$sdkPath=Find-AndroidSdk
$adbPath=Join-Path $sdkPath 'platform-tools\adb.exe'
$deviceArgs=@()
if($Serial) { $deviceArgs=@('-s',$Serial) }
try {
    switch($Action) {
        'doctor' {
            Write-Host ('Folder proyek: '+$projectDir)
            Write-Host ('JDK 17: '+(Find-Jdk17))
            Write-Host ('Android SDK: '+$sdkPath)
            Write-Host ('ADB: '+$adbPath)
            & $adbPath version
            & $adbPath devices
        }
        'devices' { & $adbPath devices -l }
        'build' {
            Invoke-Gradle -Tasks @(':app:testDebugUnitTest',':app:lintDebug',':app:assembleDebug')
            $apk=Join-Path $projectDir 'app\build\outputs\apk\debug\app-debug.apk'
            $dist=Join-Path $projectDir 'dist'
            if(!(Test-Path -LiteralPath $dist)) { New-Item -ItemType Directory -Path $dist | Out-Null }
            Copy-Item -LiteralPath $apk -Destination (Join-Path $dist 'skolla-debug.apk') -Force
            Write-Host ('APK: '+(Join-Path $dist 'skolla-debug.apk'))
            Get-FileHash -LiteralPath (Join-Path $dist 'skolla-debug.apk') -Algorithm SHA256
        }
        'test' { Invoke-Gradle -Tasks @(':app:testDebugUnitTest',':app:lintDebug') }
        'test-ui' {
            Invoke-Gradle -Tasks @(':app:assembleDebug',':app:assembleDebugAndroidTest')
            $appApk=Join-Path $projectDir 'app\build\outputs\apk\debug\app-debug.apk'
            $testApk=Join-Path $projectDir 'app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk'
            & $adbPath @deviceArgs install -r $appApk
            if($LASTEXITCODE -ne 0) { throw 'Tidak dapat memasang APK aplikasi untuk pengujian. Periksa perangkat dengan devices.' }
            & $adbPath @deviceArgs install -r $testApk
            if($LASTEXITCODE -ne 0) { throw 'Tidak dapat memasang APK pengujian.' }
            & $adbPath @deviceArgs shell am force-stop id.skolla.demo
            $testArgs=@('shell','am','instrument','-w')
            if($CaptureScreenshots) { $testArgs+=@('-e','captureSkollaScreenshots','true') }
            $testArgs+='id.skolla.demo.test/androidx.test.runner.AndroidJUnitRunner'
            & $adbPath @deviceArgs @testArgs | Tee-Object -Variable testOutput
            if($LASTEXITCODE -ne 0 -or (($testOutput -join "`n") -notmatch 'OK \(\d+ tests?\)')) { throw 'Pengujian UI gagal. Periksa laporan AndroidJUnitRunner di atas.' }
        }
        'install' {
            $apk=Join-Path $projectDir 'dist\skolla-debug.apk'
            if(!(Test-Path -LiteralPath $apk)) { throw 'APK belum tersedia. Jalankan .\skolla.ps1 build dahulu.' }
            & $adbPath @deviceArgs install -r $apk
            if($LASTEXITCODE -ne 0) { throw 'Instalasi gagal. Jalankan .\skolla.ps1 devices; aktifkan USB debugging dan setujui dialog di HP. Jika lebih dari satu perangkat, tambahkan -Serial ID_PERANGKAT.' }
        }
        'run' {
            & $adbPath @deviceArgs shell am start -n id.skolla.demo/.MainActivity
            if($LASTEXITCODE -ne 0) { throw 'Aplikasi belum dapat dibuka. Pastikan perangkat terhubung dan APK sudah diinstal.' }
        }
    }
} catch { Write-Error $_ -ErrorAction Continue; exit 1 }