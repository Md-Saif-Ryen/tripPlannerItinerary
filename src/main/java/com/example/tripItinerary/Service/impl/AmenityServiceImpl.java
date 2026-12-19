package com.example.tripItinerary.Service.impl;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.tripItinerary.DTO.request.AmenityRequest;
import com.example.tripItinerary.DTO.response.AmenityResponse;
import com.example.tripItinerary.Entity.Amenity;
import com.example.tripItinerary.Repo.AmenityRepository;
import com.example.tripItinerary.Service.AmenityService;
import com.example.tripItinerary.exception.ResourceNotFoundException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class AmenityServiceImpl implements AmenityService {

    private final AmenityRepository amenityRepository;

    // -------------------------------------------------------------------------
    // CREATE — single
    // -------------------------------------------------------------------------
    @Override
    public AmenityResponse create(AmenityRequest request) {

        String name = request.getName().trim();

        if (amenityRepository.existsByNameIgnoreCase(name)) {
            throw new IllegalArgumentException(
                    "Amenity already exists: " + name);
        }

        Amenity amenity = Amenity.builder()
                .name(name)
                .build();

        return mapToResponse(amenityRepository.save(amenity));
    }

    // -------------------------------------------------------------------------
    // CREATE — bulk (list form)
    // -------------------------------------------------------------------------
    @Override
    public List<AmenityResponse> createBulk(List<AmenityRequest> requests) {

        if (requests == null || requests.isEmpty()) {
            return List.of();
        }

        List<AmenityResponse> results = new ArrayList<>();

        for (AmenityRequest req : requests) {

            // skip null / blank entries safely
            if (req == null || req.getName() == null || req.getName().isBlank()) {
                continue;
            }

            String name = req.getName().trim();

            // idempotent: skip if already exists (case-insensitive)
            if (amenityRepository.existsByNameIgnoreCase(name)) {
                continue;
            }

            Amenity amenity = Amenity.builder()
                    .name(name)
                    .build();

            results.add(mapToResponse(amenityRepository.save(amenity)));
        }

        return results;
    }

    // -------------------------------------------------------------------------
    // GET ALL
    // -------------------------------------------------------------------------
    @Override
    @Transactional(readOnly = true)
    public List<AmenityResponse> getAll() {

        return amenityRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // -------------------------------------------------------------------------
    // GET BY ID
    // -------------------------------------------------------------------------
    @Override
    @Transactional(readOnly = true)
    public AmenityResponse getById(Long id) {

        Amenity amenity = findAmenity(id);

        return mapToResponse(amenity);
    }

    // -------------------------------------------------------------------------
    // UPDATE
    // -------------------------------------------------------------------------
    @Override
    public AmenityResponse update(Long id, AmenityRequest request) {

        Amenity amenity = findAmenity(id);

        String name = request.getName().trim();

        if (amenityRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new IllegalArgumentException(
                    "Amenity already exists: " + name);
        }

        amenity.setName(name);

        return mapToResponse(amenityRepository.save(amenity));
    }

    // -------------------------------------------------------------------------
    // DELETE
    // -------------------------------------------------------------------------
    @Override
    public void delete(Long id) {

        Amenity amenity = findAmenity(id);

        if (amenity.getHotels() != null && !amenity.getHotels().isEmpty()) {
            throw new IllegalStateException(
                    "Cannot delete amenity because it is associated with hotels.");
        }

        amenityRepository.delete(amenity);
    }

    // -------------------------------------------------------------------------
    // HELPERS
    // -------------------------------------------------------------------------
    private Amenity findAmenity(Long id) {

        return amenityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Amenity not found with id: " + id));
    }

    private AmenityResponse mapToResponse(Amenity amenity) {

        return AmenityResponse.builder()
                .id(amenity.getId())
                .name(amenity.getName())
                .build();
    }
}