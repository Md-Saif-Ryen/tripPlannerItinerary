
package com.example.tripItinerary.Service;

import com.example.tripItinerary.DTO.request.FcmNotificationRequest;
import com.example.tripItinerary.DTO.response.FcmNotificationResponse;

public interface FcmNotificationService {

    FcmNotificationResponse sendNotification(
            FcmNotificationRequest request);
}
