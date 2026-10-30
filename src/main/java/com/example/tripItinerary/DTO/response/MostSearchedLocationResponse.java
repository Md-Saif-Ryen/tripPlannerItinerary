package com.example.tripItinerary.DTO.response;

import jakarta.annotation.Nullable;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MostSearchedLocationResponse {

    private String searchQuery;

    private Long searchCount;

    private Integer rank;
    
    @Nullable
    private String id;
}