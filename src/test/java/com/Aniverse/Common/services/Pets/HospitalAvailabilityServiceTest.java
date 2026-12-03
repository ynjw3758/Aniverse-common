package com.Aniverse.Common.services.Pets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import com.Aniverse.Common.mapper.hospital.HospitalReservationMapper;
import com.Aniverse.Common.services.hospital.HospitalAvailabilityService;

class HospitalAvailabilityServiceTest {
    @Test void returnsOnlyTheAuthenticatedUsersReservations() {
        var mapper = mock(HospitalReservationMapper.class);
        var date = LocalDate.now().plusDays(10);
        var userId = UUID.randomUUID();
        when(mapper.findReservationHospital(1L)).thenReturn(Map.of("isMock", true));
        when(mapper.findReservationPolicy(1L)).thenReturn(Map.of(
                "openTime", "10:00", "closeTime", "19:00", "breakStart", "12:00", "breakEnd", "13:00",
                "lastBookingTime", "18:00", "slotMinutes", 30, "timeZone", "Asia/Seoul", "isMock", true));
        when(mapper.findOccupiedTimes(1L, date)).thenReturn(List.of("10:30", "15:00"));
        when(mapper.findMyReservations(1L, date, userId)).thenReturn(List.of(Map.of("reservationId", 7L, "time", "10:30", "status", "PENDING")));
        var data = (Map<?, ?>) new HospitalAvailabilityService(mapper).getAvailableTimesForUser(1L, date, userId.toString()).get("data");
        assertEquals(true, data.get("hasMyReservation"));
        assertEquals(1, ((List<?>) data.get("myReservations")).size());
        assertFalse(((List<?>) data.get("availableTimes")).contains("10:30"));
        assertFalse(((List<?>) data.get("availableTimes")).contains("15:00"));
        verify(mapper).findMyReservations(1L, date, userId);
    }
    @Test void excludesLunchAndOccupiedTimesAndIncludesLastBooking() {
        var mapper = mock(HospitalReservationMapper.class);
        var date = LocalDate.now().plusDays(10);
        when(mapper.findReservationHospital(1L)).thenReturn(Map.of("isMock", true));
        when(mapper.findReservationPolicy(1L)).thenReturn(Map.of(
                "openTime", "10:00", "closeTime", "19:00", "breakStart", "12:00", "breakEnd", "13:00",
                "lastBookingTime", "18:00", "slotMinutes", 30, "timeZone", "Asia/Seoul", "isMock", true));
        when(mapper.findOccupiedTimes(1L, date)).thenReturn(List.of("15:00"));
        var result = new HospitalAvailabilityService(mapper).getAvailableTimes(1L, date);
        var data = (Map<?, ?>) result.get("data");
        assertEquals(java.util.Set.of("hospitalId", "date", "availableTimes"), data.keySet());
        var times = (List<?>) data.get("availableTimes");
        assertTrue(times.contains("10:00"));
        assertTrue(times.contains("11:30"));
        assertFalse(times.contains("12:00"));
        assertFalse(times.contains("12:30"));
        assertTrue(times.contains("13:00"));
        assertFalse(times.contains("15:00"));
        assertTrue(times.contains("18:00"));
        assertFalse(times.contains("18:30"));
    }
}
