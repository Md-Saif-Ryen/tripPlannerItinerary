
package com.example.tripItinerary.DTO.projection;

public interface PopularDestinationLocationProjection {

    Long getLocationId();

    String getCityName();

    String getStateName();

    String getLocationType();

    Long getItineraryCount();

    Double getRating();
}
