package com.banking.transaction.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Progress of one background simulation started from the UI.
 *
 * <p>Written by the simulation thread, read by HTTP request threads;
 * every method is synchronized and snapshot() returns a copy.
 */
final class SimulationJob {

    enum Status { RUNNING, COMPLETED, FAILED }

    private final int requests;
    private final List<Integer> workers;
    private final long startedAtMillis = System.currentTimeMillis();
    private final List<Map<String, Object>> runs = new ArrayList<>();

    private Status status = Status.RUNNING;
    private String phase = "Starting";
    private String error;
    private long finishedAtMillis;

    SimulationJob(int requests, List<Integer> workers) {
        this.requests = requests;
        this.workers = List.copyOf(workers);
    }

    synchronized void phase(String phase) {
        this.phase = phase;
    }

    synchronized void addRun(Map<String, Object> run) {
        runs.add(Map.copyOf(run));
    }

    synchronized void complete() {
        status = Status.COMPLETED;
        phase = "Completed";
        finishedAtMillis = System.currentTimeMillis();
    }

    synchronized void fail(String message) {
        status = Status.FAILED;
        phase = "Failed";
        error = message;
        finishedAtMillis = System.currentTimeMillis();
    }

    synchronized Map<String, Object> snapshot() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("status", status.name());
        map.put("phase", phase);
        map.put("requests", requests);
        map.put("workers", workers);
        map.put("completedRuns", runs.size());
        map.put("totalRuns", workers.size());
        map.put("elapsedMs", (finishedAtMillis == 0
                ? System.currentTimeMillis() : finishedAtMillis)
                - startedAtMillis);
        map.put("runs", List.copyOf(runs));
        map.put("allCorrect", runs.stream()
                .allMatch(run -> Boolean.TRUE.equals(run.get("correct"))));
        if (error != null) {
            map.put("error", error);
        }
        return map;
    }
}
