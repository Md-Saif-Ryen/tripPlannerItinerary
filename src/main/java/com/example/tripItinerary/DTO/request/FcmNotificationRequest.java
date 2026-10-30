package com.example.tripItinerary.DTO.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FcmNotificationRequest(

        @NotBlank @Size(max = 150) String title,

        @NotBlank @Size(max = 1000) String description,

        @NotBlank @Size(max = 300) String route,

        @Size(max = 200) String locationName,

        @Size(max = 200) String topic,

        @Size(max = 4096) String fcmToken,

        @NotBlank @Size(max = 100) String type) {
}