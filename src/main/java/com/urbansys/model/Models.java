package com.urbansys.model;

import java.util.*;

public final class Models {
    private Models() {}
    public record Process(String id, String name, int memoryMb) { public Process { if (id == null || id.isBlank() || name == null || name.isBlank() || memoryMb <= 0) throw new IllegalArgumentException("Process id, name and positive memory are required"); } }
    public record MemoryStep(int processIndex, String processName, int requestedMb, int holeIndex, List<Integer> holesAfter) {}
    public record Allocation(String algorithm, Map<String,Integer> assignedHole, List<String> waiting, int totalMb, int allocatedMb, int largestHoleMb, double utilizationPercent, int externalFragmentationMb, List<Integer> remainingHoles, List<MemoryStep> steps) {}
    public record Paging(String algorithm, int frames, List<Integer> references, int hits, int faults, List<List<Integer>> states) { public double hitRatio(){ return references.isEmpty()?0:(double)hits/references.size(); } }
    public record FileEntry(String name, int size, String allocation, List<Integer> blocks, Integer indexBlock) {}
    public record FileOperation(String action, String name, int size) {}
    public record FileStep(int operationIndex, FileOperation operation, boolean succeeded, String message, Map<Integer,String> blocks, Map<String,FileEntry> directory, List<Boolean> bitVector) {}
    public record FileResult(int capacity, Map<Integer,String> blocks, Map<String,FileEntry> directory, List<String> outcomes, List<Boolean> bitVector, List<FileStep> steps) { public int freeBlocks(){return (int)bitVector.stream().filter(b->!b).count();} }
    public record Request(int cylinder, boolean urgent) { public Request { if (cylinder < 0) throw new IllegalArgumentException("Cylinder must be nonnegative"); } }
    public record DiskSchedule(String algorithm, List<Integer> order, int requestCount, int totalMovement, int urgentPosition, int urgentPathIndex, int movementBeforeUrgent) { public double averageMovement(){return requestCount==0?0:(double)totalMovement/requestCount;} }
}
