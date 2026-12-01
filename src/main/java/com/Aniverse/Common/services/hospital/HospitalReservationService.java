package com.Aniverse.Common.services.hospital;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.Aniverse.Common.dto.hospital.HospitalReservationRequest;
import com.Aniverse.Common.exception.CustomException;
import com.Aniverse.Common.exception.ErrorCode;
import com.Aniverse.Common.mapper.Pets.Pets_Mapper;
import com.Aniverse.Common.mapper.hospital.HospitalReservationMapper;

@Service
public class HospitalReservationService {
    private static final Set<String> PURPOSES = Set.of("VACCINATION", "CHECKUP", "CONSULTATION", "MEDICATION_CONSULTATION");
    private final HospitalReservationMapper mapper;
    private final Pets_Mapper petsMapper;

    public HospitalReservationService(HospitalReservationMapper mapper, Pets_Mapper petsMapper) {
        this.mapper = mapper;
        this.petsMapper = petsMapper;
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
        data.put("isMock", inserted.get("isMock"));
        data.put("createdAt", inserted.get("createdAt"));
        return Map.of("code", 201, "msg", "reservation request saved", "data", data);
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
