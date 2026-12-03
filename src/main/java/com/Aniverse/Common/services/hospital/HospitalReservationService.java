package com.Aniverse.Common.services.hospital;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;
import com.Aniverse.Common.dto.hospital.HospitalReservationRequest;
import com.Aniverse.Common.dto.hospital.HospitalReservationUpdateRequest;
import com.Aniverse.Common.exception.CustomException;
import com.Aniverse.Common.exception.ErrorCode;
import com.Aniverse.Common.mapper.Pets.Pets_Mapper;
import com.Aniverse.Common.mapper.hospital.HospitalReservationMapper;

@Service
public class HospitalReservationService {
    private static final Set<String> PURPOSES = Set.of("VACCINATION", "CHECKUP", "CONSULTATION", "MEDICATION_CONSULTATION");
    private final HospitalReservationMapper mapper;
    private final Pets_Mapper petsMapper;
    private final HospitalAvailabilityService availabilityService;

    public HospitalReservationService(HospitalReservationMapper mapper, Pets_Mapper petsMapper, HospitalAvailabilityService availabilityService) {
        this.mapper = mapper;
        this.petsMapper = petsMapper;
        this.availabilityService = availabilityService;
    }

    @Transactional("petsTransactionManager")
    public Map<String, Object> create(String userIdValue, String petIdValue, HospitalReservationRequest request) {
        UUID userId = parseUuid(userIdValue, "X-User-Id");
        UUID petId = parseUuid(petIdValue, "petId");
        if (request == null) throw invalid("data");
        if (request.hospitalId() == null || request.hospitalId() <= 0) throw invalid("hospitalId");
        if (request.purpose() == null || !PURPOSES.contains(request.purpose())) throw invalid("purpose");
        if (request.requestedAt() == null || !request.requestedAt().toInstant().isAfter(Instant.now())) throw invalid("requestedAt");
        if (request.memo() != null && request.memo().length() > 1000) throw invalid("memo");

        Map<String, Object> pet = petsMapper.getPetDetail(petId, userId);
        if (pet == null || pet.isEmpty()) throw new CustomException(ErrorCode.PET_NOT_FOUND, Map.of("petId", petId));
        Map<String, Object> hospital = mapper.findReservationHospital(request.hospitalId());
        if (hospital == null || hospital.isEmpty()) throw new CustomException(ErrorCode.HOSPITAL_NOT_FOUND, Map.of("hospitalId", request.hospitalId()));
        Map<String, Object> policy = mapper.findReservationPolicy(request.hospitalId());
        if (policy == null || policy.isEmpty()) throw new CustomException(ErrorCode.HOSPITAL_RESERVATION_UNAVAILABLE, null);
        ZoneId policyZone = ZoneId.of((String) policy.get("timeZone"));
        var localRequestedAt = request.requestedAt().atZoneSameInstant(policyZone);
        Map<String, Object> available = availabilityService.getAvailableTimes(request.hospitalId(), localRequestedAt.toLocalDate());
        @SuppressWarnings("unchecked")
        Map<String, Object> availabilityData = (Map<String, Object>) available.get("data");
        if (!localRequestedAt.toLocalDate().equals(((java.time.LocalDate) availabilityData.get("date")))
                || localRequestedAt.getSecond() != 0 || localRequestedAt.getNano() != 0
                || !((List<?>) availabilityData.get("availableTimes")).contains(localRequestedAt.toLocalTime().toString())) {
            throw new CustomException(ErrorCode.HOSPITAL_RESERVATION_CONFLICT, null);
        }
        Map<String, Object> inserted = mapper.insertHospitalReservation(petId, userId, request.hospitalId(), request.purpose(), request.requestedAt(), request.memo());
        if (inserted == null || inserted.isEmpty()) {
            Map<String, Object> currentPet = petsMapper.getPetDetail(petId, userId);
            if (currentPet == null || currentPet.isEmpty()) throw new CustomException(ErrorCode.PET_NOT_FOUND, Map.of("petId", petId));
            Map<String, Object> currentHospital = mapper.findReservationHospital(request.hospitalId());
            if (currentHospital == null || currentHospital.isEmpty())
                throw new CustomException(ErrorCode.HOSPITAL_NOT_FOUND, Map.of("hospitalId", request.hospitalId()));
            throw new CustomException(ErrorCode.HOSPITAL_RESERVATION_CONFLICT, null);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("reservationId", inserted.get("reservationId"));
        data.put("petId", petId);
        data.put("hospitalId", request.hospitalId());
        data.put("purpose", request.purpose());
        data.put("requestedAt", request.requestedAt());
        data.put("confirmedAt", null);
        data.put("memo", request.memo());
        data.put("status", "PENDING");
        data.put("isConfirmed", false);
        data.put("canModify", true);
        data.put("version", inserted.get("version"));
        data.put("isMock", inserted.get("isMock"));
        data.put("createdAt", inserted.get("createdAt"));
        return Map.of("code", 201, "msg", "reservation request saved", "data", data);
    }

    @Transactional("petsTransactionManager")
    public Map<String, Object> update(String userIdHeader, String petIdValue, long reservationId,
            HospitalReservationUpdateRequest request) {
        UUID userId = parseUuid(userIdHeader, "X-User-Id");
        UUID petId = parseUuid(petIdValue, "petId");
        if (reservationId <= 0) throw invalid("reservationId");
        if (request == null) throw invalid("data");
        if (request.version() == null || request.version() < 0) throw invalid("version");
        if (request.requestedAt() == null || !request.requestedAt().toInstant().isAfter(Instant.now())) throw invalid("requestedAt");
        if (request.memo() != null && request.memo().length() > 1000) throw invalid("memo");

        Map<String, Object> current = mapper.lockMyReservation(reservationId, petId, userId, request.requestedAt());
        if (current == null || current.isEmpty()) throw new CustomException(ErrorCode.RESERVATION_NOT_FOUND, null);
        if (!"PENDING".equals(current.get("status")) || ((Number) current.get("version")).longValue() != request.version())
            throw new CustomException(ErrorCode.RESERVATION_CHANGED, null);

        if (!Boolean.TRUE.equals(current.get("sameTime"))) {
            long hospitalId = ((Number) current.get("hospitalId")).longValue();
            Map<String, Object> policy = mapper.findReservationPolicy(hospitalId);
            if (policy == null || policy.isEmpty()) throw new CustomException(ErrorCode.HOSPITAL_RESERVATION_UNAVAILABLE, null);
            var local = request.requestedAt().atZoneSameInstant(ZoneId.of((String) policy.get("timeZone")));
            @SuppressWarnings("unchecked")
            Map<String, Object> data = (Map<String, Object>) availabilityService.getAvailableTimes(hospitalId, local.toLocalDate()).get("data");
            if (local.getSecond() != 0 || local.getNano() != 0 || !((List<?>) data.get("availableTimes")).contains(local.toLocalTime().toString()))
                throw new CustomException(ErrorCode.HOSPITAL_RESERVATION_CONFLICT, null);
        }
        Map<String, Object> updated;
        try {
            updated = mapper.updatePendingReservation(reservationId, petId, userId, request.version(), request.requestedAt(), request.memo());
        } catch (DuplicateKeyException e) {
            throw new CustomException(ErrorCode.HOSPITAL_RESERVATION_CONFLICT, null);
        }
        if (updated == null || updated.isEmpty()) throw new CustomException(ErrorCode.RESERVATION_CHANGED, null);
        Map<String, Object> data = new LinkedHashMap<>(updated);
        data.put("requestedAt", request.requestedAt());
        data.put("memo", request.memo());
        data.put("isConfirmed", false);
        data.put("canModify", true);
        return Map.of("code", 200, "msg", "success", "data", data);
    }

    private UUID parseUuid(String value, String field) {
        if (value == null || value.isBlank()) {
            if (field.equals("X-User-Id")) throw new CustomException(ErrorCode.MISSING_USER_HEADER, null);
            throw invalid(field);
        }
        try { return UUID.fromString(value); }
        catch (IllegalArgumentException e) { throw new CustomException(ErrorCode.INVALID_UUID, Map.of("field", field)); }
    }

    private CustomException invalid(String field) {
        return new CustomException(ErrorCode.INVALID_PARAMETER, Map.of("field", field));
    }
}
