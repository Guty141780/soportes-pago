package com.soportespagos.service;

import java.time.Instant;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class ApplicationStatusService {

    public Map<String, Object> getStatus() {
        return Map.of(
                "status", "UP",
                "timestamp", Instant.now()
        );
    }
}
