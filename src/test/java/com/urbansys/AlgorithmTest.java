package com.urbansys;

import com.urbansys.algorithm.disk.DiskEngine;
import com.urbansys.algorithm.filesystem.FileSystemEngine;
import com.urbansys.algorithm.memory.MemoryEngine;
import com.urbansys.algorithm.paging.PagingEngine;
import com.urbansys.model.Models.*;
import com.urbansys.model.Models.Process;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class AlgorithmTest {
    @Test void firstFitExpectedAllocationAndWaiting() {
        var result = new MemoryEngine().run(List.of(300, 200, 100), List.of(new Process("a", "A", 180), new Process("b", "B", 90), new Process("c", "C", 350)), "First Fit");
        assertEquals(List.of("C"), result.waiting()); assertEquals(270, result.allocatedMb()); assertEquals(130, result.externalFragmentationMb());
    }
    @Test void bestFitChoosesSmallestAdequateHole() {
        var result = new MemoryEngine().run(List.of(300, 200, 100), List.of(new Process("a", "A", 180), new Process("b", "B", 90)), "Best Fit");
        assertEquals(30, result.externalFragmentationMb()); assertEquals(45.0, result.utilizationPercent(), 0.001);
    }
    @Test void memorySnapshotsAreImmutableAndFragmentationUsesResidualHoles() {
        var result = new MemoryEngine().run(List.of(100, 80), List.of(new Process("p1", "One", 60)), "First Fit");
        assertEquals(List.of(40, 80), result.steps().getFirst().holesAfter());
        assertEquals(40, result.largestHoleMb()); assertEquals(40, result.externalFragmentationMb());
        assertThrows(UnsupportedOperationException.class, () -> result.steps().getFirst().holesAfter().add(1));
        assertThrows(UnsupportedOperationException.class, () -> result.waiting().add("bad"));
    }
    @Test void worstFitChoosesLargestHoleAndRejectsInvalidStrategy() {
        var engine = new MemoryEngine(); var result = engine.run(List.of(300, 200, 100), List.of(new Process("a", "A", 180), new Process("b", "B", 90)), "Worst Fit");
        assertEquals(210, result.externalFragmentationMb()); assertThrows(IllegalArgumentException.class, () -> engine.run(List.of(1), List.of(new Process("x","X",1)), "unknown"));
    }

    @Test void fifoKnownBeladySequenceAndRepeatDeterminism() {
        var engine = new PagingEngine(); var refs = List.of(1,2,3,4,1,2,5,1,2,3,4,5);
        assertEquals(9, engine.run(refs, 3, "FIFO").faults()); assertEquals(10, engine.run(refs, 4, "FIFO").faults());
        assertTrue(engine.belady(refs, "FIFO")); assertEquals(engine.run(refs, 3, "FIFO"), engine.run(refs, 3, "FIFO"));
    }
    @Test void lruUsesRecentHitAndOptimalHasKnownFaultCount() {
        var engine = new PagingEngine(); var refs = List.of(1,2,3,1,4,5);
        assertEquals(5, engine.run(refs, 3, "LRU").faults()); assertEquals(5, engine.run(refs, 3, "Optimal").faults());
        var repeated = engine.run(List.of(1,2,1), 2, "LRU"); assertEquals(1, repeated.hits()); assertEquals(2, repeated.faults());
    }
    @Test void pagingRejectsInvalidDataAndFrameCount() {
        var engine = new PagingEngine(); assertThrows(IllegalArgumentException.class, () -> engine.run(List.of(), 3, "FIFO"));
        assertThrows(IllegalArgumentException.class, () -> engine.run(List.of(1), 0, "FIFO"));
        assertThrows(IllegalArgumentException.class, () -> engine.run(List.of(1,2), 1, "unknown"));
    }
    @Test void pagingSnapshotsAndCountersMatchRepeatedReferences() {
        var result = new PagingEngine().run(List.of(1, 2, 1, 3), 2, "LRU");
        assertEquals(1, result.hits()); assertEquals(3, result.faults()); assertEquals(0.25, result.hitRatio());
        assertEquals(List.of(1, 2), result.states().get(1));
        assertThrows(UnsupportedOperationException.class, () -> result.states().getFirst().add(99));
    }
    @Test void allNineRequiredPageAlgorithmFrameCombinationsProduceCompleteHistory() {
        var engine = new PagingEngine(); var refs = List.of(1, 2, 3, 1, 4, 2, 5, 1, 3, 6);
        for (String algorithm : List.of("FIFO", "LRU", "Optimal")) for (int frames : List.of(3, 4, 5)) {
            var result = engine.run(refs, frames, algorithm);
            assertEquals(refs.size(), result.hits() + result.faults());
            assertEquals(refs.size(), result.states().size());
            assertEquals(frames, result.frames());
        }
    }

    @Test void contiguousAllocationAndAtomicAppendFailure() {
        var result = new FileSystemEngine().run(32, List.of(new FileOperation("create","first",2), new FileOperation("create","blocker",1), new FileOperation("append","first",1)), "contiguous");
        assertEquals(29, result.freeBlocks()); assertEquals(2, result.directory().get("first").size()); assertTrue(result.outcomes().get(2).startsWith("Failed"));
        assertEquals("first", result.blocks().get(0)); assertEquals("first", result.blocks().get(1));
        assertEquals(3, result.steps().size()); assertFalse(result.steps().get(2).succeeded());
        assertEquals(result.blocks(), result.steps().get(2).blocks());
        assertEquals(2, result.steps().get(2).directory().get("first").size());
    }
    @Test void indexedAllocationUsesIndexAndDeleteReusesBlocks() {
        var result = new FileSystemEngine().run(32, List.of(new FileOperation("create","camera",3), new FileOperation("delete","camera",0), new FileOperation("create","alerts",2)), "indexed");
        assertEquals(29, result.freeBlocks()); assertEquals(3, result.blocks().size()); assertEquals("alerts [index]", result.blocks().get(0));
    }
    @Test void fileOperationsValidateNamesAndCapacity() {
        var engine = new FileSystemEngine(); assertThrows(IllegalArgumentException.class, () -> engine.run(31, List.of(), "contiguous"));
        var result = engine.run(32, List.of(new FileOperation("create","../bad",2), new FileOperation("read","missing",0)), "contiguous");
        assertTrue(result.directory().isEmpty()); assertEquals(32, result.freeBlocks()); assertTrue(result.outcomes().stream().allMatch(x -> x.startsWith("Failed")));
    }
    @Test void fileHistoryCollectionsAreImmutableAndMatchFinalState() {
        var result = new FileSystemEngine().run(32, List.of(new FileOperation("create", "safe", 2), new FileOperation("delete", "safe", 0)), "indexed");
        assertTrue(result.directory().isEmpty()); assertEquals(32, result.freeBlocks());
        assertEquals(3, result.steps().getFirst().blocks().size());
        assertEquals(0, result.steps().getLast().blocks().size());
        assertThrows(UnsupportedOperationException.class, () -> result.steps().getFirst().blocks().clear());
        assertThrows(UnsupportedOperationException.class, () -> result.steps().getFirst().bitVector().set(0, true));
    }

    @Test void allDiskAlgorithmsHaveExpectedMovementAndUrgency() {
        var requests = List.of(new Request(10,false), new Request(70,true)); var engine = new DiskEngine();
        int[][] expected = {{100,2,2,100},{80,1,1,20},{338,1,1,20},{358,1,1,20},{80,1,1,20},{80,1,1,20}};
        String[] names = {"FCFS","SSTF","SCAN","C-SCAN","LOOK","C-LOOK"};
        for (int i=0;i<names.length;i++) { var r=engine.run(200,50,1,requests,names[i]); assertEquals(expected[i][0],r.totalMovement(),names[i]); assertEquals(expected[i][1],r.urgentPosition(),names[i]); assertEquals(expected[i][2],r.urgentPathIndex(),names[i]); assertEquals(expected[i][3],r.movementBeforeUrgent(),names[i]); }
    }
    @Test void diskDirectionDuplicateRequestsAndEmptyQueue() {
        var engine = new DiskEngine(); var requests = List.of(new Request(50,false), new Request(50,true), new Request(20,false));
        var result = engine.run(200,50,-1,requests,"FCFS"); assertEquals(2,result.urgentPosition()); assertEquals(0,result.movementBeforeUrgent());
        assertEquals(0,engine.run(200,50,1,List.of(),"SCAN").totalMovement());
        assertThrows(IllegalArgumentException.class, () -> engine.run(199,50,1,List.of(),"FCFS"));
    }
    @Test void diskDuplicateCylinderRequestsRemainDistinctAndPathIsImmutable() {
        var result = new DiskEngine().run(200, 50, 1, List.of(new Request(50, false), new Request(50, true)), "FCFS");
        assertEquals(2, result.requestCount()); assertEquals(List.of(50, 50, 50), result.order());
        assertEquals(2, result.urgentPosition()); assertEquals(0, result.movementBeforeUrgent());
        assertThrows(UnsupportedOperationException.class, () -> result.order().add(60));
    }
    @Test void scanAndCircularScanCountDownwardBoundaryAndWrap() {
        var requests=List.of(new Request(20,false),new Request(180,false));var engine=new DiskEngine();
        assertEquals(330,engine.run(200,150,-1,requests,"SCAN").totalMovement());
        assertEquals(368,engine.run(200,150,-1,requests,"C-SCAN").totalMovement());
    }
}
