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
public class PopularDestinationLocation {

	private Long locationId;
	private String cityName;
	private String stateName;
	private String locationType;
	private Long count;
	private Double rating;
}