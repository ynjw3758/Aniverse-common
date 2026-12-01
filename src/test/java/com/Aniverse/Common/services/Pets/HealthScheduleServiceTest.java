package com.Aniverse.Common.services.Pets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import com.Aniverse.Common.dto.health.HealthScheduleRequest;
import com.Aniverse.Common.services.health.HealthScheduleService;
import com.Aniverse.Common.exception.CustomException;
import com.Aniverse.Common.exception.ErrorCode;
import com.Aniverse.Common.mapper.health.HealthScheduleMapper;
import com.fasterxml.jackson.databind.ObjectMapper;

class HealthScheduleServiceTest {
    private final HealthScheduleMapper mapper = mock(HealthScheduleMapper.class);
    private final HealthScheduleService service = new HealthScheduleService(mapper, new ObjectMapper());
    private final String user = UUID.randomUUID().toString();
    private final String pet = UUID.randomUUID().toString();

    @Test void createsTimedSchedule() {
        when(mapper.insertHealthSchedule(any(), any(), anyString(), isNull(), any(), eq(false), anyString(), any(), anyString()))
                .thenReturn(Map.of("scheduleId", 42L));
        OffsetDateTime at = OffsetDateTime.parse("2026-12-15T14:30:00+09:00");
        var result = service.create(user, pet, new HealthScheduleRequest("MEDICATION", at, null, false, "약", null, Map.of("dose", "1정")));
        assertEquals(at, ((Map<?, ?>) result.get("data")).get("scheduledAt"));
        verify(mapper).insertHealthSchedule(eq(UUID.fromString(pet)), eq(UUID.fromString(user)), eq("MEDICATION"),
                isNull(), eq(at), eq(false), eq("약"), isNull(), contains("dose"));
    }

    @Test void createsAllDaySchedule() {
        when(mapper.insertHealthSchedule(any(), any(), anyString(), any(), isNull(), eq(true), anyString(), isNull(), anyString()))
                .thenReturn(Map.of("scheduleId", 43L));
        var date = LocalDate.of(2026, 12, 15);
        var result = service.create(user, pet, new HealthScheduleRequest("OTHER", null, date, true, "검사", null, null));
        assertEquals(date, ((Map<?, ?>) result.get("data")).get("scheduledDate"));
    }

    @Test void rejectsConflictingDateAndTime() {
        assertThrows(CustomException.class, () -> service.create(user, pet,
                new HealthScheduleRequest("OTHER", OffsetDateTime.now(), LocalDate.now(), false, "검사", null, null)));
        verifyNoInteractions(mapper);
    }

    @Test void missingOrUnownedPetReturnsNotFound() {
        var e = assertThrows(CustomException.class, () -> service.create(user, pet,
                new HealthScheduleRequest("OTHER", null, LocalDate.now(), true, "검사", null, null)));
        assertEquals(ErrorCode.PET_NOT_FOUND, e.getErrorCode());
    }

    @Test void rejectsTimestampWithoutOffset() {
        var jsonMapper = new ObjectMapper().findAndRegisterModules();
        assertThrows(com.fasterxml.jackson.core.JsonProcessingException.class, () -> jsonMapper.readValue(
                "{\"scheduledAt\":\"2026-12-15T14:30:00\"}", HealthScheduleRequest.class));
    }
}
