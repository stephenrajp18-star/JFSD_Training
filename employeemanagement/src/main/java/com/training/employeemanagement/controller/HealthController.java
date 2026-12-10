package com.training.employeemanagement.controller;

import com.training.employeemanagement.common.ApiResponse;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final MongoTemplate mongoTemplate;

    public HealthController(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
        Document ping = mongoTemplate.executeCommand(new Document("ping", 1));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("service", "employeemanagement");
        data.put("database", mongoTemplate.getDb().getName());
        data.put("mongoPing", ping.get("ok"));
        return ResponseEntity.ok(ApiResponse.ok("Service is healthy", data));
    }
}
