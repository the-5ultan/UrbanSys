# Metrics and conventions

- Memory utilization is allocated process bytes divided by total supplied hole bytes. External fragmentation is the sum of residual free bytes outside the largest free hole: `sum(free holes) - max(free hole)`. It excludes the largest reusable contiguous region.
- Demand paging starts with empty frames. A page hit reuses a resident page; FIFO evicts oldest arrival, LRU evicts least recently referenced, and Optimal evicts the page whose next reference is farthest away (or never occurs).
- Indexed allocation consumes one disk block for the index plus one per data block. Contiguous append requires immediately adjacent free blocks and fails atomically otherwise; relocation is not silently performed.
- SCAN and C-SCAN travel to the physical end before reversing/wrapping. C-SCAN counts the endpoint and wrap. LOOK and C-LOOK turn at request extrema; C-LOOK counts the circular jump. Urgency is tracked in the unmodified schedule.
