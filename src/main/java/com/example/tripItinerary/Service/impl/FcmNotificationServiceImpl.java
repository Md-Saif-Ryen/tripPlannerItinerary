
package com.example.tripItinerary.Service.impl;

import com.example.tripItinerary.DTO.request.FcmNotificationRequest;
import com.example.tripItinerary.DTO.response.FcmNotificationResponse;
import com.example.tripItinerary.Service.FcmNotificationService;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class FcmNotificationServiceImpl
        implements FcmNotificationService {

    private final JdbcTemplate jdbcTemplate;

    private static final Pattern TOPIC_PATTERN = Pattern.compile("[a-zA-Z0-9-_.~%]+");

    @Override
    public FcmNotificationResponse sendNotification(
            FcmNotificationRequest request) {

        boolean hasToken = StringUtils.hasText(request.fcmToken());
        boolean hasTopic = StringUtils.hasText(request.topic());

        if (!hasToken && !hasTopic) {
            throw new IllegalArgumentException(
                    "Either fcmToken or topic must be provided.");
        }

        /*
         * Individual token has priority to prevent sending the same
         * notification to the user through both token and topic.
         */
        if (hasToken) {
            return sendToIndividualUser(request);
        }

        System.out.println("Notification has been send successfully");
        return sendToTopic(request);
    }

    private FcmNotificationResponse sendToIndividualUser(
            FcmNotificationRequest request) {

        String token = request.fcmToken().trim();

     

        String username = findUsernameByFcmToken(token);

        if (!StringUtils.hasText(username)) {
            throw new IllegalArgumentException(
                    "No registered user found for the provided FCM token.");
        }

        Map<String, String> data = buildDataPayload(
                request,
                username);

        Message message = Message.builder()
                .setToken(token)
                .setNotification(
                        Notification.builder()
                                .setTitle(request.title().trim())
                                .setBody(request.description().trim())
                                .build())
                .putAllData(data)
                .build();

        try {
            String messageId = FirebaseMessaging.getInstance().send(message);

            log.info(
                    "Individual FCM notification sent. messageId={}, username={}",
                    messageId,
                    username);

            return new FcmNotificationResponse(
                    true,
                    "Notification sent successfully.",
                    username,
                    "TOKEN");

        } catch (FirebaseMessagingException exception) {
            log.error(
                    "Failed to send individual FCM notification. username={}",
                    username,
                    exception);

            throw new IllegalStateException(
                    "Failed to send FCM notification.",
                    exception);
        }
    }

    private FcmNotificationResponse sendToTopic(
            FcmNotificationRequest request) {

        String topic = request.topic().trim();

        if (!TOPIC_PATTERN.matcher(topic).matches()) {
            throw new IllegalArgumentException(
                    "Invalid FCM topic format.");
        }

        Map<String, String> data = buildDataPayload(
                request,
                "");

        Message message = Message.builder()
                .setTopic(topic)
                .setNotification(
                        Notification.builder()
                                .setTitle(request.title().trim())
                                .setBody(request.description().trim())
                                .build())
                .putAllData(data)
                .build();

        try {
            String messageId = FirebaseMessaging.getInstance().send(message);

            log.info(
                    "Topic FCM notification sent. messageId={}, topic={}",
                    messageId,
                    topic);

            return new FcmNotificationResponse(
                    true,
                    "Topic notification sent successfully.",
                    null,
                    "TOPIC");

        } catch (FirebaseMessagingException exception) {
            log.error(
                    "Failed to send FCM notification to topic={}",
                    topic,
                    exception);

            throw new IllegalStateException(
                    "Failed to send topic notification.",
                    exception);
        }
    }

    private String findUsernameByFcmToken(String token) {

        String sql = """
                SELECT u.full_name
                FROM user_fcm_tokens t
                JOIN users u ON u.id = t.user_id
                WHERE t.fcm_token = ?
                LIMIT 1
                """;

        return jdbcTemplate.query(
                sql,
                preparedStatement -> preparedStatement.setString(1, token),
                resultSet -> {
                    if (resultSet.next()) {
                        String name = resultSet.getString("full_name");
                        return name == null ? "" : name;
                    }
                    return "";
                });
    }

    private Map<String, String> buildDataPayload(
            FcmNotificationRequest request,
            String username) {

        Map<String, String> data = new HashMap<>();

        data.put("title", request.title().trim());
        data.put("body", request.description().trim());
        data.put("description", request.description().trim());
        data.put("route", request.route().trim());
        data.put("locationName", safeValue(request.locationName()));
        data.put("username", safeValue(username));
        data.put("type", request.type().trim());

        if (StringUtils.hasText(request.topic())) {
            data.put("topic", request.topic().trim());
        }

        return data;
    }
    private String safeValue(String value) {
        return value == null ? "" : value.trim();
    }
}
