package com.Aniverse.Common.controller;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.Aniverse.Common.dto.health.HealthScheduleRequest;
import com.Aniverse.Common.services.health.HealthScheduleService;

@RestController
@RequestMapping("/Pets-social/Common")
public class Health {
    private final HealthScheduleService service;
    public Health(HealthScheduleService service) { this.service = service; }

    @PostMapping("/api/me/pets/{petId}/health/schedules")
    public ResponseEntity<Map<String, Object>> create(@PathVariable("petId") String petId,
            @RequestHeader("X-User-Id") String userId, @RequestBody HealthScheduleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(userId, petId, request));
    }
}
