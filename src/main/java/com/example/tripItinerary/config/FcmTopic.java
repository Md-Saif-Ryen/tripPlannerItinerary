
package com.example.tripItinerary.config;

public final class FcmTopic {

    private FcmTopic() {
    }

    // All app users
    public static final String TRAVILO_UPDATES = "travilo_updates";

    // Users who are not logged in
    public static final String TRAVILO_GUEST = "travilo_guest";

    // Logged-in users who have not planned a trip
    public static final String TRAVILO_LOGIN_NO_TRIP = "travilo_login_no_trip";

    // Logged-in users who have planned a trip
    public static final String TRAVILO_ACTIVE_USER = "travilo_active_user";
}
