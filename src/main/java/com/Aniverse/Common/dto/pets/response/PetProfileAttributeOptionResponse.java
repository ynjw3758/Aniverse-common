package com.Aniverse.Common.dto.pets.response;

public record PetProfileAttributeOptionResponse(
        Long optionId,
        String value,
        String labelKo,
        String labelEn,
        Integer sortOrder
) {
}
