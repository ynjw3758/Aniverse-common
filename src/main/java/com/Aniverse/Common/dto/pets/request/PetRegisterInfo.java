package com.Aniverse.Common.dto.pets.request;

import java.util.List;

public record PetRegisterInfo(
	    String name,
	    Long categoryId,
	    String categoryCode,
	    Long breedId,
	    String customBreedName,
	    String gender,
	    String birthDate,
	    Integer estimatedAge,
	    String neuteredStatus,
	    String careStartDate,
	    String weight,
	    String description,
	    List<SpeciesDetailItem> speciesDetail) {

}
