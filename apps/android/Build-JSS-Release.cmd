@echo off
setlocal
cd /d "%~dp0"
if not exist keystore.properties goto failed
call gradlew.bat :app:testDebugUnitTest :app:assembleRelease :app:bundleRelease
if errorlevel 1 goto failed
set "dest=%USERPROFILE%\Downloads"
copy /y "app\build\outputs\apk\release\app-release.apk" "%dest%\JSS-1.0.4.apk" || goto failed
copy /y "app\build\outputs\bundle\release\app-release.aab" "%dest%\JSS-1.0.4.aab" || goto failed
echo Finished. Check "%dest%" for JSS-1.0.4.apk and JSS-1.0.4.aab.
pause
exit /b 0
:failed
echo Release incomplete. Check signing configuration, Android SDK and Gradle output.
pause
exit /b 1
