#!/bin/sh
# Builds SmartFlow.jar (needs JDK 8 or newer)
set -e
rm -rf build
mkdir -p build/classes
find src -name "*.java" > build/sources.txt
javac -encoding UTF-8 -d build/classes @build/sources.txt
printf "Main-Class: com.smartflow.Main\n" > build/manifest.txt
jar cfm SmartFlow.jar build/manifest.txt -C build/classes .
echo "Built SmartFlow.jar - start it with: java -jar SmartFlow.jar"
