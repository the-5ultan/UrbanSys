# Architecture

```mermaid
flowchart LR
  UI[JavaFX navigation and views] --> Engines[Simulation engines]
  Engines --> Memory[Memory strategies]
  Engines --> Paging[Paging strategies]
  Engines --> FileSystem[File allocation]
  Engines --> Disk[Disk scheduling]
  Engines --> Models[Immutable result records]
  Data[JSON datasets] --> Engines
```

Engines are plain Java and can be tested without starting JavaFX. The current desktop shell calls these engines directly; a future service/controller layer can isolate asynchronous execution and dataset editing.
