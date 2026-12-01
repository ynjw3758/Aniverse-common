package com.Aniverse.Common.dto.pets.response;

import java.util.List;

public record PetProfileAttributeResponse(
        Long attributeId,
        String key,
        String labelKo,
        String labelEn,
        String inputType,
        String unit,
        boolean required,
        Integer sortOrder,
        String placeholderKo,
        String descriptionKo,
        List<PetProfileAttributeOptionResponse> options
) {
}
