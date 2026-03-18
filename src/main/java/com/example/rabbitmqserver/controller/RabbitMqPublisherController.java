package com.example.rabbitmqserver.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.rabbitmqserver.service.RandomMessagePublisherService;

@RestController
@RequestMapping("/api/publisher")
public class RabbitMqPublisherController {

    private final RandomMessagePublisherService publisherService;

    public RabbitMqPublisherController(RandomMessagePublisherService publisherService) {
        this.publisherService = publisherService;
    }

    @PostMapping("/start")
    public ResponseEntity<Map<String, Object>> start() {
        String result = publisherService.start();
        return ResponseEntity.ok(Map.of("result", result, "running", publisherService.isRunning()));
    }

    @PostMapping("/stop")
    public ResponseEntity<Map<String, Object>> stop() {
        String result = publisherService.stop();
        return ResponseEntity.ok(Map.of("result", result, "running", publisherService.isRunning()));
    }

    @PostMapping("/status")
    public ResponseEntity<Map<String, Object>> status() {
        return ResponseEntity.ok(Map.of("running", publisherService.isRunning()));
    }
}
