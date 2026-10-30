package com.example.tripItinerary.DTO.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PopularTripResponse {

    private Long itineraryId;
    private String title;
    private String description;

    private Long locationId;
    private String cityName;
    private String stateName;

    private Double rating;

    private Integer durationDays;
    private String coverImage;
}