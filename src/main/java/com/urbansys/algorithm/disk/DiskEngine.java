package com.urbansys.algorithm.disk;

import com.urbansys.model.Models.DiskSchedule;
import com.urbansys.model.Models.Request;
import java.util.*;

/** Deterministic disk schedulers. The returned path includes the start cylinder and physical travel points. */
public final class DiskEngine {
    public DiskSchedule run(int size, int head, int direction, List<Request> requests, String algorithm) {
        if (size < 200 || size > 1000 || head < 0 || head >= size || requests == null
                || requests.stream().anyMatch(r -> r == null || r.cylinder() >= size)) {
            throw new IllegalArgumentException("Invalid disk size, head or request");
        }
        if (direction != -1 && direction != 1) throw new IllegalArgumentException("Direction must be -1 or 1");
        if (algorithm == null) throw new IllegalArgumentException("Algorithm is required");
        String a = algorithm.toUpperCase(Locale.ROOT);
        var path = new ArrayList<Integer>(); path.add(head);
        var served = new ArrayList<Request>();
        var servedPathIndices = new ArrayList<Integer>();
        var queue = new ArrayList<>(requests);
        int pos = head;
        if (queue.isEmpty() && !List.of("FCFS", "SSTF", "SCAN", "C-SCAN", "LOOK", "C-LOOK").contains(a))
            throw new IllegalArgumentException("Unknown disk algorithm: " + algorithm);
        if (queue.isEmpty()) return new DiskSchedule(algorithm, List.copyOf(path), 0, 0, -1, -1, -1);
        switch (a) {
            case "FCFS" -> { pos = serve(path, served, servedPathIndices, pos, queue); }
            case "SSTF" -> { while (!queue.isEmpty()) { final int at = pos;
                Request r = queue.stream().min(Comparator.comparingInt(x -> Math.abs(x.cylinder() - at))).orElseThrow();
                queue.remove(r); pos = serveOne(path, served, servedPathIndices, pos, r);
            } }
            case "SCAN", "C-SCAN", "LOOK", "C-LOOK" -> {
                var low = new ArrayList<Request>(); var high = new ArrayList<Request>();
                for (Request r : queue) (r.cylinder() < head ? low : high).add(r);
                low.sort(Comparator.comparingInt(Request::cylinder)); high.sort(Comparator.comparingInt(Request::cylinder));
                boolean up = direction > 0;
                switch (a) {
                    case "SCAN" -> {
                        pos = serve(path, served, servedPathIndices, pos, up ? high : reverse(low));
                        pos = move(path, pos, up ? size - 1 : 0);
                        pos = serve(path, served, servedPathIndices, pos, up ? reverse(low) : high);
                    }
                    case "C-SCAN" -> {
                        pos = serve(path, served, servedPathIndices, pos, up ? high : reverse(low));
                        pos = move(path, pos, up ? size - 1 : 0);
                        pos = move(path, pos, up ? 0 : size - 1);
                        pos = serve(path, served, servedPathIndices, pos, up ? low : reverse(high));
                    }
                    case "LOOK" -> {
                        pos = serve(path, served, servedPathIndices, pos, up ? high : reverse(low));
                        pos = serve(path, served, servedPathIndices, pos, up ? reverse(low) : high);
                    }
                    case "C-LOOK" -> {
                        List<Request> first = up ? high : reverse(low), second = up ? low : reverse(high);
                        pos = serve(path, served, servedPathIndices, pos, first);
                        if (!second.isEmpty()) pos = move(path, pos, second.getFirst().cylinder());
                        pos = serve(path, served, servedPathIndices, pos, second);
                    }
                }
            }
            default -> throw new IllegalArgumentException("Unknown disk algorithm: " + algorithm);
        }
        int movement = distance(path, path.size());
        int urgentPosition = -1, urgentPathIndex = -1, beforeUrgent = -1;
        for (int i = 0; i < served.size(); i++) if (served.get(i).urgent()) {
            urgentPosition = i + 1;
            urgentPathIndex = servedPathIndices.get(i);
            // The seek to the urgent cylinder is included; boundary/circular travel before it is included too.
            beforeUrgent = distance(path, servedPathIndices.get(i) + 1);
            break;
        }
        return new DiskSchedule(algorithm, List.copyOf(path), requests.size(), movement, urgentPosition, urgentPathIndex, beforeUrgent);
    }

    private static int distance(List<Integer> path, int endExclusive) {
        int sum = 0; for (int i = 1; i < Math.min(endExclusive, path.size()); i++) sum += Math.abs(path.get(i) - path.get(i - 1)); return sum;
    }
    private static int serve(List<Integer> path, List<Request> served, List<Integer> indices, int pos, List<Request> requests) {
        for (Request r : requests) pos = serveOne(path, served, indices, pos, r); return pos;
    }
    private static int serveOne(List<Integer> path, List<Request> served, List<Integer> indices, int pos, Request request) {
        pos = move(path, pos, request.cylinder()); served.add(request); indices.add(path.size() - 1); return pos;
    }
    private static int move(List<Integer> path, int from, int to) { path.add(to); return to; }
    private static List<Request> reverse(List<Request> source) { var copy = new ArrayList<>(source); Collections.reverse(copy); return copy; }
}
