@echo off
cd /d "C:\Users\Morad\Documents\Default Project\workspace-blueprint\projects\senior-citizen-reminder"
"C:\Users\Morad\tools\gradle-8.9\bin\gradle.bat" -p android assembleDebug --no-daemon --console=plain > build_fb.txt 2>&1
echo GRADLE_EXIT=%ERRORLEVEL% >> build_fb.txt
