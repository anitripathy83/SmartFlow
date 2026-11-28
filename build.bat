@echo off
REM Builds SmartFlow.jar (needs JDK 8 or newer on the PATH)
if exist build rmdir /s /q build
mkdir build\classes
dir /s /b src\*.java > build\sources.txt
javac -encoding UTF-8 -d build\classes @build\sources.txt || goto :error
echo Main-Class: com.smartflow.Main> build\manifest.txt
jar cfm SmartFlow.jar build\manifest.txt -C build\classes . || goto :error
echo Built SmartFlow.jar - start it with: java -jar SmartFlow.jar
goto :eof
:error
echo Build failed.
exit /b 1
