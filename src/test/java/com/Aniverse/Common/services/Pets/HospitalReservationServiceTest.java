package com.Aniverse.Common.services.Pets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import com.Aniverse.Common.dto.hospital.HospitalReservationRequest;
import com.Aniverse.Common.dto.hospital.HospitalReservationUpdateRequest;
import com.Aniverse.Common.services.hospital.HospitalReservationService;
import com.Aniverse.Common.services.hospital.HospitalAvailabilityService;
import com.Aniverse.Common.mapper.hospital.HospitalReservationMapper;
import com.Aniverse.Common.exception.CustomException;
import com.Aniverse.Common.exception.ErrorCode;
import com.Aniverse.Common.mapper.Pets.Pets_Mapper;

class HospitalReservationServiceTest {
    private final HospitalReservationMapper mapper = mock(HospitalReservationMapper.class);
    private final Pets_Mapper petsMapper = mock(Pets_Mapper.class);
    private final HospitalAvailabilityService availability = mock(HospitalAvailabilityService.class);
    private final HospitalReservationService service = new HospitalReservationService(mapper, petsMapper, availability);
    private final String user = UUID.randomUUID().toString();
    private final String pet = UUID.randomUUID().toString();
    private HospitalReservationRequest request() {
        return new HospitalReservationRequest(1L, "CHECKUP", LocalDate.now(ZoneId.of("Asia/Seoul")).plusDays(10).atTime(LocalTime.of(10, 0)).atZone(ZoneId.of("Asia/Seoul")).toOffsetDateTime(), "검진");
    }
    private void validPetAndMockHospital() {
        when(petsMapper.getPetDetail(any(), any())).thenReturn(Map.of("name", "test"));
        when(mapper.findReservationHospital(1L)).thenReturn(Map.of("isMock", true));
        validAvailability();
    }
    private void validAvailability() {
        when(mapper.findReservationPolicy(1L)).thenReturn(Map.of("timeZone", "Asia/Seoul"));
        when(availability.getAvailableTimes(eq(1L), any())).thenAnswer(call -> Map.of("data", Map.of("date", call.getArgument(1), "timeZone", "Asia/Seoul", "availableTimes", List.of("10:00"))));
    }
    @Test void savesPendingTestReservation() {
        validPetAndMockHospital();
        when(mapper.insertHospitalReservation(any(), any(), eq(1L), eq("CHECKUP"), any(), eq("검진")))
                .thenReturn(Map.of("reservationId", 5L, "isMock", true));
        var data = (Map<?, ?>) service.create(user, pet, request()).get("data");
        assertEquals("PENDING", data.get("status"));
        assertEquals(true, data.get("isMock"));
        assertNull(data.get("confirmedAt"));
    }
    @Test void rejectsAnotherUsersPet() {
        var e = assertThrows(CustomException.class, () -> service.create(user, pet, request()));
        assertEquals(ErrorCode.PET_NOT_FOUND, e.getErrorCode());
        verify(mapper, never()).insertHospitalReservation(any(), any(), anyLong(), any(), any(), any());
    }
    @Test void savesRequestForRegisteredRealHospital() {
        when(petsMapper.getPetDetail(any(), any())).thenReturn(Map.of("name", "test"));
        when(mapper.findReservationHospital(1L)).thenReturn(Map.of("isMock", false));
        validAvailability();
        when(mapper.insertHospitalReservation(any(), any(), eq(1L), any(), any(), any()))
                .thenReturn(Map.of("reservationId", 6L, "isMock", false));
        var data = (Map<?, ?>) service.create(user, pet, request()).get("data");
        assertEquals(false, data.get("isMock"));
    }
    @Test void rejectsDuplicate() {
        validPetAndMockHospital();
        var e = assertThrows(CustomException.class, () -> service.create(user, pet, request()));
        assertEquals(ErrorCode.HOSPITAL_RESERVATION_CONFLICT, e.getErrorCode());
    }
    @Test void rejectsPastTimeBeforeDatabaseWrite() {
        assertThrows(CustomException.class, () -> service.create(user, pet,
                new HospitalReservationRequest(1L, "CHECKUP", OffsetDateTime.now().minusDays(1), null)));
        verifyNoInteractions(mapper);
        verifyNoInteractions(petsMapper);
    }

    @Test void rejectsUpdateAfterHospitalConfirmation() {
        var at = request().requestedAt();
        when(mapper.lockMyReservation(eq(5L), any(), any(), eq(at)))
                .thenReturn(Map.of("status", "CONFIRMED", "version", 1L, "sameTime", true));
        var e = assertThrows(CustomException.class, () -> service.update(user, pet, 5L, new HospitalReservationUpdateRequest(0L, at, null)));
        assertEquals(ErrorCode.RESERVATION_CHANGED, e.getErrorCode());
        verify(mapper, never()).updatePendingReservation(anyLong(), any(), any(), anyLong(), any(), any());
    }

    @Test void rejectsStaleVersionEvenWhenPending() {
        var at = request().requestedAt();
        when(mapper.lockMyReservation(eq(5L), any(), any(), eq(at)))
                .thenReturn(Map.of("status", "PENDING", "version", 2L, "sameTime", true));
        var e = assertThrows(CustomException.class, () -> service.update(user, pet, 5L, new HospitalReservationUpdateRequest(1L, at, null)));
        assertEquals(ErrorCode.RESERVATION_CHANGED, e.getErrorCode());
    }

    @Test void updatesPendingReservationWithMatchingVersion() {
        var at = request().requestedAt();
        when(mapper.lockMyReservation(eq(5L), any(), any(), eq(at)))
                .thenReturn(Map.of("status", "PENDING", "version", 0L, "sameTime", true));
        when(mapper.updatePendingReservation(eq(5L), any(), any(), eq(0L), eq(at), eq("변경")))
                .thenReturn(Map.of("reservationId", 5L, "status", "PENDING", "version", 1L));
        var data = (Map<?, ?>) service.update(user, pet, 5L, new HospitalReservationUpdateRequest(0L, at, "변경")).get("data");
        assertEquals(1L, data.get("version"));
        assertEquals(true, data.get("canModify"));
    }
}
