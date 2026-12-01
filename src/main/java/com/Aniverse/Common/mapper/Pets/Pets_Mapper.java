package com.Aniverse.Common.mapper.Pets;

import org.apache.ibatis.annotations.Mapper;

import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;
import com.Aniverse.Common.dto.pets.request.PetRegisterCommand;
import com.Aniverse.Common.dto.pets.request.PetUpdateCommand;
import com.Aniverse.Common.dto.pets.response.PetBreedResponse;
import com.Aniverse.Common.dto.pets.response.PetCategoryResponse;

import java.util.*;
@Mapper
@Repository
public interface Pets_Mapper {
	
	public List<Map<String, Object>> getPets(@Param("userId") UUID userId);
	public Map<String, Object> getPetDetail(@Param("petId") UUID petId, @Param("userId") UUID userId);
	public List<PetCategoryResponse> getCatagory();
	public List<PetBreedResponse> getBreed(String catagoryCode);
	public List<Map<String, Object>> getProfileAttributes(@Param("categoryCode") String categoryCode);
	public Long findCategoryIdByCode(@Param("categoryCode") String categoryCode);
	public UUID insertPet(PetRegisterCommand command);
	public int insertPetDetail(@Param("petId") UUID petId, @Param("detailDataJson") String detailDataJson);
	public int updatePet(PetUpdateCommand command);
	public int upsertPetDetail(@Param("petId") UUID petId, @Param("detailDataJson") String detailDataJson);
	public int deletePetDetail(@Param("petId") UUID petId);

}
