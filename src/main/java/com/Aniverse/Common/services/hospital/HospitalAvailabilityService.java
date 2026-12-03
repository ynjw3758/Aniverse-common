package com.Aniverse.Common.services.hospital;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.Aniverse.Common.exception.CustomException;
import com.Aniverse.Common.exception.ErrorCode;
import com.Aniverse.Common.mapper.hospital.HospitalReservationMapper;

@Service
public class HospitalAvailabilityService {
    private final HospitalReservationMapper mapper;
    public HospitalAvailabilityService(HospitalReservationMapper mapper) { this.mapper = mapper; }

    @Transactional(value = "petsTransactionManager", readOnly = true)
    public Map<String, Object> getAvailableTimesForUser(long hospitalId, LocalDate date, String userIdHeader) {
        if (userIdHeader == null || userIdHeader.isBlank()) throw new CustomException(ErrorCode.MISSING_USER_HEADER, null);
        UUID userId;
        try { userId = UUID.fromString(userIdHeader); }
        catch (IllegalArgumentException e) { throw new CustomException(ErrorCode.INVALID_UUID, Map.of("field", "userId")); }
        Map<String, Object> result = getAvailableTimes(hospitalId, date);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) result.get("data");
        List<Map<String, Object>> reservations = mapper.findMyReservations(hospitalId, date, userId);
        data.put("hasMyReservation", !reservations.isEmpty());
        data.put("myReservations", reservations);
        return result;
    }

    @Transactional(value = "petsTransactionManager", readOnly = true)
    public Map<String, Object> getAvailableTimes(long hospitalId, LocalDate date) {
        if (hospitalId <= 0) throw invalid("hospitalId");
        if (date == null) throw invalid("date");
        Map<String, Object> hospital = mapper.findReservationHospital(hospitalId);
        if (hospital == null || hospital.isEmpty()) throw new CustomException(ErrorCode.HOSPITAL_NOT_FOUND, Map.of("hospitalId", hospitalId));
        Map<String, Object> policy = mapper.findReservationPolicy(hospitalId);
        if (policy == null || policy.isEmpty()) throw new CustomException(ErrorCode.HOSPITAL_RESERVATION_UNAVAILABLE, null);
        ZoneId zone = ZoneId.of((String) policy.get("timeZone"));
        LocalTime open = LocalTime.parse((String) policy.get("openTime"));
        LocalTime close = LocalTime.parse((String) policy.get("closeTime"));
        LocalTime breakStart = LocalTime.parse((String) policy.get("breakStart"));
        LocalTime breakEnd = LocalTime.parse((String) policy.get("breakEnd"));
        LocalTime last = LocalTime.parse((String) policy.get("lastBookingTime"));
        int step = ((Number) policy.get("slotMinutes")).intValue();
        Set<String> occupied = new HashSet<>(mapper.findOccupiedTimes(hospitalId, date));
        List<String> times = new ArrayList<>();
        for (LocalTime slot = open; !slot.isAfter(last) && slot.isBefore(close); slot = slot.plusMinutes(step)) {
            LocalTime end = slot.plusMinutes(step);
            if (end.isBefore(slot) || end.isAfter(close)) break;
            if (slot.isBefore(breakEnd) && end.isAfter(breakStart)) continue;
            if (!date.atTime(slot).atZone(zone).toInstant().isAfter(Instant.now())) continue;
            if (!occupied.contains(slot.toString())) times.add(slot.toString());
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("hospitalId", hospitalId);
        data.put("date", date);
        data.put("availableTimes", times);
        return Map.of("code", 200, "msg", "success", "data", data);
    }

    private CustomException invalid(String field) {
        return new CustomException(ErrorCode.INVALID_PARAMETER, Map.of("field", field));
    }
}
