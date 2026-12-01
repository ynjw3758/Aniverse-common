package com.Aniverse.Common.mapper.health;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface HealthScheduleMapper {
    Map<String, Object> insertHealthSchedule(@Param("petId") UUID petId, @Param("userId") UUID userId,
            @Param("scheduleType") String scheduleType, @Param("scheduledDate") LocalDate scheduledDate,
            @Param("scheduledAt") OffsetDateTime scheduledAt, @Param("allDay") boolean allDay,
            @Param("title") String title, @Param("memo") String memo, @Param("detailsJson") String detailsJson);
}
