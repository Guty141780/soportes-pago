package com.soportespagos.controller;

import com.soportespagos.dto.ApiResponse;
import com.soportespagos.service.ApplicationStatusService;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final ApplicationStatusService applicationStatusService;

    public HealthController(ApplicationStatusService applicationStatusService) {
        this.applicationStatusService = applicationStatusService;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> health() {
        return ApiResponse.success(applicationStatusService.getStatus());
    }
}
