@echo off
setlocal
cd /d "%~dp0"
java --add-modules jdk.httpserver src\main\java\AcceleratorGalleryServer.java
