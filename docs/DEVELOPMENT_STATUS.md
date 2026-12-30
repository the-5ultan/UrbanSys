# Development status

Updated 2026-12-30. Status describes source implementation separately from verified execution.

## Completed in source

- [x] Maven Java 21/JavaFX 21 project and nine-route navigation shell.
- [x] First Fit, Best Fit, Worst Fit; FIFO, LRU, Optimal; contiguous and indexed; FCFS, SSTF, SCAN, C-SCAN, LOOK, C-LOOK engines.
- [x] Deterministic engine result records, dataset JSON, original dataset rationale.
- [x] Expanded JUnit source coverage for each algorithm and core boundary/failure behavior.
- [x] Interactive memory, page, file, and disk inputs with computed visual results; all four modules have step playback with pause/resume and speed.
- [x] Dashboard and comparison metrics from engine runs, three comparison charts, local structured JSON logs, TXT export, and JSON/CSV result exports.
- [x] Original generated PNG application icon, desktop entry source, Ubuntu setup/build/launch/package scripts.
- [x] Ubuntu build/test workflow and launch/build/package scripts.
- [x] Verified push of initial commits `72da25f` and `f333636` to `origin/main`.

## Partial

- [x] Module-specific JSON import, custom input export, and default restoration for memory, paging, files, and disk.
- [x] File-operation playback and per-operation historical block states, including snapshots after failed operations.
- [ ] Validate custom dataset academic minima in the UI.
- [x] File-operation result CSV.
- [ ] Comparison-result export.
- [ ] Final UI accessibility/layout review and actual GUI execution.
- [ ] Ubuntu `.deb` creation and install/run verification.

## Verification

- Python validation checked all four default JSON documents and the minimum dataset counts; the generated PNG header and dimensions were checked.
- `git diff --check` passed after source changes.
- GitHub Actions run #4 (`f50b8b9`, Ubuntu 24.04, Java 21) passed compile, the 12-test JUnit suite, package, and jar plus Surefire report artifact uploads. This file playback change still needs CI verification.
- `./mvnw.cmd -version` was attempted. Bootstrap could not resolve `archive.apache.org`; the wrapper now exits with a clear network error.
- Java/JUnit execution remains unverified: this host is Windows, `java`/`javac`/`mvn` are absent, and both Temurin 21 and Microsoft OpenJDK 21 `winget install` attempts returned `No applicable installer found`.
- Ubuntu runtime, Xvfb, GitHub Actions, GUI, and `.deb` are not verified from this host.

## Next

1. Verify compilation and the JUnit suite in GitHub Actions or on a host with a supported JDK 21 installation.
2. Add academic minimum validation for custom datasets.
3. Export comparison reports.
4. Finish Ubuntu desktop packaging and validate on Ubuntu.
