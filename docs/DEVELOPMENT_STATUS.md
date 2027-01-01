# Development status

Updated 2026-12-30. Status is separated by source implementation and execution evidence.

## Implemented and verified

- The original `f50b8b9` source state compiled, passed its 12 JUnit methods, packaged, and uploaded jar plus Surefire reports in Ubuntu 24.04 / Java 21 Actions run #4.
- Commit `91894d1` passed Ubuntu Java 21 Actions run #5.
- Commit `83c498e` passed Ubuntu Java 21 Actions run #7: compile, all 19 JUnit methods, Xvfb JavaFX startup smoke test, application jar packaging, `.deb` packaging, and uploads for the jar (66.8 KB), JUnit reports (3.85 KB), and Debian package (25 MB).
- The project has all 14 algorithm implementations, original datasets, and a JavaFX module shell. Prior CI verified the implementation at its then-current commit, not the changes in this workspace.

## Implemented but unverified

- Memory, page, file, and disk screens provide editable inputs, result visualization, playback controls, and module result exports. Memory and page engines retain immutable step states; file snapshots are immutable; disk path retains physical boundary/wrap movement points.
- Algorithm Comparison computes memory, nine paging, six disk, and two file-allocation comparisons using each module's shared input set. CSV and JSON comparison export controls are implemented.
- The dashboard now displays each module's latest run when available and reports waiting processes, memory metrics, paging ratios, free blocks, failed file operations, head travel, and urgent position. Charts still show the bundled default dataset comparisons.
- System Logs provides text search, severity filtering, clear, TXT and CSV export. Failed file operations are recorded as warnings; input/runtime validation errors are recorded as errors.
- New JUnit source tests cover immutable memory/paging/file/disk result collections, all nine page algorithm/frame configurations, default dataset minimums, and structured log serialization. The suite has 19 test methods in source.
- CI now configures Xvfb JavaFX startup checking and Ubuntu `.deb` creation/artifact upload. Ubuntu scripts use Noble `t64` GTK and ALSA package names.

## Partially implemented

- Dataset import works from each module screen with module-specific JSON shapes. The Settings import button only checks JSON syntax and reports that the user must load it through a module; it does not apply a cross-module bundle.
- File and memory state playback communicate operation outcomes, but memory visualization shows remaining holes rather than a continuous physical block map.
- Existing JSON Lines entries from earlier versions have null operation/failure fields after deserialization; new entries write operation, severity, result, and failure reason separately.
- The dashboard reads the latest run per module after navigation, but does not live-refresh while the dashboard is open. Its comparison charts are based on the original default datasets.
- Actions run #6 for `f0bc1fb` passed compile and failed in the test step because a new memory snapshot assertion expected 40 MB as the largest remaining hole although the inputs leave an 80 MB hole. Commit `83c498e` corrects the expectation and run #7 passes.
- Academic minimum checks cover the bundled JSON constraints in tests, not arbitrary custom dataset sizes or the complete semantic shape of every imported document.
- Responsive/layout/accessibility and export chooser behavior have not had a full desktop review.

## Not implemented

- PDF export.
- A unified settings workflow that imports, edits, validates, and applies all module datasets as one bundle.
- Automated UI tests for playback buttons, charts, navigation, and file chooser exports.

## Blocked by environment

- Java, `javac`, Maven CLI, and GitHub CLI are not installed or discoverable on this Windows host. Maven wrapper distributions/dependencies are partially cached, but the wrapper's configured Maven distribution is unavailable and bootstrap cannot resolve `archive.apache.org`.
- No Java compile, JUnit run, JavaFX startup, or `.deb` build could be performed locally. GitHub Actions run #7 verified those build steps. Installing the `.deb` and launching from a native Ubuntu desktop remain unverified.

## Academic data checks

Bundled datasets have 16 memory holes, 15 processes (including a process larger than the largest hole), 52 page references with 4 KB pages, 48 file-system blocks and 10 file operations, and 32 requests on a 200-cylinder disk with one urgent marker. Three, four, and five frame counts are offered in the page replacement screen. Dataset rationale and traceability are in [DATASETS](DATASETS.md) and [ACADEMIC_TRACEABILITY](ACADEMIC_TRACEABILITY.md).

## Verification and next steps

- `git diff --check` passed for current changes before final staging.
- GitHub Actions run #7 completed the compile, tests, Xvfb smoke test, jar build, and `.deb` build. Native install/launch can be checked on Ubuntu 24.04 with `sudo apt install ./packaging/urbansys_1.0.0-1_amd64.deb`, launch from the Education menu, then remove with `sudo apt remove urbansys`. For a clean rebuild, run `./mvnw clean compile`, `./mvnw clean test`, `./mvnw package`, and `./scripts/package-deb.sh`.
