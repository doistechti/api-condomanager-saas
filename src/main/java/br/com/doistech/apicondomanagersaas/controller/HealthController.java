package br.com.doistech.apicondomanagersaas.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class HealthController {

    private ResponseEntity<Map<String, Object>> upResponse() {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", "UP");
        response.put("service", "api-condomanager-saas");
        response.put("message", "Servico em pe");
        response.put("timestamp", OffsetDateTime.now().toString());

        return ResponseEntity.ok(response);
    }

    @GetMapping("/")
    public ResponseEntity<Map<String, Object>> root() {
        return upResponse();
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return upResponse();
    }

    @GetMapping("/api/v1/health")
    public ResponseEntity<Map<String, Object>> apiHealth() {
        return upResponse();
    }
}
