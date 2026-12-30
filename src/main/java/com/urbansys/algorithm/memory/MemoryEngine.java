package com.urbansys.algorithm.memory;

import com.urbansys.model.Models.Allocation;
import com.urbansys.model.Models.Process;
import com.urbansys.model.Models.MemoryStep;
import java.util.*;

public final class MemoryEngine {
    public Allocation run(List<Integer> holes, List<Process> processes, String strategy) {
        if (holes == null || holes.isEmpty() || processes == null || processes.isEmpty() || strategy == null || holes.stream().anyMatch(x -> x == null || x < 0)
                || processes.stream().anyMatch(Objects::isNull)) throw new IllegalArgumentException("Invalid memory input");
        String policy = strategy.toUpperCase(Locale.ROOT);
        if (!Set.of("FIRST FIT", "BEST FIT", "WORST FIT").contains(policy)) throw new IllegalArgumentException("Unknown memory strategy: " + strategy);
        if (processes.stream().map(Process::id).distinct().count() != processes.size()
                || processes.stream().map(Process::name).distinct().count() != processes.size()) throw new IllegalArgumentException("Process identifiers and names must be unique");
        var remaining = new ArrayList<>(holes);
        var assigned = new LinkedHashMap<String,Integer>();
        var waiting = new ArrayList<String>();
        var steps = new ArrayList<MemoryStep>();
        int processIndex = 0;
        for (Process process : processes) {
            int choice = -1;
            for (int i = 0; i < remaining.size(); i++) if (remaining.get(i) >= process.memoryMb() && (choice < 0 || switch (policy) {
                case "FIRST FIT" -> false;
                case "BEST FIT" -> remaining.get(i) < remaining.get(choice);
                case "WORST FIT" -> remaining.get(i) > remaining.get(choice);
                default -> false;
            })) choice = i;
            if (choice < 0) waiting.add(process.name());
            else { assigned.put(process.name(), remaining.get(choice)); remaining.set(choice, remaining.get(choice) - process.memoryMb()); }
            steps.add(new MemoryStep(processIndex++, process.name(), process.memoryMb(), choice, List.copyOf(remaining)));
        }
        int total = holes.stream().mapToInt(Integer::intValue).sum();
        int used = processes.stream().filter(p -> assigned.containsKey(p.name())).mapToInt(Process::memoryMb).sum();
        int free = remaining.stream().mapToInt(Integer::intValue).sum();
        int largest = remaining.stream().mapToInt(Integer::intValue).max().orElse(0);
        return new Allocation(strategy, Map.copyOf(assigned), List.copyOf(waiting), total, used, largest,
                total == 0 ? 0 : 100.0 * used / total, free - largest, List.copyOf(remaining), List.copyOf(steps));
    }
}
