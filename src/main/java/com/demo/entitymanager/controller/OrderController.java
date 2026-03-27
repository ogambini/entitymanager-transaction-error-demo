package com.demo.entitymanager.controller;

import com.demo.entitymanager.service.BuggyOrderService;
import com.demo.entitymanager.service.MetricsStore;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class OrderController {

    private final BuggyOrderService buggyService;
    private final MetricsStore metrics;

    public OrderController(BuggyOrderService buggyService, MetricsStore metrics) {
        this.buggyService = buggyService;
        this.metrics = metrics;
    }

    /**
     * BUGGY endpoint — uses @PersistenceContext + manual EntityTransaction.
     * Safe under sequential load. Fails under concurrent load.
     */
    @PostMapping("/buggy/order")
    public ResponseEntity<Map<String, String>> buggyOrder(
            @RequestParam(defaultValue = "Widget") String product,
            @RequestParam(defaultValue = "1") int quantity) {

        String result = buggyService.saveOrder(product, quantity);
        boolean ok = result.equals("OK");
        return ResponseEntity
                .status(ok ? 200 : 500)
                .body(Map.of(
                    "status",  ok ? "success" : "error",
                    "message", result,
                    "thread",  Thread.currentThread().getName()
                ));
    }

    /**
     * Metrics snapshot — polled by the dashboard every second.
     */
    @GetMapping("/metrics")
    public ResponseEntity<Map<String, Object>> metrics() {
        return ResponseEntity.ok(Map.of(
            "total",    metrics.getTotalRequests(),
            "success",  metrics.getSuccessCount(),
            "failure",  metrics.getFailureCount(),
            "errors",   metrics.getRecentErrors()
        ));
    }

    /**
     * Reset counters between test runs.
     */
    @PostMapping("/metrics/reset")
    public ResponseEntity<Map<String, String>> reset() {
        metrics.reset();
        return ResponseEntity.ok(Map.of("status", "reset"));
    }
}
