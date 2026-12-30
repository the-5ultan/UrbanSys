#!/usr/bin/env bash
set -euo pipefail
sudo apt update
sudo apt install -y openjdk-21-jdk maven xvfb fakeroot dpkg-dev libgtk-3-0 libgl1 libasound2 libxtst6 libxi6
