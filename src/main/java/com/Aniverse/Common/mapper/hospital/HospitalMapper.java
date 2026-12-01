package com.Aniverse.Common.mapper.hospital;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface HospitalMapper {
    List<Map<String, Object>> searchHospitals(@Param("query") String query,
            @Param("initialsOnly") boolean initialsOnly, @Param("limit") int limit, @Param("offset") long offset);
}
