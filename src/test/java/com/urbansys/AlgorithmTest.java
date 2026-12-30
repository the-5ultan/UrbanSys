package com.urbansys;
import com.urbansys.algorithm.memory.*;import com.urbansys.algorithm.paging.*;import com.urbansys.algorithm.disk.*;import com.urbansys.algorithm.filesystem.*;import com.urbansys.model.Models.*;import org.junit.jupiter.api.Test;import java.util.*;import static org.junit.jupiter.api.Assertions.*;
class AlgorithmTest {
 @Test void memoryPoliciesAllocateAndMeasureExternalFragmentation(){var p=List.of(new Process("a","A",90),new Process("b","B",60));var x=new MemoryEngine().run(List.of(100,80),p,"Best Fit");assertEquals(150,x.allocatedMb());assertEquals(10,x.externalFragmentationMb());assertEquals(List.of(),x.waiting());}
 @Test void pagingKnownFifoBeladySequence(){var e=new PagingEngine();var r=List.of(1,2,3,4,1,2,5,1,2,3,4,5);assertEquals(9,e.run(r,3,"FIFO").faults());assertEquals(10,e.run(r,4,"FIFO").faults());assertTrue(e.belady(r,"FIFO"));}
 @Test void indexedFileConsumesIndexBlockAndFailureDoesNotCorrupt(){var e=new FileSystemEngine();var r=e.run(32,List.of(new FileOperation("create","cam",3),new FileOperation("delete","missing",0)),"indexed");assertEquals(28,r.freeBlocks());assertEquals(3,r.directory().get("cam").blocks().size());assertEquals(4,r.blocks().size());assertTrue(r.outcomes().get(1).startsWith("Failed"));}
 @Test void diskFcfsMovementAndUrgency(){var r=new DiskEngine().run(200,50,1,List.of(new Request(10,false),new Request(70,true)),"FCFS");assertEquals(100,r.totalMovement());assertEquals(2,r.urgentPosition());assertEquals(40,r.movementBeforeUrgent());}
}
