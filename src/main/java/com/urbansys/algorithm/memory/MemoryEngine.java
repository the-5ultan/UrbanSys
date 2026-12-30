package com.urbansys.algorithm.memory;

import com.urbansys.model.Models.*;
import java.util.*;

public final class MemoryEngine {
    public Allocation run(List<Integer> holes, List<Process> processes, String strategy) {
        if (holes == null || processes == null || holes.stream().anyMatch(x -> x == null || x < 0)) throw new IllegalArgumentException("Invalid memory input");
        var remaining = new ArrayList<>(holes); var assigned = new LinkedHashMap<String,Integer>(); var waiting = new ArrayList<String>();
        for (Process p : processes) { int choice=-1; for(int i=0;i<remaining.size();i++) if(remaining.get(i)>=p.memoryMb() && (choice<0 || switch(strategy.toUpperCase(Locale.ROOT)){case "FIRST FIT" -> false; case "BEST FIT" -> remaining.get(i)<remaining.get(choice); case "WORST FIT" -> remaining.get(i)>remaining.get(choice); default -> throw new IllegalArgumentException("Unknown memory strategy: "+strategy);})) choice=i;
            if(choice<0) waiting.add(p.name()); else {assigned.put(p.name(),remaining.get(choice)); remaining.set(choice,remaining.get(choice)-p.memoryMb());}
        }
        int total=holes.stream().mapToInt(Integer::intValue).sum(), used=assigned.isEmpty()?0:processes.stream().filter(p->assigned.containsKey(p.name())).mapToInt(Process::memoryMb).sum(), free=remaining.stream().mapToInt(Integer::intValue).sum(), largest=remaining.stream().mapToInt(Integer::intValue).max().orElse(0);
        return new Allocation(strategy,Map.copyOf(assigned),List.copyOf(waiting),total,used,largest, total==0?0:100.0*used/total, free-largest);
    }
}
