package com.Aniverse.Common.services.Pets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import com.Aniverse.Common.exception.CustomException;
import com.Aniverse.Common.mapper.hospital.HospitalMapper;
import com.Aniverse.Common.services.hospital.HospitalSearchService;

class HospitalSearchServiceTest {
    private final HospitalMapper mapper = mock(HospitalMapper.class);
    private final HospitalSearchService service = new HospitalSearchService(mapper);

    @Test void normalizesEnglishAndWhitespace() {
        when(mapper.searchHospitals(eq("happyanimal"), eq(false), eq(21), eq(0L))).thenReturn(List.of());
        service.search(" Happy  ANIMAL ", 0, 20);
        verify(mapper).searchHospitals("happyanimal", false, 21, 0L);
    }

    @Test void searchesInitialConsonants() {
        when(mapper.searchHospitals("ㄱㄴㄱ", true, 21, 0L)).thenReturn(List.of());
        service.search("ㄱㄴㄱ", 0, 20);
        verify(mapper).searchHospitals("ㄱㄴㄱ", true, 21, 0L);
    }

    @Test void detectsNextPageWithoutReturningExtraItem() {
        when(mapper.searchHospitals("병원", false, 2, 1L)).thenReturn(List.of(Map.of("hospitalId", 2), Map.of("hospitalId", 3)));
        var data = (Map<?, ?>) service.search("병원", 1, 1).get("data");
        assertEquals(true, data.get("hasNext"));
        assertEquals(1, ((List<?>) data.get("items")).size());
    }

    @Test void rejectsEmptySearch() {
        assertThrows(CustomException.class, () -> service.search("   ", 0, 20));
        verifyNoInteractions(mapper);
    }

    @Test void includesBusinessHoursFromPolicy() {
        var row = Map.<String, Object>of("hospitalId", 1L, "policyHospitalId", 1L, "name", "병원",
                "openTime", "10:00", "closeTime", "19:00", "breakStart", "12:00", "breakEnd", "13:00",
                "lastBookingTime", "18:00", "timeZone", "Asia/Seoul", "policyIsMock", true);
        when(mapper.searchHospitals("병원", false, 21, 0L)).thenReturn(List.of(row));
        var data = (Map<?, ?>) service.search("병원", 0, 20).get("data");
        var item = (Map<?, ?>) ((List<?>) data.get("items")).get(0);
        var hours = (Map<?, ?>) item.get("businessHours");
        assertEquals("10:00", hours.get("openTime"));
        assertEquals("18:00", hours.get("lastBookingTime"));
        assertFalse(item.containsKey("policyHospitalId"));
    }

    @Test void returnsNullWhenPolicyIsMissing() {
        when(mapper.searchHospitals("병원", false, 21, 0L)).thenReturn(List.of(Map.of("hospitalId", 1L, "name", "병원")));
        var data = (Map<?, ?>) service.search("병원", 0, 20).get("data");
        var item = (Map<?, ?>) ((List<?>) data.get("items")).get(0);
        assertTrue(item.containsKey("businessHours"));
        assertNull(item.get("businessHours"));
    }
}
