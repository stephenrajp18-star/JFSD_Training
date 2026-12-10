package com.example.approvalflow.service;

import com.example.approvalflow.model.ApprovalRequest;
import com.example.approvalflow.repository.RequestRepository;
import org.springframework.stereotype.Service;

import java.time.Year;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class RequestNumberService {

    private final RequestRepository requestRepository;
    private final Map<Integer, AtomicLong> yearlyCounters = new ConcurrentHashMap<>();

    public RequestNumberService(RequestRepository requestRepository) {
        this.requestRepository = requestRepository;
    }

    /**
     * Generates a concurrency-safe sequential request number (REQ-YYYY-NNNNNN)
     * without requiring a third MongoDB counter collection.
     */
    public synchronized String nextRequestNo() {
        int year = Year.now().getValue();
        String prefix = "REQ-" + year + "-";
        AtomicLong counter = yearlyCounters.computeIfAbsent(year, y -> new AtomicLong(loadMaxSuffix(prefix)));
        long nextSeq = counter.incrementAndGet();
        return String.format("%s%06d", prefix, nextSeq);
    }

    public synchronized void resyncFromDatabase() {
        int year = Year.now().getValue();
        String prefix = "REQ-" + year + "-";
        yearlyCounters.put(year, new AtomicLong(loadMaxSuffix(prefix)));
    }

    private long loadMaxSuffix(String prefix) {
        return requestRepository.findTopByRequestNoStartingWithOrderByRequestNoDesc(prefix)
                .map(ApprovalRequest::getRequestNo)
                .map(no -> no.substring(prefix.length()))
                .map(s -> {
                    try {
                        return Long.parseLong(s);
                    } catch (NumberFormatException e) {
                        return 0L;
                    }
                })
                .orElse(0L);
    }
}
