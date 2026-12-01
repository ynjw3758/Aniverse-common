package com.Aniverse.Common.dto.health;

import java.util.Map;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record HealthScheduleRequest(String scheduleType, OffsetDateTime scheduledAt, LocalDate scheduledDate,
                                    Boolean allDay, String title, String memo, Map<String, Object> details) {}
