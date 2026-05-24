@echo off
setlocal
set JAVA_HOME=C:\Program Files\Java\jdk-24
call "%~dp0gradlew.bat" -p "%~dp0." ^
    :shared:linkReleaseSharedAndroidNativeArm64 ^
    :shared:linkReleaseSharedAndroidNativeArm32 ^
    --offline --no-daemon --console=plain
endlocal
