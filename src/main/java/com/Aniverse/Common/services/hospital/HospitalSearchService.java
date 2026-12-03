package com.Aniverse.Common.services.hospital;

import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import com.Aniverse.Common.exception.CustomException;
import com.Aniverse.Common.exception.ErrorCode;
import com.Aniverse.Common.mapper.hospital.HospitalMapper;

@Service
public class HospitalSearchService {
    private final HospitalMapper mapper;
    private Logger logger = LoggerFactory.getLogger(this.getClass());

    public HospitalSearchService(HospitalMapper mapper) { this.mapper = mapper; }

    public Map<String, Object> search(String keyword, int page, int size) {
        String query = keyword == null ? "" : Normalizer.normalize(keyword, Normalizer.Form.NFC)
                .replaceAll("(?U)\\s+", "").toLowerCase(Locale.ROOT);
        logger.info("쿼리문 정규화 :" + query);     
        if (query.isEmpty() || query.length() > 100) throw invalid("keyword");
        if (page < 0 || page > 1000000) throw invalid("page");
        if (size < 1 || size > 100) throw invalid("size");
        boolean initialsOnly = query.matches("[ㄱ-ㅎ]+");
        List<Map<String, Object>> rows = mapper.searchHospitals(query, initialsOnly, size + 1, (long) page * size);
        boolean hasNext = rows.size() > size;
        List<Map<String, Object>> pageRows = hasNext ? rows.subList(0, size) : rows;
        List<Map<String, Object>> items = pageRows.stream().map(this::toHospitalResponse).toList();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", items);
        data.put("page", page);
        data.put("size", size);
        data.put("hasNext", hasNext);
        return Map.of("code", 200, "msg", "success", "data", data);
    }

    private Map<String, Object> toHospitalResponse(Map<String, Object> row) {
        Map<String, Object> item = new LinkedHashMap<>(row);
        Object policyId = item.remove("policyHospitalId");
        Map<String, Object> hours = new LinkedHashMap<>();
        hours.put("openTime", item.remove("openTime"));
        hours.put("closeTime", item.remove("closeTime"));
        hours.put("breakStart", item.remove("breakStart"));
        hours.put("breakEnd", item.remove("breakEnd"));
        hours.put("lastBookingTime", item.remove("lastBookingTime"));
        hours.put("timeZone", item.remove("timeZone"));
        hours.put("isMock", item.remove("policyIsMock"));
        item.put("businessHours", policyId == null ? null : hours);
        return item;
    }

    private CustomException invalid(String field) {
        return new CustomException(ErrorCode.INVALID_PARAMETER, Map.of("field", field));
    }
}
