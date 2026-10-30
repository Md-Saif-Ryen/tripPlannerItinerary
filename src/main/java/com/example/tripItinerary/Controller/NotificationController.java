
package com.example.tripItinerary.Controller;

import com.example.tripItinerary.DTO.request.FcmNotificationRequest;
import com.example.tripItinerary.DTO.response.ApiResponse;
import com.example.tripItinerary.DTO.response.FcmNotificationResponse;
import com.example.tripItinerary.Service.FcmNotificationService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Validated
public class NotificationController {

        private final FcmNotificationService fcmNotificationService;

        // ============================================================
        // SEND NOTIFICATION TO INDIVIDUAL TOKEN OR TOPIC
        // ============================================================

        @PostMapping("/send")
        public ResponseEntity<FcmNotificationResponse> sendNotification(
                        @Valid @RequestBody FcmNotificationRequest request) {

                FcmNotificationResponse response = fcmNotificationService.sendNotification(request);

                return ResponseEntity.ok(response);
        }

        // ============================================================
        // SEND NOTIFICATION TO A SINGLE TOKEN (LEGACY ENDPOINT)
        // ============================================================

        @PostMapping("/send-legacy")
        public ResponseEntity<ApiResponse<Void>> sendLegacyNotification(
                        @RequestParam @NotBlank String fcmToken,
                        @RequestParam @NotBlank @Size(max = 150) String title,
                        @RequestParam @NotBlank @Size(max = 1000) String body) {

                FcmNotificationRequest request = new FcmNotificationRequest(
                                title,
                                body,
                                "/",
                                null,
                                null,
                                fcmToken,
                                "GENERAL_UPDATE");

                fcmNotificationService.sendNotification(request);

                return ResponseEntity.ok(
                                ApiResponse.success(
                                                "Notification sent successfully.",
                                                null));
        }

        // ============================================================
        // SEND BULK NOTIFICATION
        // ============================================================

        @PostMapping("/sendBulk")
        public ResponseEntity<ApiResponse<Void>> sendBulkNotification(
                        @RequestBody List<@NotBlank String> fcmTokens,
                        @RequestParam @NotBlank @Size(max = 150) String title,
                        @RequestParam @NotBlank @Size(max = 1000) String body) {

                if (fcmTokens == null || fcmTokens.isEmpty()) {
                        throw new IllegalArgumentException(
                                        "At least one FCM token is required.");
                }

                for (String token : fcmTokens) {
                        FcmNotificationRequest request = new FcmNotificationRequest(
                                        title,
                                        body,
                                        "/",
                                        null,
                                        null,
                                        token,
                                        "GENERAL_UPDATE");

                        fcmNotificationService.sendNotification(request);
                }

                return ResponseEntity.ok(
                                ApiResponse.success(
                                                "Bulk notification sending completed.",
                                                null));
        }
}
