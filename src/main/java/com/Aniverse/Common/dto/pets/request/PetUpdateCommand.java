package com.Aniverse.Common.dto.pets.request;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record PetUpdateCommand(
        UUID petId,
        UUID userId,
        String name,
        Long categoryId,
        Long breedId,
        String customBreedName,
        String gender,
        LocalDate birthDate,
        String estimatedAge,
        BigDecimal weight,
        String neuteredStatus,
        LocalDate careStartDate,
        String description,
        String profileImage
) {
}
