@echo off
cd /d "C:\Users\Morad\Documents\Default Project\workspace-blueprint\projects\senior-citizen-reminder"
"C:\Users\Morad\tools\gradle-8.9\bin\gradle.bat" -p android testDebugUnitTest --no-daemon --console=plain > test_fb.txt 2>&1
echo TEST_EXIT=%ERRORLEVEL% >> test_fb.txt
