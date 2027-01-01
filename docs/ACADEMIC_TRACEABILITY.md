# Academic requirement traceability

This matrix maps the project requirements to source and verification evidence. It describes implemented behavior and does not claim unexecuted GUI or Linux checks as passed.

| Requirement | Implementation | Verification evidence |
| --- | --- | --- |
| First Fit, Best Fit, Worst Fit | `MemoryEngine` and Memory Management screen | `AlgorithmTest` known placements, invalid strategies, fragmentation, and immutable step history |
| FIFO, LRU, Optimal with 3/4/5 frames | `PagingEngine` and Page Replacement screen | `AlgorithmTest` known faults, repeats, invalid inputs, Belady sequence; screen comparison iterates the nine combinations |
| Contiguous and indexed file allocation | `FileSystemEngine` and File Management screen | `AlgorithmTest` index overhead, deletion/reuse, atomic append failure, and immutable snapshots |
| FCFS, SSTF, SCAN, C-SCAN, LOOK, C-LOOK | `DiskEngine` and Disk Scheduling screen | `AlgorithmTest` expected movement, boundary travel, duplicates, and urgent service tracking |
| Station datasets and constraints | `src/main/resources/datasets/*.json` | `DatasetRequirementsTest` verifies minimum sizes, 4 KB pages, disk bounds, and urgent request presence |
| Interactive algorithm playback | Four module screens | Implemented in JavaFX; headless startup smoke test is configured in CI and awaits a successful workflow run |
| Export results and comparisons | Module JSON/CSV controls and Algorithm Comparison exports | Export UI is implemented; GUI file chooser interaction has not been automated |
| Structured local activity logging | `SimulationLogService` and System Logs screen | Source includes JSON-lines persistence, search, severity filter, clear, TXT and CSV export; GUI execution remains unverified |
| Ubuntu package and launcher | `scripts/package-deb.sh`, desktop entry, and workflow | CI package build configured; no successful run has yet verified the `.deb` or installation |

## Dataset rationale

The defaults are original synthetic station workloads. Memory has 16 holes and 15 processes, including a request larger than the largest hole. Paging has 52 references and a 4 KB page size. File allocation has 48 simulated blocks and ten operations. Disk scheduling has 32 requests on a 200-cylinder device, with one request marked urgent. The separate FIFO anomaly sequence is included in the paging dataset.

## Interpretation limits

Metrics are outputs from deterministic educational simulations. Urgent requests are observed and reported after the selected standard scheduler orders the queue; they are not given priority. SCAN and C-SCAN include travel to physical disk boundaries, while LOOK and C-LOOK reverse or wrap at the outermost pending requests. No measurement describes a real traffic station or host hardware.
