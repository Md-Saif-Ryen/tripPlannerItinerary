package com.example.tripItinerary.Service;

import java.util.List;

import com.example.tripItinerary.DTO.request.AmenityRequest;
import com.example.tripItinerary.DTO.response.AmenityResponse;

public interface AmenityService {

    AmenityResponse create(AmenityRequest request);

    /**
     * Bulk create — accepts a JSON list and returns persisted rows in same order.
     */
    List<AmenityResponse> createBulk(List<AmenityRequest> requests);

    List<AmenityResponse> getAll();

    AmenityResponse getById(Long id);

    AmenityResponse update(Long id, AmenityRequest request);

    void delete(Long id);
}