package com.Aniverse.Common.dto.pets.request;

import java.util.List;

/**
 * Full pet-profile update payload. Sent as the JSON "data" part of a
 * multipart/form-data request; profileImage is an optional separate part.
 */
public record PetUpdateInfo(
        String name,
        Long categoryId,
        String categoryCode,
        Long breedId,
        String customBreedName,
        String gender,
        String birthDate,
        Integer estimatedAge,
        String weight,
        String neuteredStatus,
        String careStartDate,
        String description,
        List<SpeciesDetailItem> speciesDetail,
        boolean removeProfileImage
) {
}
