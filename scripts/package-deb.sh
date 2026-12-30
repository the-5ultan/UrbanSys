#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
./mvnw clean package
python3 scripts/create-icon.py
./mvnw dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/package-input
cp target/urbansys-1.0.0.jar target/package-input/
mkdir -p packaging
jpackage --type deb --name UrbanSys --app-version 1.0.0 --module-path target/package-input --module com.urbansys/com.urbansys.UrbanSysApplication --icon packaging/urbansys.png --linux-shortcut --linux-menu-group Education --dest packaging
