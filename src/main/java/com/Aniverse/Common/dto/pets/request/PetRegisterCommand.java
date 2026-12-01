package com.Aniverse.Common.dto.pets.request;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record PetRegisterCommand(
        UUID userId,
        String name,
        Long categoryId,
        Long breedId,
        String customBreedName,
        String gender,
        LocalDate birthDate,
        String estimatedAge,
        String neuteredStatus,
        LocalDate careStartDate,
        BigDecimal weight,
        String description,
        String profileImage
) {
}
