# Dataset design

All datasets are original simulated inputs, not observations from a real station.

## Memory

Sixteen differently sized holes and fifteen processes represent separate camera, recognition, alert, reporting, sensor, and communications services. Small and large allocations are interleaved so placement policy affects residual holes. Total demand exceeds the largest single hole, providing waiting cases.

## Paging

The 52 references model a camera/recognition pipeline: pages 1 and 2 recur as camera and recognition working data; 3–6 represent event, alert, report, and new frame activity. Four KB is the simulated page size. The separate 12-reference FIFO sequence is the standard anomaly demonstration (9 faults with 3 frames and 10 with 4).

## Files

Forty-eight blocks provide a compact visible simulated disk. Ten create/read/append/delete operations cover camera footage, plate data, events, alerts, daily reports, and sensor data. Indexed files reserve one additional block for their index.

## Disk

Thirty-two requests span a 200-cylinder device. Request index 16 is urgent to measure actual service position without changing the selected algorithm's ordering.
