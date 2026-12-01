package com.Aniverse.Common.controller;

import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.Aniverse.Common.dto.pets.request.PetRegisterInfo;
import com.Aniverse.Common.dto.pets.request.PetUpdateInfo;
import com.Aniverse.Common.services.Pets.Pets_Services;

@RestController
@RequestMapping("/Pets-social/Common/")
public class Pets {
	
	private Logger logger = LoggerFactory.getLogger(this.getClass());
	private Pets_Services pet_service;
	
	public Pets(Pets_Services pet_service) {
		this.pet_service = pet_service;
	}
	
	
	@PostMapping(
		    value = "api/pets/register",
		    consumes = MediaType.MULTIPART_FORM_DATA_VALUE
		)
		public ResponseEntity<?> register(
		    @RequestPart("data") PetRegisterInfo infos,
		    @RequestPart("profileImage") MultipartFile profileImage,
		    @RequestHeader("X-User-Id") String userId
		){

		Map<String, Object> Response = pet_service.registerPet(userId, infos, profileImage);
		
		
		return ResponseEntity.status(HttpStatus.CREATED).body(Response);
	}
	
	@GetMapping("api/me/pets")
	public ResponseEntity<Map<String, Object>> getMyPets(
			 @RequestHeader(value = "X-User-Id", required = false) String userId){
		  logger.info("uuid :" + userId);
		Map<String, Object> Response = new HashMap<>();
		  Response = pet_service.getMyPets(userId);
		
		return ResponseEntity.status(HttpStatus.OK).body(Response);
		
	}

    @GetMapping("api/me/pets/{petId}")
    public ResponseEntity<Map<String, Object>> getPetDetail(
            @RequestHeader("X-User-Id") String userId,
            @PathVariable("petId") String petId) {
        return ResponseEntity.ok(pet_service.getPetDetail(userId, petId));
    }

    @GetMapping("api/me/pets/{petId}/edit-form")
    public ResponseEntity<Map<String, Object>> getPetEditForm(
            @RequestHeader("X-User-Id") String userId,
            @PathVariable("petId") String petId) {
        return ResponseEntity.ok(pet_service.getPetEditForm(userId, petId));
    }

    @PatchMapping(
            value = "api/me/pets/{petId}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<Map<String, Object>> updatePet(
            @PathVariable("petId") String petId,
            @RequestPart("data") PetUpdateInfo info,
            @RequestPart(value = "profileImage", required = false) MultipartFile profileImage,
            @RequestHeader("X-User-Id") String userId) {
        return ResponseEntity.ok(pet_service.updatePet(userId, petId, info, profileImage));
    }
	
	@GetMapping("api/pet-categories")
	public ResponseEntity<Map<String, Object>> getCatagories(){
		Map<String, Object> Response = new HashMap<>();
		Response = pet_service.getCatagories();
		return ResponseEntity.status(HttpStatus.OK).body(Response);
		
	}
	
    @GetMapping("api/pet-categories/{catagoryCode}/breeds")
    public ResponseEntity<Map<String, Object>> getBreeds(@PathVariable("catagoryCode") String catagoryCode) {
        
		Map<String, Object> Response = new HashMap<>();
		Response  = pet_service.getBreeds(catagoryCode);
		return ResponseEntity.status(HttpStatus.OK).body(Response);
		
    }

    @GetMapping("api/pet-categories/{categoryCode}/profile-attributes")
    public ResponseEntity<Map<String, Object>> getProfileAttributes(
            @PathVariable("categoryCode") String categoryCode) {
        return ResponseEntity.ok(pet_service.getProfileAttributes(categoryCode));
    }

}
