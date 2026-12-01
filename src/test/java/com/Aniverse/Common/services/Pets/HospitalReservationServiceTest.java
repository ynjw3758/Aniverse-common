package com.Aniverse.Common.services.Pets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import com.Aniverse.Common.dto.hospital.HospitalReservationRequest;
import com.Aniverse.Common.services.hospital.HospitalReservationService;
import com.Aniverse.Common.mapper.hospital.HospitalReservationMapper;
import com.Aniverse.Common.exception.CustomException;
import com.Aniverse.Common.exception.ErrorCode;
import com.Aniverse.Common.mapper.Pets.Pets_Mapper;

class HospitalReservationServiceTest {
    private final HospitalReservationMapper mapper = mock(HospitalReservationMapper.class);
    private final Pets_Mapper petsMapper = mock(Pets_Mapper.class);
    private final HospitalReservationService service = new HospitalReservationService(mapper, petsMapper);
    private final String user = UUID.randomUUID().toString();
    private final String pet = UUID.randomUUID().toString();
    private HospitalReservationRequest request() {
        return new HospitalReservationRequest(1L, "CHECKUP", OffsetDateTime.now().plusDays(10), "검진");
    }
    private void validPetAndMockHospital() {
        when(petsMapper.getPetDetail(any(), any())).thenReturn(Map.of("name", "test"));
        when(mapper.findReservationHospital(1L)).thenReturn(Map.of("isMock", true));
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
}
