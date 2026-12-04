package com.banking.transaction.simulator;

import com.banking.transaction.model.TransactionRequest;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Immutable generated workload: the requests in submission order and
 * the kind of each request.
 */
public final class SimulatedWorkload {

    private final List<TransactionRequest> requests;
    private final List<RequestKind> kinds;

    SimulatedWorkload(List<TransactionRequest> requests,
                      List<RequestKind> kinds) {

        if (requests.size() != kinds.size()) {
            throw new IllegalArgumentException("Size mismatch");
        }
        this.requests = List.copyOf(requests);
        this.kinds = List.copyOf(kinds);
    }

    public List<TransactionRequest> getRequests() {
        return requests;
    }

    public RequestKind kindOf(int index) {
        return kinds.get(index);
    }

    public int size() {
        return requests.size();
    }

    public Map<RequestKind, Integer> kindCounts() {

        Map<RequestKind, Integer> counts = new EnumMap<>(RequestKind.class);
        for (RequestKind kind : RequestKind.values()) {
            counts.put(kind, 0);
        }
        for (RequestKind kind : kinds) {
            counts.merge(kind, 1, Integer::sum);
        }
        return Collections.unmodifiableMap(counts);
    }
}
