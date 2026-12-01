package com.Aniverse.Common.services.Pets;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.Period;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.Aniverse.Common.dto.pets.request.PetRegisterCommand;
import com.Aniverse.Common.dto.pets.request.PetRegisterInfo;
import com.Aniverse.Common.dto.pets.request.PetUpdateCommand;
import com.Aniverse.Common.dto.pets.request.PetUpdateInfo;
import com.Aniverse.Common.dto.pets.request.SpeciesDetailItem;
import com.Aniverse.Common.dto.pets.response.PetBreedResponse;
import com.Aniverse.Common.dto.pets.response.PetCategoryResponse;
import com.Aniverse.Common.dto.pets.response.PetProfileAttributeOptionResponse;
import com.Aniverse.Common.dto.pets.response.PetProfileAttributeResponse;
import com.Aniverse.Common.dto.pets.response.PetSpeciesDetailDisplayResponse;
import com.Aniverse.Common.exception.CustomException;
import com.Aniverse.Common.exception.ErrorCode;
import com.Aniverse.Common.mapper.Pets.Pets_Mapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class Pets_Services {

    private static final Path PET_UPLOAD_ROOT = Paths.get("uploads", "pets");
    private static final String THUMBNAIL_DIRECTORY = "thumbnails";
    private static final int PROFILE_THUMBNAIL_MAX_SIZE = 160;

    private final Logger logger = LoggerFactory.getLogger(this.getClass());
    private final Pets_Mapper pets_mapper;
    private final ObjectMapper objectMapper;
    private final String uploadPublicBaseUrl;

    public Pets_Services(
            Pets_Mapper pets_mapper,
            ObjectMapper objectMapper,
            @Value("${app.upload.public-base-url:http://localhost:8083}") String uploadPublicBaseUrl) {
        this.pets_mapper = pets_mapper;
        this.objectMapper = objectMapper;
        this.uploadPublicBaseUrl = uploadPublicBaseUrl.replaceAll("/+$", "");
    }

    @Transactional("petsTransactionManager")
    public Map<String, Object> registerPet(String userid, PetRegisterInfo infos, MultipartFile profileImage) {
    	Map<String, Object> result = new HashMap<>();
    	
        UUID userId = parseUserId(userid);
        validateRegisterRequest(infos, profileImage);

        Long categoryId = resolveCategoryId(infos);
        Path savedImagePath = null;

        try {
            String profileImagePath = saveProfileImage(userId, profileImage);
            savedImagePath = Paths.get(profileImagePath);
            Map<String, Object> data = new HashMap<>();
            PetRegisterCommand command = toRegisterCommand(userId, infos, categoryId, profileImagePath);
            UUID petId = pets_mapper.insertPet(command);

            Map<String, Object> detailData = toSpeciesDetailMap(infos.speciesDetail());
            if (!detailData.isEmpty()) {
                pets_mapper.insertPetDetail(petId, toJson(detailData));
            }

            data.put("petId", petId);
            data.put("profileImage", profileImagePath);
            
            result.put("code", 201);
            result.put("msg", "pet registered");
            result.put("data", data);
            return result;
        } catch (RuntimeException e) {
            deleteSavedImageQuietly(savedImagePath);
            throw e;
        }
    }

    public Map<String, Object> getBreeds(String catagoryCode) {
        Map<String, Object> result = new HashMap<>();
        logger.info("code : {}", catagoryCode);
        List<PetBreedResponse> breedList = pets_mapper.getBreed(catagoryCode);
        logger.info("breedList : {}", breedList);
        result.put("code", 200);
        result.put("msg", "success");
        result.put("data", breedList);
        return result;
    }

    public Map<String, Object> getCatagories() {
        Map<String, Object> result = new HashMap<>();

        List<PetCategoryResponse> cateList = pets_mapper.getCatagory();
        logger.info("카테고리 조회 데이터 : {}", cateList);
        result.put("code", 200);
        result.put("msg", "success");
        result.put("data", cateList);

        return result;
    }

    public Map<String, Object> getProfileAttributes(String categoryCode) {
        if (isBlank(categoryCode) || pets_mapper.findCategoryIdByCode(categoryCode.trim()) == null) {
            throw new CustomException(ErrorCode.INVALID_PARAMETER, Map.of("field", "categoryCode"));
        }

        List<PetProfileAttributeResponse> data = toProfileAttributes(
                pets_mapper.getProfileAttributes(categoryCode.trim())
        );

        return Map.of("code", 200, "msg", "success", "data", data);
    }

    public Map<String, Object> getPetDetail(String userIdHeader, String petIdValue) {
        UUID userId = parseUserId(userIdHeader);
        UUID petId = parsePetId(petIdValue);
        Map<String, Object> pet = pets_mapper.getPetDetail(petId, userId);

        if (pet == null || pet.isEmpty()) {
            throw new CustomException(ErrorCode.PET_NOT_FOUND, Map.of("petId", petId));
        }

        Map<String, Object> speciesDetail = parseSpeciesDetail(asString(pet.get("detailDataJson")));
        List<PetProfileAttributeResponse> attributes = toProfileAttributes(
                pets_mapper.getProfileAttributes(asString(pet.get("categoryCode")))
        );

        Map<String, Object> category = new LinkedHashMap<>();
        category.put("id", asLong(pet.get("categoryId")));
        category.put("code", asString(pet.get("categoryCode")));
        category.put("nameKo", asString(pet.get("categoryNameKo")));

        Map<String, Object> breed = new LinkedHashMap<>();
        breed.put("breedId", asLong(pet.get("breedId")));
        breed.put("nameKo", asString(pet.get("breedNameKo")));
        breed.put("nameEn", asString(pet.get("breedNameEn")));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("petId", pet.get("petId"));
        data.put("name", asString(pet.get("name")));
        data.put("category", category);
        data.put("breed", breed);
        data.put("gender", asString(pet.get("gender")));
        data.put("birthDate", pet.get("birthDate"));
        data.put("estimatedAge", asString(pet.get("estimatedAge")));
        data.put("neuteredStatus", asString(pet.get("neuteredStatus")));
        data.put("weight", pet.get("weight"));
        data.put("profileImageUrl", toPublicImageUrl(asString(pet.get("profileImage"))));
        data.put("profileThumbnailUrl", toThumbnailPublicImageUrl(asString(pet.get("profileImage"))));
        data.put("description", asString(pet.get("description")));
        data.put("careStartDate", pet.get("careStartDate"));
        data.put("speciesDetail", speciesDetail);
        data.put("speciesDetailDisplay", toSpeciesDetailDisplay(speciesDetail, attributes));

        return Map.of("code", 200, "msg", "success", "data", data);
    }

    public Map<String, Object> getPetEditForm(String userIdHeader, String petIdValue) {
        UUID userId = parseUserId(userIdHeader);
        UUID petId = parsePetId(petIdValue);
        Map<String, Object> pet = findOwnedPet(petId, userId);
        Map<String, Object> speciesDetail = parseSpeciesDetail(asString(pet.get("detailDataJson")));
        List<PetProfileAttributeResponse> attributes = toProfileAttributes(
                pets_mapper.getProfileAttributes(asString(pet.get("categoryCode")))
        );

        Map<String, Object> profileImage = new LinkedHashMap<>();
        String profileImageUrl = toPublicImageUrl(asString(pet.get("profileImage")));
        profileImage.put("url", profileImageUrl);
        profileImage.put("canDelete", profileImageUrl != null);

        Map<String, Object> category = new LinkedHashMap<>();
        category.put("id", asLong(pet.get("categoryId")));
        category.put("code", asString(pet.get("categoryCode")));
        category.put("nameKo", asString(pet.get("categoryNameKo")));

        String customBreedName = asString(pet.get("customBreedName"));
        Map<String, Object> breed = new LinkedHashMap<>();
        breed.put("breedId", asLong(pet.get("breedId")));
        breed.put("nameKo", asString(pet.get("breedNameKo")));
        breed.put("isCustom", !isBlank(customBreedName));
        breed.put("customBreedName", customBreedName);

        Map<String, Object> basicInfo = new LinkedHashMap<>();
        basicInfo.put("name", asString(pet.get("name")));
        basicInfo.put("category", category);
        basicInfo.put("breed", breed);
        basicInfo.put("gender", toGenderValue(pet.get("gender")));
        basicInfo.put("birthDate", pet.get("birthDate"));
        basicInfo.put("estimatedAge", asString(pet.get("estimatedAge")));
        basicInfo.put("weight", pet.get("weight"));
        basicInfo.put("neuteredStatus", toNeuteredStatusValue(pet.get("neuteredStatus")));
        basicInfo.put("careStartDate", pet.get("careStartDate"));
        basicInfo.put("description", asString(pet.get("description")));

        Map<String, Object> speciesInfo = new LinkedHashMap<>();
        speciesInfo.put("categoryCode", asString(pet.get("categoryCode")));
        speciesInfo.put("titleKo", asString(pet.get("categoryNameKo")) + " 맞춤 정보");
        speciesInfo.put("attributes", toEditFormAttributes(attributes, speciesDetail));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("petId", pet.get("petId"));
        data.put("profileImage", profileImage);
        data.put("basicInfo", basicInfo);
        data.put("speciesInfo", speciesInfo);

        return Map.of("code", 200, "msg", "success", "data", data);
    }

    private Map<String, Object> findOwnedPet(UUID petId, UUID userId) {
        Map<String, Object> pet = pets_mapper.getPetDetail(petId, userId);
        if (pet == null || pet.isEmpty()) {
            throw new CustomException(ErrorCode.PET_NOT_FOUND, Map.of("petId", petId));
        }
        return pet;
    }

    @Transactional("petsTransactionManager")
    public Map<String, Object> updatePet(
            String userIdHeader,
            String petIdValue,
            PetUpdateInfo info,
            MultipartFile profileImage) {
        UUID userId = parseUserId(userIdHeader);
        UUID petId = parsePetId(petIdValue);
        validateUpdateRequest(info, profileImage);

        Map<String, Object> currentPet = findOwnedPet(petId, userId);
        String previousImagePath = asString(currentPet.get("profileImage"));
        String nextImagePath = previousImagePath;
        Path newImagePath = null;
        boolean replacingImage = profileImage != null && !profileImage.isEmpty();

        try {
            if (replacingImage) {
                nextImagePath = saveProfileImage(userId, profileImage);
                newImagePath = Paths.get(nextImagePath);
            } else if (info.removeProfileImage()) {
                nextImagePath = null;
            }

            Long categoryId = resolveCategoryId(info.categoryId(), info.categoryCode());
            int updatedCount = pets_mapper.updatePet(toUpdateCommand(
                    petId, userId, info, categoryId, nextImagePath
            ));
            if (updatedCount != 1) {
                throw new CustomException(ErrorCode.PET_NOT_FOUND, Map.of("petId", petId));
            }

            if (info.speciesDetail() != null) {
                Map<String, Object> detailData = toSpeciesDetailMap(info.speciesDetail());
                if (detailData.isEmpty()) {
                    pets_mapper.deletePetDetail(petId);
                } else {
                    pets_mapper.upsertPetDetail(petId, toJson(detailData));
                }
            }
        } catch (RuntimeException e) {
            if (newImagePath != null) {
                deleteSavedImageQuietly(newImagePath);
            }
            throw e;
        }

        if (!equalsPath(previousImagePath, nextImagePath)) {
            deleteSavedImageQuietly(toLocalPath(previousImagePath));
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("petId", petId);
        data.put("profileImageUrl", toPublicImageUrl(nextImagePath));
        data.put("profileThumbnailUrl", toThumbnailPublicImageUrl(nextImagePath));
        return Map.of("code", 200, "msg", "success", "data", data);
    }

    private List<Map<String, Object>> toEditFormAttributes(
            List<PetProfileAttributeResponse> attributes,
            Map<String, Object> speciesDetail) {
        return attributes.stream()
                .map(attribute -> {
                    Map<String, Object> field = new LinkedHashMap<>();
                    field.put("key", attribute.key());
                    field.put("labelKo", attribute.labelKo());
                    field.put("inputType", attribute.inputType());
                    field.put("required", attribute.required());
                    field.put("sortOrder", attribute.sortOrder());
                    field.put("unit", attribute.unit());
                    field.put("placeholderKo", attribute.placeholderKo());
                    field.put("value", speciesDetail.get(attribute.key()));
                    field.put("options", attribute.options().stream()
                            .map(option -> Map.of(
                                    "value", option.value(),
                                    "labelKo", option.labelKo()
                            ))
                            .toList());
                    return field;
                })
                .toList();
    }

    private Map<String, String> toGenderValue(Object genderValue) {
        String rawValue = asString(genderValue);
        if (isBlank(rawValue)) {
            return Map.of("value", "UNKNOWN", "labelKo", "모름");
        }

        return switch (rawValue.trim().toUpperCase()) {
            case "MALE", "M", "수컷" -> Map.of("value", "MALE", "labelKo", "수컷");
            case "FEMALE", "F", "암컷" -> Map.of("value", "FEMALE", "labelKo", "암컷");
            case "UNKNOWN", "NONE", "모름", "미확인" -> Map.of("value", "UNKNOWN", "labelKo", "모름");
            default -> Map.of("value", rawValue, "labelKo", rawValue);
        };
    }

    private Map<String, String> toNeuteredStatusValue(Object neuteredStatusValue) {
        String rawValue = asString(neuteredStatusValue);
        if (isBlank(rawValue)) {
            return Map.of("value", "UNKNOWN", "labelKo", "모름");
        }

        return switch (rawValue.trim().toUpperCase()) {
            case "COMPLETED", "DONE", "완료" -> Map.of("value", "COMPLETED", "labelKo", "완료");
            case "NOT_COMPLETED", "NOT_DONE", "미완료" -> Map.of("value", "NOT_COMPLETED", "labelKo", "미완료");
            case "NOT_APPLICABLE", "N/A", "해당 없음" -> Map.of("value", "NOT_APPLICABLE", "labelKo", "해당 없음");
            case "UNKNOWN", "NONE", "모름", "미확인" -> Map.of("value", "UNKNOWN", "labelKo", "모름");
            default -> Map.of("value", rawValue, "labelKo", rawValue);
        };
    }

    private String toPublicImageUrl(String storedPath) {
        if (isBlank(storedPath)) {
            return null;
        }
        if (storedPath.startsWith("http://") || storedPath.startsWith("https://")) {
            return storedPath;
        }
        return uploadPublicBaseUrl + "/" + storedPath.replaceFirst("^/+", "");
    }

    private String toThumbnailPublicImageUrl(String originalStoredPath) {
        if (isBlank(originalStoredPath) || originalStoredPath.startsWith("http://")
                || originalStoredPath.startsWith("https://")) {
            return toPublicImageUrl(originalStoredPath);
        }

        Path originalPath = Paths.get(originalStoredPath);
        Path parent = originalPath.getParent();
        if (parent == null) {
            return toPublicImageUrl(originalStoredPath);
        }

        String filename = originalPath.getFileName().toString();
        Path thumbnailPath = parent.resolve(THUMBNAIL_DIRECTORY)
                .resolve(removeExtension(filename) + ".jpg");

        return Files.isRegularFile(thumbnailPath)
                ? toPublicImageUrl(thumbnailPath.toString().replace("\\", "/"))
                : toPublicImageUrl(originalStoredPath);
    }

    private Path toLocalPath(String storedPath) {
        if (isBlank(storedPath) || storedPath.startsWith("http://") || storedPath.startsWith("https://")) {
            return null;
        }
        return Paths.get(storedPath);
    }

    private boolean equalsPath(String left, String right) {
        return left == null ? right == null : left.equals(right);
    }

    private List<PetProfileAttributeResponse> toProfileAttributes(List<Map<String, Object>> rows) {
        Map<Long, ProfileAttributeBuilder> attributes = new LinkedHashMap<>();

        for (Map<String, Object> row : rows) {
            Long attributeId = asLong(row.get("attributeId"));
            ProfileAttributeBuilder attribute = attributes.computeIfAbsent(attributeId,
                    ignored -> new ProfileAttributeBuilder(row));

            Long optionId = asLong(row.get("optionId"));
            if (optionId != null) {
                attribute.options.add(new PetProfileAttributeOptionResponse(
                        optionId,
                        asString(row.get("optionValue")),
                        asString(row.get("optionLabelKo")),
                        asString(row.get("optionLabelEn")),
                        asInteger(row.get("optionSortOrder"))
                ));
            }
        }

        return attributes.values().stream()
                .map(ProfileAttributeBuilder::toResponse)
                .toList();
    }

    public Map<String, Object> getMyPets(String userid) {
        List<Map<String, Object>> pets = getPetSummaries(userid);

        return Map.of(
                "code", 200,
                "msg", "success",
                "data", pets
        );
    }

    public List<Map<String, Object>> getPetSummaries(String userid) {
        UUID userId = parseUserId(userid);
        return pets_mapper.getPets(userId).stream()
                .map(this::toPetSummary)
                .toList();
    }

    private Map<String, Object> toPetSummary(Map<String, Object> pet) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("petId", pet.get("petId"));
        summary.put("name", asString(pet.get("name")));
        summary.put("profileImageUrl", toThumbnailPublicImageUrl(asString(pet.get("profileImage"))));
        summary.put("categoryCode", asString(pet.get("categoryCode")));
        summary.put("categoryNameKo", asString(pet.get("categoryNameKo")));
        summary.put("breedId", asLong(pet.get("breedId")));
        summary.put("breedNameKo", asString(pet.get("breedNameKo")));
        summary.put("ageLabelKo", toAgeLabel(pet.get("birthDate"), asString(pet.get("estimatedAge"))));
        return summary;
    }

    private String toAgeLabel(Object birthDateValue, String estimatedAge) {
        LocalDate birthDate = toLocalDate(birthDateValue);
        if (birthDate != null) {
            int age = Period.between(birthDate, LocalDate.now()).getYears();
            return Math.max(age, 0) + "살";
        }
        if (isBlank(estimatedAge)) {
            return null;
        }
        return estimatedAge.endsWith("살") ? estimatedAge : estimatedAge + "살";
    }

    private LocalDate toLocalDate(Object value) {
        if (value instanceof LocalDate localDate) {
            return localDate;
        }
        if (value == null) {
            return null;
        }
        try {
            return LocalDate.parse(String.valueOf(value));
        } catch (DateTimeParseException e) {
            logger.warn("invalid birthDate value while building pet summary. value={}", value);
            return null;
        }
    }

    private UUID parseUserId(String userid) {
        if (isBlank(userid)) {
            throw new CustomException(ErrorCode.MISSING_USER_HEADER, null);
        }
        try {
            return UUID.fromString(userid);
        } catch (IllegalArgumentException e) {
            throw new CustomException(ErrorCode.INVALID_UUID, null);
        }
    }

    private UUID parsePetId(String petId) {
        try {
            return UUID.fromString(petId);
        } catch (IllegalArgumentException e) {
            throw new CustomException(ErrorCode.INVALID_UUID, Map.of("field", "petId"));
        }
    }

    private void validateRegisterRequest(PetRegisterInfo infos, MultipartFile profileImage) {
        if (infos == null) {
            throw new CustomException(ErrorCode.INVALID_PARAMETER, Map.of("field", "data"));
        }
        if (isBlank(infos.name())) {
            throw new CustomException(ErrorCode.INVALID_PARAMETER, Map.of("field", "name"));
        }
        if (infos.categoryId() == null && isBlank(infos.categoryCode())) {
            throw new CustomException(ErrorCode.INVALID_PARAMETER, Map.of("field", "categoryId"));
        }
        if (profileImage == null || profileImage.isEmpty()) {
            throw new CustomException(ErrorCode.INVALID_PARAMETER, Map.of("field", "profileImage"));
        }

        String contentType = profileImage.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new CustomException(ErrorCode.INVALID_FILE_TYPE, Map.of("contentType", String.valueOf(contentType)));
        }
    }

    private void validateUpdateRequest(PetUpdateInfo info, MultipartFile profileImage) {
        if (info == null) {
            throw new CustomException(ErrorCode.INVALID_PARAMETER, Map.of("field", "data"));
        }
        if (isBlank(info.name())) {
            throw new CustomException(ErrorCode.INVALID_PARAMETER, Map.of("field", "name"));
        }
        if (info.categoryId() == null && isBlank(info.categoryCode())) {
            throw new CustomException(ErrorCode.INVALID_PARAMETER, Map.of("field", "categoryId"));
        }
        if (info.removeProfileImage() && profileImage != null && !profileImage.isEmpty()) {
            throw new CustomException(ErrorCode.INVALID_PARAMETER,
                    Map.of("field", "removeProfileImage", "reason", "profileImage cannot be sent together"));
        }
        if (profileImage == null || profileImage.isEmpty()) {
            return;
        }

        String contentType = profileImage.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new CustomException(ErrorCode.INVALID_FILE_TYPE, Map.of("contentType", String.valueOf(contentType)));
        }
    }

    private Long resolveCategoryId(PetRegisterInfo infos) {
        return resolveCategoryId(infos.categoryId(), infos.categoryCode());
    }

    private Long resolveCategoryId(Long categoryId, String categoryCode) {
        if (categoryId != null) {
            return categoryId;
        }

        Long foundCategoryId = pets_mapper.findCategoryIdByCode(categoryCode);
        if (foundCategoryId == null) {
            throw new CustomException(ErrorCode.INVALID_PARAMETER, Map.of("field", "categoryCode"));
        }
        return foundCategoryId;
    }

    private PetRegisterCommand toRegisterCommand(
            UUID userId,
            PetRegisterInfo infos,
            Long categoryId,
            String profileImagePath) {
        return new PetRegisterCommand(
                userId,
                infos.name(),
                categoryId,
                infos.breedId(),
                infos.customBreedName(),
                infos.gender(),
                parseDate(infos.birthDate(), "birthDate"),
                infos.estimatedAge() == null ? null : String.valueOf(infos.estimatedAge()),
                infos.neuteredStatus(),
                parseDate(infos.careStartDate(), "careStartDate"),
                parseWeight(infos.weight()),
                infos.description(),
                profileImagePath
        );
    }

    private PetUpdateCommand toUpdateCommand(
            UUID petId,
            UUID userId,
            PetUpdateInfo info,
            Long categoryId,
            String profileImagePath) {
        return new PetUpdateCommand(
                petId,
                userId,
                info.name(),
                categoryId,
                info.breedId(),
                info.customBreedName(),
                info.gender(),
                parseDate(info.birthDate(), "birthDate"),
                info.estimatedAge() == null ? null : String.valueOf(info.estimatedAge()),
                parseWeight(info.weight()),
                info.neuteredStatus(),
                parseDate(info.careStartDate(), "careStartDate"),
                info.description(),
                profileImagePath
        );
    }

    private LocalDate parseDate(String value, String field) {
        if (isBlank(value)) {
            return null;
        }

        String trimmedValue = value.trim();
        try {
            return LocalDate.parse(trimmedValue);
        } catch (DateTimeParseException e) {
            try {
                return OffsetDateTime.parse(trimmedValue).toLocalDate();
            } catch (DateTimeParseException offsetDateTimeException) {
                try {
                    return LocalDateTime.parse(trimmedValue).toLocalDate();
                } catch (DateTimeParseException localDateTimeException) {
                    throw new CustomException(
                            ErrorCode.INVALID_PARAMETER,
                            Map.of("field", field, "format", "yyyy-MM-dd or ISO-8601 datetime")
                    );
                }
            }
        }
    }

    private BigDecimal parseWeight(String value) {
        if (isBlank(value)) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            throw new CustomException(ErrorCode.INVALID_PARAMETER, Map.of("field", "weight"));
        }
    }

    private String saveProfileImage(UUID userId, MultipartFile profileImage) {
        String originalFilename = Optional.ofNullable(profileImage.getOriginalFilename()).orElse("profileImage");
        String extension = getFileExtension(originalFilename);
        String savedFilename = UUID.randomUUID() + extension;
        Path userUploadDir = PET_UPLOAD_ROOT.resolve(userId.toString());
        Path savedPath = userUploadDir.resolve(savedFilename);
        Path thumbnailPath = userUploadDir.resolve(THUMBNAIL_DIRECTORY)
                .resolve(removeExtension(savedFilename) + ".jpg");

        try {
            Files.createDirectories(userUploadDir);
            profileImage.transferTo(savedPath);
            createThumbnail(savedPath, thumbnailPath);
            return savedPath.toString().replace("\\", "/");
        } catch (IOException e) {
            deleteSavedImageQuietly(savedPath);
            throw new CustomException(ErrorCode.INTERNAL_SERVER_ERROR, Map.of("reason", "profileImage save failed"));
        }
    }

    private void createThumbnail(Path originalPath, Path thumbnailPath) throws IOException {
        BufferedImage source = ImageIO.read(originalPath.toFile());
        if (source == null) {
            throw new IOException("unsupported profile image format");
        }

        double scale = Math.min(
                (double) PROFILE_THUMBNAIL_MAX_SIZE / source.getWidth(),
                (double) PROFILE_THUMBNAIL_MAX_SIZE / source.getHeight()
        );
        scale = Math.min(scale, 1.0d);
        int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(source.getHeight() * scale));

        BufferedImage thumbnail = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = thumbnail.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(source, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }

        Files.createDirectories(thumbnailPath.getParent());
        if (!ImageIO.write(thumbnail, "jpg", thumbnailPath.toFile())) {
            throw new IOException("jpeg writer unavailable");
        }
    }

    private String getFileExtension(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == filename.length() - 1) {
            return "";
        }
        return filename.substring(dotIndex);
    }

    private String removeExtension(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        return dotIndex > 0 ? filename.substring(0, dotIndex) : filename;
    }

    private String toJson(Map<String, Object> detailData) {
        try {
            return objectMapper.writeValueAsString(detailData);
        } catch (JsonProcessingException e) {
            throw new CustomException(ErrorCode.INVALID_PARAMETER, Map.of("field", "speciesDetail"));
        }
    }

    private Map<String, Object> toSpeciesDetailMap(List<SpeciesDetailItem> speciesDetail) {
        if (speciesDetail == null || speciesDetail.isEmpty()) {
            return Map.of();
        }

        for (SpeciesDetailItem item : speciesDetail) {
            if (item == null || isBlank(item.key())) {
                throw new CustomException(ErrorCode.INVALID_PARAMETER, Map.of("field", "speciesDetail.key"));
            }
        }

        Map<String, Object> detailData = new LinkedHashMap<>();
        for (SpeciesDetailItem item : speciesDetail) {
            detailData.putIfAbsent(item.key().trim(), item.value());
        }
        return detailData;
    }

    private Map<String, Object> parseSpeciesDetail(String detailDataJson) {
        if (isBlank(detailDataJson)) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(detailDataJson, new TypeReference<LinkedHashMap<String, Object>>() {});
        } catch (JsonProcessingException e) {
            throw new CustomException(ErrorCode.INTERNAL_SERVER_ERROR, Map.of("reason", "invalid pet detail data"));
        }
    }

    private List<PetSpeciesDetailDisplayResponse> toSpeciesDetailDisplay(
            Map<String, Object> speciesDetail,
            List<PetProfileAttributeResponse> attributes) {
        return attributes.stream()
                .filter(attribute -> speciesDetail.containsKey(attribute.key()))
                .map(attribute -> {
                    Object value = speciesDetail.get(attribute.key());
                    String valueText = String.valueOf(value);
                    String optionLabel = attribute.options().stream()
                            .filter(option -> option.value().equals(valueText))
                            .map(PetProfileAttributeOptionResponse::labelKo)
                            .findFirst()
                            .orElse(null);
                    String valueLabelKo = optionLabel != null
                            ? optionLabel
                            : valueText + (isBlank(attribute.unit()) ? "" : attribute.unit());

                    return new PetSpeciesDetailDisplayResponse(
                            attribute.key(), attribute.labelKo(), value, valueLabelKo
                    );
                })
                .toList();
    }

    private void deleteSavedImageQuietly(Path savedImagePath) {
        if (savedImagePath == null) {
            return;
        }
        try {
            Files.deleteIfExists(savedImagePath);
            Path parent = savedImagePath.getParent();
            if (parent != null) {
                Path thumbnailPath = parent.resolve(THUMBNAIL_DIRECTORY)
                        .resolve(removeExtension(savedImagePath.getFileName().toString()) + ".jpg");
                Files.deleteIfExists(thumbnailPath);
            }
        } catch (IOException e) {
            logger.warn("failed to delete saved pet image after rollback. path={}", savedImagePath, e);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private Long asLong(Object value) {
        return value == null ? null : ((Number) value).longValue();
    }

    private Integer asInteger(Object value) {
        return value == null ? null : ((Number) value).intValue();
    }

    private String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static class ProfileAttributeBuilder {
        private final Long attributeId;
        private final String key;
        private final String labelKo;
        private final String labelEn;
        private final String inputType;
        private final String unit;
        private final boolean required;
        private final Integer sortOrder;
        private final String placeholderKo;
        private final String descriptionKo;
        private final List<PetProfileAttributeOptionResponse> options = new java.util.ArrayList<>();

        private ProfileAttributeBuilder(Map<String, Object> row) {
            this.attributeId = ((Number) row.get("attributeId")).longValue();
            this.key = String.valueOf(row.get("attributeKey"));
            this.labelKo = asNullableString(row.get("labelKo"));
            this.labelEn = asNullableString(row.get("labelEn"));
            this.inputType = String.valueOf(row.get("inputType"));
            this.unit = asNullableString(row.get("unit"));
            this.required = Boolean.TRUE.equals(row.get("required"));
            this.sortOrder = row.get("sortOrder") == null ? null : ((Number) row.get("sortOrder")).intValue();
            this.placeholderKo = asNullableString(row.get("placeholderKo"));
            this.descriptionKo = asNullableString(row.get("descriptionKo"));
        }

        private PetProfileAttributeResponse toResponse() {
            return new PetProfileAttributeResponse(
                    attributeId, key, labelKo, labelEn, inputType, unit, required,
                    sortOrder, placeholderKo, descriptionKo, List.copyOf(options)
            );
        }

        private static String asNullableString(Object value) {
            return value == null ? null : String.valueOf(value);
        }
    }
}
