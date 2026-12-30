# UrbanSys

UrbanSys is an offline desktop simulator for memory allocation, demand paging, file allocation, and disk scheduling at a fictional smart traffic station. It models resources in memory only; it does not inspect or change host operating system resources.

## Current functionality

- JavaFX desktop navigation for dashboard, memory, paging, file management, disk scheduling, comparison, logs, settings, and about.
- First Fit, Best Fit, Worst Fit with utilization, waiting processes, largest hole, and external fragmentation (`free bytes - largest free hole`).
- FIFO, LRU, and Optimal demand paging with 4 KB pages, frame states, hit/fault counts, and Belady demonstration data.
- Contiguous and indexed allocation with directory, bit vector, index block overhead, CRUD operations, contiguous append failure policy (no relocation), and failure atomicity.
- FCFS, SSTF, SCAN, C-SCAN, LOOK, C-LOOK. SCAN visits a physical endpoint; C-SCAN includes endpoint and wrap movement; C-LOOK counts the circular jump between last and first queued request.
- Original datasets under `src/main/resources/datasets`; design rationale in `docs/DATASETS.md`.

## Requirements and run

Java 21 and Maven 3.9+ are required. On Ubuntu, run `scripts/ubuntu-setup.sh`, then `./mvnw clean javafx:run`. The wrapper bootstrap downloads Maven on first run, so first build needs network; dependency resolution is also online unless cached. `./mvnw test` runs JUnit tests. Java and Maven were not available in the authoring environment, so compilation and GUI execution have not been claimed.

## Structure

`algorithm/` holds UI-independent engines; `model/Models.java` defines immutable results; `UrbanSysApplication` is the JavaFX view/navigation layer. Dataset and methodology details are in `docs/`.

## Limitations

This initial application shell executes the core algorithms, but does not yet provide editable dataset dialogs, animated playback, CSV/JSON export, PDF reports, a complete searchable logs workflow, or native Linux package verification. The JavaFX FXML resource is a shell resource; current screens are assembled in Java. These are remaining roadmap items, not represented as finished controls.
