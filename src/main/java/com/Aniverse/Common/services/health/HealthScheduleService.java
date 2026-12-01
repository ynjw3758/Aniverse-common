package com.Aniverse.Common.services.health;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.Aniverse.Common.dto.health.HealthScheduleRequest;
import com.Aniverse.Common.exception.CustomException;
import com.Aniverse.Common.exception.ErrorCode;
import com.Aniverse.Common.mapper.health.HealthScheduleMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class HealthScheduleService {
    private static final Set<String> TYPES = Set.of("VACCINATION", "MEDICATION", "HOSPITAL_VISIT", "CHECKUP", "OTHER");
    private final HealthScheduleMapper mapper;
    private final ObjectMapper objectMapper;

    public HealthScheduleService(HealthScheduleMapper mapper, ObjectMapper objectMapper) {
        this.mapper = mapper;
        this.objectMapper = objectMapper;
    }

    @Transactional("petsTransactionManager")
    public Map<String, Object> create(String userIdValue, String petIdValue, HealthScheduleRequest request) {
        UUID userId = parseUuid(userIdValue, "X-User-Id");
        UUID petId = parseUuid(petIdValue, "petId");
        if (request == null) throw invalid("data");
        if (request.scheduleType() == null || !TYPES.contains(request.scheduleType())) throw invalid("scheduleType");
        if (request.title() == null || request.title().isBlank() || request.title().length() > 100) throw invalid("title");
        if (request.memo() != null && request.memo().length() > 1000) throw invalid("memo");
        if (request.allDay() == null) throw invalid("allDay");
        if (request.allDay()) {
            if (request.scheduledDate() == null || request.scheduledAt() != null) throw invalid("scheduledDate");
        } else if (request.scheduledAt() == null || request.scheduledDate() != null) {
            throw invalid("scheduledAt");
        }
        Map<String, Object> details = request.details() == null ? Map.of() : request.details();
        String detailsJson;
        try {
            detailsJson = objectMapper.writeValueAsString(details);
        } catch (JsonProcessingException e) {
            throw invalid("details");
        }
        Map<String, Object> inserted = mapper.insertHealthSchedule(petId, userId, request.scheduleType(), request.scheduledDate(), request.scheduledAt(), request.allDay(),
                request.title().trim(), request.memo(), detailsJson);
        if (inserted == null || inserted.isEmpty()) throw new CustomException(ErrorCode.PET_NOT_FOUND, Map.of("petId", petId));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("scheduleId", inserted.get("scheduleId"));
        data.put("scheduleType", request.scheduleType());
        data.put("scheduledAt", request.scheduledAt());
        data.put("scheduledDate", request.scheduledDate());
        data.put("allDay", request.allDay());
        data.put("title", request.title().trim());
        data.put("memo", request.memo());
        data.put("details", details);
        data.put("status", "SCHEDULED");
        data.put("createdAt", inserted.get("createdAt"));
        data.put("updatedAt", inserted.get("updatedAt"));
        return Map.of("code", 201, "msg", "success", "data", data);
    }

    private UUID parseUuid(String value, String field) {
        if (value == null || value.isBlank()) {
            if ("X-User-Id".equals(field)) throw new CustomException(ErrorCode.MISSING_USER_HEADER, null);
            throw invalid(field);
        }
        try { return UUID.fromString(value); }
        catch (IllegalArgumentException e) { throw new CustomException(ErrorCode.INVALID_UUID, Map.of("field", field)); }
    }

    private CustomException invalid(String field) {
        return new CustomException(ErrorCode.INVALID_PARAMETER, Map.of("field", field));
    }
}
