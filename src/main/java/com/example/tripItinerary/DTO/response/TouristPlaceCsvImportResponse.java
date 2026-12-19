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
public class TouristPlaceCsvImportResponse {

    private int totalRows;

    private int inserted;

    private int updated;

    private int skipped;

    private int failed;

    @Builder.Default
    private List<String> errors = new ArrayList<>();
    
private List<FailedRow> failedRows;





@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public static class FailedRow {
    private long rowNumber;
    private String locationId;
    private String placeName;
    private String rawData;   // poori row ka data
    private String reason;    // kyu fail hua
}}