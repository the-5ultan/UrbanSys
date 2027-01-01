# UrbanSys

**UrbanSys — Smart Traffic Monitoring Station Resource Manager Simulator** is an offline JavaFX learning application for operating systems algorithms. It models station resources in a simulation; it does not inspect or modify the host kernel, RAM, filesystem, disk, or partitions.

## Features

- Memory allocation: First Fit, Best Fit, Worst Fit; editable hole/process inputs, comparisons, allocation steps, waiting processes, utilization, largest free hole, and external fragmentation.
- Demand paging: FIFO, LRU, Optimal; editable reference strings, 3/4/5 frames, 4 KB page model, frame history, hit/fault counts, comparisons, and Belady anomaly check.
- File management: contiguous and indexed allocation; editable create/read/append/delete sequences, disk block grid, directory, bit vector, index block highlighting, failure explanations, and operation-by-operation playback.
- Disk scheduling: FCFS, SSTF, SCAN, C-SCAN, LOOK, C-LOOK; editable queue, disk size, head, direction, urgent request marker, movement chart, and comparisons.
- Dashboard and comparison views use real engine runs. Structured JSON Lines logs persist under `~/.urbansys/`; search, severity filtering, clear, and TXT/CSV export are available.
- Module-specific JSON input import, custom input export, and default restoration; JSON and CSV result export for memory, paging, disk scheduling, and algorithm comparisons, plus file-result JSON and per-operation CSV.
- Dataset inputs and methodology are in `src/main/resources/datasets/` and `docs/`.

## Build and run

Target: Java 21 LTS, JavaFX 21, Maven. On Ubuntu, run:

```bash
./scripts/ubuntu-setup.sh
./mvnw clean javafx:run
```

Test and build:

```bash
./mvnw clean compile
./mvnw clean test
./mvnw package
```

The wrapper bootstraps Maven 3.9.9 and dependencies require network on a fresh machine. Ubuntu setup installs OpenJDK 21, Xvfb, and JavaFX native libraries. The GitHub Actions workflow builds and tests on Ubuntu 24.04 with Java 21.

## Linux package

On Ubuntu 24.04 with JDK 21, Maven wrapper dependencies, and packaging tools, run `./scripts/ubuntu-setup.sh` then `./scripts/package-deb.sh`. The script creates the original UrbanSys icon and builds a `.deb` with a desktop shortcut under `packaging/`; `jpackage` bundles a Java runtime. Install with `sudo apt install ./packaging/urbansys_1.0.0-1_amd64.deb`, launch UrbanSys from the Education menu, and uninstall with `sudo apt remove urbansys`. Ubuntu packaging and launch still require a successful CI run or native Ubuntu verification.

## Architecture

The JavaFX layer invokes plain Java simulation engines. Algorithms do not depend on JavaFX. Results are immutable records and dataset JSON is loaded from application resources. See [architecture](docs/ARCHITECTURE.md), [metrics and conventions](docs/METHODOLOGY.md), and [dataset rationale](docs/DATASETS.md).

## Verification and limits

There are 12 JUnit test methods with expected results covering all 14 algorithms, key invalid inputs, memory fragmentation, FIFO Belady anomaly, file failure atomicity and history snapshots, index overhead, and disk direction/boundary movement. GitHub Actions run #4 on Ubuntu 24.04 with Java 21 passed compile, test, package, and jar plus Surefire report uploads. The Windows host still has no Java/Javac/Maven; `winget` reported no applicable Java 21 installer, and DNS access to `archive.apache.org` is unavailable. Ubuntu GUI and `.deb` execution are unverified.

The FXML resource is currently a shell resource; views are assembled in Java. Imported datasets must match the selected module's JSON shape. PDF export is not implemented. See [academic requirement traceability](docs/ACADEMIC_TRACEABILITY.md) and [development status](docs/DEVELOPMENT_STATUS.md) for source-complete versus verified items.
