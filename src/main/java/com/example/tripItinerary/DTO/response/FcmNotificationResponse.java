
package com.example.tripItinerary.DTO.response;

public record FcmNotificationResponse(
        boolean success,
        String message,
        String username,
        String target) {
}
