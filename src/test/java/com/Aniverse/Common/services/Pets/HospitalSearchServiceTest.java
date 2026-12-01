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
}
