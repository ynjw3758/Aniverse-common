package com.Aniverse.Common.mapper.hospital;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface HospitalReservationMapper {
    Map<String, Object> findReservationHospital(@Param("hospitalId") long hospitalId);
    Map<String, Object> insertHospitalReservation(@Param("petId") UUID petId, @Param("userId") UUID userId,
            @Param("hospitalId") long hospitalId, @Param("purpose") String purpose,
            @Param("requestedAt") OffsetDateTime requestedAt, @Param("memo") String memo);
}
