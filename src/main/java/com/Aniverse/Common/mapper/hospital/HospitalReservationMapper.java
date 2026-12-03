package com.Aniverse.Common.mapper.hospital;

import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface HospitalReservationMapper {
    Map<String, Object> findReservationHospital(@Param("hospitalId") long hospitalId);
    Map<String, Object> findReservationPolicy(@Param("hospitalId") long hospitalId);
    List<String> findOccupiedTimes(@Param("hospitalId") long hospitalId, @Param("date") LocalDate date);
    List<Map<String, Object>> findMyReservations(@Param("hospitalId") long hospitalId,
            @Param("date") LocalDate date, @Param("userId") UUID userId);
    Map<String, Object> lockMyReservation(@Param("reservationId") long reservationId, @Param("petId") UUID petId,
            @Param("userId") UUID userId, @Param("requestedAt") OffsetDateTime requestedAt);
    Map<String, Object> updatePendingReservation(@Param("reservationId") long reservationId, @Param("petId") UUID petId,
            @Param("userId") UUID userId, @Param("version") long version,
            @Param("requestedAt") OffsetDateTime requestedAt, @Param("memo") String memo);
    Map<String, Object> insertHospitalReservation(@Param("petId") UUID petId, @Param("userId") UUID userId,
            @Param("hospitalId") long hospitalId, @Param("purpose") String purpose,
            @Param("requestedAt") OffsetDateTime requestedAt, @Param("memo") String memo);
}
