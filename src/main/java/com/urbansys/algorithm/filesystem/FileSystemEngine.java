package com.urbansys.algorithm.filesystem;

import com.urbansys.model.Models.FileEntry;
import com.urbansys.model.Models.FileOperation;
import com.urbansys.model.Models.FileResult;
import com.urbansys.model.Models.FileStep;
import java.util.*;

/** Transactional, in-memory block allocation simulator. Failed operations leave state unchanged. */
public final class FileSystemEngine {
    public FileResult run(int capacity, List<FileOperation> operations, String allocation) {
        if (capacity < 32 || capacity > 64 || operations == null || allocation == null || operations.stream().anyMatch(Objects::isNull))
            throw new IllegalArgumentException("Disk capacity must be 32–64 blocks with valid operations");
        String policy = allocation.toLowerCase(Locale.ROOT);
        if (!Set.of("contiguous", "indexed").contains(policy)) throw new IllegalArgumentException("Allocation must be contiguous or indexed");
        var blocks = new LinkedHashMap<Integer,String>();
        var directory = new LinkedHashMap<String,FileEntry>();
        var outcomes = new ArrayList<String>();
        var steps = new ArrayList<FileStep>();
        for (FileOperation op : operations) {
            String name = op.name();
            String outcome; boolean succeeded = true;
            try {
                if (op.action() == null) throw new IllegalArgumentException("Operation action is required");
                switch (op.action().toLowerCase(Locale.ROOT)) {
                    case "create" -> create(capacity, policy, op, blocks, directory);
                    case "read" -> { FileEntry file = directory.get(name); if (file == null) throw new IllegalStateException("File not found"); }
                    case "append" -> append(capacity, policy, op, blocks, directory);
                    case "delete" -> delete(name, blocks, directory);
                    default -> throw new IllegalArgumentException("Unknown operation: " + op.action());
                }
                outcome = switch (op.action().toLowerCase(Locale.ROOT)) {
                    case "create" -> "Created " + name;
                    case "read" -> "Read " + name + " from " + directory.get(name).blocks().size() + " blocks";
                    case "append" -> "Appended " + op.size() + " blocks to " + name;
                    default -> "Deleted " + name;
                };
            } catch (RuntimeException e) { succeeded = false; outcome = "Failed " + op.action() + " " + name + ": " + e.getMessage(); }
            outcomes.add(outcome);
            var snapshot = new ArrayList<Boolean>(); for (int b = 0; b < capacity; b++) snapshot.add(blocks.containsKey(b));
            steps.add(new FileStep(steps.size(), op, succeeded, outcome, Map.copyOf(blocks), Map.copyOf(directory), List.copyOf(snapshot)));
        }
        var bitVector = new ArrayList<Boolean>(); for (int b = 0; b < capacity; b++) bitVector.add(blocks.containsKey(b));
        return new FileResult(capacity, Map.copyOf(blocks), Map.copyOf(directory), List.copyOf(outcomes), List.copyOf(bitVector), List.copyOf(steps));
    }

    private static void create(int capacity, String policy, FileOperation op, Map<Integer,String> blocks, Map<String,FileEntry> directory) {
        String name = op.name(); validateName(name);
        if (directory.containsKey(name)) throw new IllegalArgumentException("Duplicate file name");
        if (op.size() <= 0) throw new IllegalArgumentException("File size must be positive");
        int index = -1, dataBlocks = op.size(); var chosen = new ArrayList<Integer>();
        if (policy.equals("contiguous")) {
            int start = -1, run = 0;
            for (int b = 0; b < capacity; b++) {
                if (!blocks.containsKey(b)) { if (run == 0) start = b; run++; if (run == dataBlocks) break; }
                else { start = -1; run = 0; }
            }
            if (run < dataBlocks) throw new IllegalStateException("No contiguous run of " + dataBlocks + " blocks");
            for (int b = start; b < start + dataBlocks; b++) chosen.add(b);
        } else {
            for (int b = 0; b < capacity && chosen.size() < dataBlocks + 1; b++) if (!blocks.containsKey(b)) chosen.add(b);
            if (chosen.size() < dataBlocks + 1) throw new IllegalStateException("Insufficient free blocks for data and index");
            index = chosen.removeFirst();
        }
        for (int b : chosen) blocks.put(b, name);
        if (index >= 0) blocks.put(index, name + " [index]");
        directory.put(name, new FileEntry(name, op.size(), policy, List.copyOf(chosen), index));
    }

    private static void append(int capacity, String policy, FileOperation op, Map<Integer,String> blocks, Map<String,FileEntry> directory) {
        FileEntry file = directory.get(op.name());
        if (file == null) throw new IllegalStateException("File not found");
        if (op.size() <= 0) throw new IllegalArgumentException("Append size must be positive");
        var extra = new ArrayList<Integer>();
        if (policy.equals("contiguous")) {
            int start = file.blocks().getLast() + 1;
            while (extra.size() < op.size() && start + extra.size() < capacity && !blocks.containsKey(start + extra.size())) extra.add(start + extra.size());
            if (extra.size() < op.size()) throw new IllegalStateException("Adjacent blocks unavailable; contiguous append cannot relocate");
        } else {
            for (int b = 0; b < capacity && extra.size() < op.size(); b++) if (!blocks.containsKey(b)) extra.add(b);
            if (extra.size() < op.size()) throw new IllegalStateException("Insufficient free data blocks");
        }
        for (int b : extra) blocks.put(b, file.name());
        var all = new ArrayList<>(file.blocks()); all.addAll(extra);
        directory.put(file.name(), new FileEntry(file.name(), file.size() + op.size(), policy, List.copyOf(all), file.indexBlock()));
    }
    private static void delete(String name, Map<Integer,String> blocks, Map<String,FileEntry> directory) {
        FileEntry file = directory.remove(name); if (file == null) throw new IllegalStateException("File not found");
        file.blocks().forEach(blocks::remove); if (file.indexBlock() != null) blocks.remove(file.indexBlock());
    }
    private static void validateName(String name) {
        if (name == null || !name.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,63}")) throw new IllegalArgumentException("Invalid file name");
    }
}
