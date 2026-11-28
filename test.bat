@echo off
cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out
javac -encoding UTF-8 -d out src\spire\*.java test\spire\SpireTest.java && java -cp out spire.SpireTest
pause
