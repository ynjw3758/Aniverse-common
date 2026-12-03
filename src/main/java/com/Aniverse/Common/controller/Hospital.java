package com.Aniverse.Common.controller;

import java.util.Map;
import java.time.LocalDate;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.Aniverse.Common.services.hospital.HospitalSearchService;
import com.Aniverse.Common.services.hospital.HospitalReservationService;
import com.Aniverse.Common.services.hospital.HospitalAvailabilityService;
import com.Aniverse.Common.dto.hospital.HospitalReservationRequest;
import com.Aniverse.Common.dto.hospital.HospitalReservationUpdateRequest;

@RestController
@RequestMapping("/Pets-social/Common")
public class Hospital {
    private final HospitalSearchService service;
    private final HospitalReservationService reservationService;
    private final HospitalAvailabilityService availabilityService;

    public Hospital(HospitalSearchService service, HospitalReservationService reservationService, HospitalAvailabilityService availabilityService) {
        this.service = service;
        this.reservationService = reservationService;
        this.availabilityService = availabilityService;
    }

    @GetMapping("/api/hospitals/{hospitalId}/available-times")
    public ResponseEntity<Map<String, Object>> getAvailableTimes(@PathVariable("hospitalId") long hospitalId,
            @RequestParam("date") LocalDate date, @RequestHeader("X-User-Id") String userId) {
        return ResponseEntity.ok(availabilityService.getAvailableTimesForUser(hospitalId, date, userId));
    }

    @GetMapping("/api/hospitals")
    public ResponseEntity<Map<String, Object>> search(
            @RequestParam("keyword") String keyword,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {
    	
        return ResponseEntity.ok(service.search(keyword, page, size));
    }

    @PostMapping("/api/me/pets/{petId}/hospital-reservations")
    public ResponseEntity<Map<String, Object>> createReservation(@PathVariable("petId") String petId,
            @RequestHeader("X-User-Id") String userId, @RequestBody HospitalReservationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reservationService.create(userId, petId, request));
    }

    @PatchMapping("/api/me/pets/{petId}/hospital-reservations/{reservationId}")
    public ResponseEntity<Map<String, Object>> updateReservation(@PathVariable("petId") String petId,
            @PathVariable("reservationId") long reservationId, @RequestHeader("X-User-Id") String userId,
            @RequestBody HospitalReservationUpdateRequest request) {
        return ResponseEntity.ok(reservationService.update(userId, petId, reservationId, request));
    }
}
