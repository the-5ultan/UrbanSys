#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
./mvnw clean package
mkdir -p packaging
jpackage --type deb --name UrbanSys --app-version 1.0.0 --input target --main-jar urbansys-1.0.0.jar --main-class com.urbansys.UrbanSysApplication --dest packaging
