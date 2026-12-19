package com.example.tripItinerary.DTO.response;

import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HotelCsvImportResponse {

    private int totalRows;

    private int inserted;

    private int updated;

    private int skipped;

    private int failed;

    @Builder.Default
    private List<String> errors = new ArrayList<>();

    @Builder.Default
    private List<FailedRow> failedRows = new ArrayList<>();

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FailedRow {

        private long rowNumber;

        private String locationId;

        private String hotelName;

        private String rawData;

        private String reason;
    }
}