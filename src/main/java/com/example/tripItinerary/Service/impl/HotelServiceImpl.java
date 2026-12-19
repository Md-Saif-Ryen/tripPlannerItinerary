package com.example.tripItinerary.Service.impl;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.example.tripItinerary.DTO.request.HotelRequest;
import com.example.tripItinerary.DTO.response.HotelCsvImportResponse;
import com.example.tripItinerary.DTO.response.HotelResponse;
import com.example.tripItinerary.Entity.Amenity;
import com.example.tripItinerary.Entity.Hotel;
import com.example.tripItinerary.Entity.HotelImage;
import com.example.tripItinerary.Entity.Location;
import com.example.tripItinerary.Mapper.HotelMapper;
import com.example.tripItinerary.Repo.AmenityRepository;
import com.example.tripItinerary.Repo.HotelRepository;
import com.example.tripItinerary.Repo.LocationRepository;
import com.example.tripItinerary.Service.HotelService;
import com.example.tripItinerary.exception.ResourceNotFoundException;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class HotelServiceImpl implements HotelService {

        private final HotelRepository hotelRepository;
        private final LocationRepository locationRepository;
        private final AmenityRepository amenityRepository;
        private final HotelMapper hotelMapper;

        private static final DateTimeFormatter CSV_TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm",
                        Locale.ENGLISH);

        // ============================================================
        // CREATE
        // ============================================================

        @Override
        public HotelResponse create(HotelRequest request) {

                Location location = getLocation(request.getLocationId());

                Hotel hotel = hotelMapper.toEntity(request);

                hotel.setLocation(location);

                if (hotel.getPricePerNight() == null) {
                        hotel.setPricePerNight(BigDecimal.ZERO);
                }

                if (hotel.getActive() == null) {
                        hotel.setActive(true);
                }

                // Backend-managed relationships
                setAmenities(hotel, request.getAmenityIds());
                setImages(hotel, request.getImages());

                // Calculate weight on a 100-point scale
                hotel.setHotelWeight(calculateHotelWeight(hotel));

                Hotel savedHotel = hotelRepository.save(hotel);

                return hotelMapper.toResponse(savedHotel);
        }

        // ============================================================
        // BULK CREATE
        // ============================================================

        @Override
        public List<HotelResponse> bulkCreate(List<HotelRequest> requests) {

                if (requests == null || requests.isEmpty()) {
                        return List.of();
                }

                List<Hotel> hotels = new ArrayList<>();
                Map<Long, Location> locationCache = new HashMap<>();

                for (HotelRequest request : requests) {

                        Location location = locationCache.computeIfAbsent(
                                        request.getLocationId(),
                                        this::getLocation);

                        Hotel hotel = hotelMapper.toEntity(request);

                        hotel.setLocation(location);

                        if (hotel.getPricePerNight() == null) {
                                hotel.setPricePerNight(BigDecimal.ZERO);
                        }

                        if (hotel.getActive() == null) {
                                hotel.setActive(true);
                        }

                        setAmenities(hotel, request.getAmenityIds());
                        setImages(hotel, request.getImages());

                        hotel.setHotelWeight(calculateHotelWeight(hotel));

                        hotels.add(hotel);
                }

                List<Hotel> savedHotels = hotelRepository.saveAll(hotels);

                return savedHotels.stream()
                                .map(hotelMapper::toResponse)
                                .toList();
        }

        // ============================================================
        // UPDATE
        // ============================================================

        @Override
        public HotelResponse update(Long id, HotelRequest request) {

                Hotel hotel = hotelRepository.findDetailById(id)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Hotel not found with id : " + id));

                if (request.getLocationId() != null &&
                                (hotel.getLocation() == null ||
                                                !request.getLocationId().equals(hotel.getLocation().getId()))) {

                        hotel.setLocation(getLocation(request.getLocationId()));
                }

                hotel.setHotelName(request.getHotelName());
                hotel.setDescription(request.getDescription());
                hotel.setAddress(request.getAddress());

                hotel.setPricePerNight(
                                request.getPricePerNight() != null
                                                ? request.getPricePerNight()
                                                : BigDecimal.ZERO);

                hotel.setLatitude(request.getLatitude());
                hotel.setLongitude(request.getLongitude());
                hotel.setStarRating(request.getStarRating());
                hotel.setTotalRooms(request.getTotalRooms());
                hotel.setCheckInTime(request.getCheckInTime());
                hotel.setCheckOutTime(request.getCheckOutTime());
                hotel.setContactNumber(request.getContactNumber());
                hotel.setWebsiteUrl(request.getWebsiteUrl());

                if (request.getActive() != null) {
                        hotel.setActive(request.getActive());
                }

                // Null means keep existing relationships.
                // Empty list means clear existing relationships.
                if (request.getAmenityIds() != null) {
                        setAmenities(hotel, request.getAmenityIds());
                }

                if (request.getImages() != null) {
                        setImages(hotel, request.getImages());
                }

                // Average rating is maintained by the review system.
                hotel.setHotelWeight(calculateHotelWeight(hotel));

                Hotel updatedHotel = hotelRepository.save(hotel);

                return hotelMapper.toResponse(updatedHotel);
        }

        // ============================================================
        // GET BY ID
        // ============================================================

        @Override
        @Transactional(readOnly = true)
        public HotelResponse getById(Long id) {

                Hotel hotel = hotelRepository.findDetailById(id)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Hotel not found with id : " + id));

                return hotelMapper.toResponse(hotel);
        }

        // ============================================================
        // GET ALL
        // ============================================================

        @Override
        @Transactional(readOnly = true)
        public Page<HotelResponse> getAll(Pageable pageable) {

                return hotelRepository.findAllOptimized(pageable)
                                .map(hotelMapper::toResponse);
        }

        // ============================================================
        // GET BY LOCATION
        // ============================================================

        @Override
        @Transactional(readOnly = true)
        public Page<HotelResponse> getByLocation(
                        Long locationId,
                        Pageable pageable) {

                if (!locationRepository.existsById(locationId)) {
                        throw new ResourceNotFoundException(
                                        "Location not found with id : " + locationId);
                }

                return hotelRepository
                                .findByLocationOptimized(locationId, pageable)
                                .map(hotelMapper::toResponse);
        }

        // ============================================================
        // DELETE
        // ============================================================

        @Override
        public void delete(@NonNull Long id) {

                Hotel hotel = hotelRepository.findById(id)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Hotel not found with id : " + id));

                hotelRepository.delete(hotel);
        }

        // ============================================================
        // COUNT
        // ============================================================

        @Override
        @Transactional(readOnly = true)
        public long countAll() {
                return hotelRepository.countAllHotels();
        }

        @Override
        @Transactional(readOnly = true)
        public long countByLocation(Long locationId) {
                return hotelRepository.countByLocationId(locationId);
        }

        // ============================================================
        // LOCATION HELPER
        // ============================================================

        private Location getLocation(Long locationId) {

                if (locationId == null) {
                        throw new IllegalArgumentException("Location id is required.");
                }

                return locationRepository.findById(locationId)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Location not found with id : " + locationId));
        }

        // ============================================================
        // AMENITY MAPPING
        // ============================================================

        private void setAmenities(
                        Hotel hotel,
                        List<Long> amenityIds) {

                hotel.getAmenities().clear();

                if (amenityIds == null || amenityIds.isEmpty()) {
                        return;
                }

                List<Long> uniqueIds = amenityIds.stream()
                                .filter(id -> id != null)
                                .distinct()
                                .toList();

                if (uniqueIds.isEmpty()) {
                        return;
                }

                List<Amenity> amenities = amenityRepository.findAllById(uniqueIds);

                if (amenities.size() != uniqueIds.size()) {

                        Set<Long> foundIds = new HashSet<>();

                        for (Amenity amenity : amenities) {
                                foundIds.add(amenity.getId());
                        }

                        List<Long> missingIds = uniqueIds.stream()
                                        .filter(id -> !foundIds.contains(id))
                                        .toList();

                        throw new ResourceNotFoundException(
                                        "Amenity not found with ids : " + missingIds);
                }

                hotel.getAmenities().addAll(amenities);
        }

        // ============================================================
        // HOTEL IMAGE MAPPING
        // ============================================================

        private void setImages(
                        Hotel hotel,
                        List<String> imageUrls) {

                hotel.getImages().clear();

                if (imageUrls == null || imageUrls.isEmpty()) {
                        return;
                }

                for (String imageUrl : imageUrls) {

                        if (imageUrl == null || imageUrl.isBlank()) {
                                continue;
                        }

                        HotelImage image = new HotelImage();

                        image.setHotel(hotel);
                        image.setImageUrl(imageUrl.trim());

                        hotel.getImages().add(image);
                }
        }

        // ============================================================
        // CSV IMPORT
        // ============================================================

        @Override
        public HotelCsvImportResponse importCsv(MultipartFile file) {

                validateCsvFile(file);

                HotelCsvImportResponse result = HotelCsvImportResponse.builder()
                                .totalRows(0)
                                .inserted(0)
                                .updated(0)
                                .skipped(0)
                                .failed(0)
                                .errors(new ArrayList<>())
                                .failedRows(new ArrayList<>())
                                .build();

                Map<Long, Location> locationCache = new HashMap<>();

                // Prevent duplicate names in the same CSV import.
                Map<Long, Set<String>> importedNamesByLocation = new HashMap<>();

                List<Hotel> hotelsToSave = new ArrayList<>();

                try (
                                BufferedReader reader = new BufferedReader(
                                                new InputStreamReader(
                                                                file.getInputStream(),
                                                                StandardCharsets.UTF_8));

                                CSVParser parser = CSVFormat.DEFAULT.builder()
                                                .setHeader()
                                                .setSkipHeaderRecord(true)
                                                .setIgnoreHeaderCase(true)
                                                .setTrim(true)
                                                .build()
                                                .parse(reader)) {

                        int rowNumber = 1;

                        for (CSVRecord record : parser) {

                                rowNumber++;
                                result.setTotalRows(result.getTotalRows() + 1);

                                try {

                                        HotelRequest request = parseCsvRecord(record);

                                        if (request.getLocationId() == null ||
                                                        !hasText(request.getHotelName())) {

                                                addError(
                                                                result,
                                                                rowNumber,
                                                                "locationId and hotelName are required.",
                                                                record);

                                                result.setSkipped(result.getSkipped() + 1);
                                                continue;
                                        }

                                        // Fetch and cache location.
                                        Location location = locationCache.get(
                                                        request.getLocationId());

                                        if (location == null) {

                                                location = locationRepository.findById(
                                                                request.getLocationId()).orElse(null);

                                                if (location == null) {

                                                        addError(
                                                                        result,
                                                                        rowNumber,
                                                                        "Location not found with id : " +
                                                                                        request.getLocationId(),
                                                                        record);

                                                        result.setFailed(result.getFailed() + 1);
                                                        continue;
                                                }

                                                locationCache.put(
                                                                request.getLocationId(),
                                                                location);
                                        }

                                        // Check duplicates in the database.
                                        // Uses the repository method added below.
                                        List<Hotel> existingHotels = hotelRepository.findAllByLocation_Id(
                                                        request.getLocationId());

                                        String normalizedName = normalizeName(
                                                        request.getHotelName());

                                        boolean alreadyExists = existingHotels.stream()
                                                        .anyMatch(existing -> normalizeName(existing.getHotelName())
                                                                        .equals(normalizedName));

                                        // Check duplicates in the current CSV.
                                        Set<String> importedNames = importedNamesByLocation.computeIfAbsent(
                                                        request.getLocationId(),
                                                        ignored -> new HashSet<>());

                                        if (alreadyExists ||
                                                        importedNames.contains(normalizedName)) {

                                                addError(
                                                                result,
                                                                rowNumber,
                                                                "Duplicate hotel name at location : " +
                                                                                request.getHotelName(),
                                                                record);

                                                result.setSkipped(result.getSkipped() + 1);
                                                continue;
                                        }

                                        Hotel hotel = hotelMapper.toEntity(request);

                                        hotel.setLocation(location);

                                        if (hotel.getPricePerNight() == null) {
                                                hotel.setPricePerNight(BigDecimal.ZERO);
                                        }

                                        if (hotel.getActive() == null) {
                                                hotel.setActive(true);
                                        }

                                        setAmenities(hotel, request.getAmenityIds());
                                        setImages(hotel, request.getImages());

                                        hotel.setHotelWeight(calculateHotelWeight(hotel));

                                        hotelsToSave.add(hotel);

                                        importedNames.add(normalizedName);

                                } catch (Exception exception) {

                                        log.error(
                                                        "Failed to process CSV row {}",
                                                        rowNumber,
                                                        exception);

                                        addError(
                                                        result,
                                                        rowNumber,
                                                        exception.getMessage() != null
                                                                        ? exception.getMessage()
                                                                        : "Unexpected row processing error.",
                                                        record);

                                        result.setFailed(result.getFailed() + 1);
                                }
                        }

                        // Save all valid rows.
                        if (!hotelsToSave.isEmpty()) {

                                hotelRepository.saveAll(hotelsToSave);

                                result.setInserted(hotelsToSave.size());

                                log.info(
                                                "CSV import saved {} hotels.",
                                                hotelsToSave.size());
                        }

                } catch (Exception exception) {

                        log.error("CSV import failed.", exception);

                        result.getErrors().add(
                                        "CSV import failed : " + exception.getMessage());
                }

                log.info(
                                "CSV import finished. totalRows={}, inserted={}, skipped={}, failed={}",
                                result.getTotalRows(),
                                result.getInserted(),
                                result.getSkipped(),
                                result.getFailed());

                return result;
        }

        // ============================================================
        // CSV VALIDATION
        // ============================================================

        private void validateCsvFile(MultipartFile file) {

                if (file == null || file.isEmpty()) {
                        throw new IllegalArgumentException("CSV file is empty.");
                }

                String fileName = file.getOriginalFilename();

                if (fileName == null ||
                                !fileName.toLowerCase(Locale.ENGLISH).endsWith(".csv")) {

                        throw new IllegalArgumentException(
                                        "Only .csv files are allowed.");
                }
        }

        // ============================================================
        // CSV ERROR HANDLER
        // ============================================================

        private void addError(
                        HotelCsvImportResponse result,
                        long rowNumber,
                        String message,
                        CSVRecord record) {

                result.getErrors().add(
                                "Row " + rowNumber + " : " + message);

                result.getFailedRows().add(
                                HotelCsvImportResponse.FailedRow.builder()
                                                .rowNumber(rowNumber)
                                                .locationId(getValue(
                                                                record,
                                                                "locationId",
                                                                "location_id"))
                                                .hotelName(getValue(
                                                                record,
                                                                "hotelName",
                                                                "hotel_name",
                                                                "name"))
                                                .rawData(record != null
                                                                ? record.toString()
                                                                : null)
                                                .reason(message)
                                                .build());
        }

        // ============================================================
        // CSV RECORD PARSER
        // ============================================================

        private HotelRequest parseCsvRecord(CSVRecord record) {

                HotelRequest request = new HotelRequest();

                request.setLocationId(
                                parseLong(getValue(
                                                record,
                                                "locationId",
                                                "location_id")));

                request.setHotelName(
                                getValue(
                                                record,
                                                "hotelName",
                                                "hotel_name",
                                                "name"));

                request.setDescription(getValue(record, "description"));
                request.setAddress(getValue(record, "address"));

                request.setPricePerNight(
                                parseBigDecimal(getValue(
                                                record,
                                                "pricePerNight",
                                                "price_per_night",
                                                "price")));

                request.setLatitude(
                                parseBigDecimal(getValue(
                                                record,
                                                "latitude",
                                                "lat")));

                request.setLongitude(
                                parseBigDecimal(getValue(
                                                record,
                                                "longitude",
                                                "lng",
                                                "lon")));

                request.setStarRating(
                                parseInteger(getValue(
                                                record,
                                                "starRating",
                                                "star_rating",
                                                "rating")));

                request.setTotalRooms(
                                parseInteger(getValue(
                                                record,
                                                "totalRooms",
                                                "total_rooms",
                                                "rooms")));

                request.setCheckInTime(
                                parseTime(getValue(
                                                record,
                                                "checkInTime",
                                                "check_in_time")));

                request.setCheckOutTime(
                                parseTime(getValue(
                                                record,
                                                "checkOutTime",
                                                "check_out_time")));

                request.setContactNumber(
                                getValue(
                                                record,
                                                "contactNumber",
                                                "contact_number",
                                                "phone"));

                request.setWebsiteUrl(
                                getValue(
                                                record,
                                                "websiteUrl",
                                                "website_url",
                                                "website"));

                request.setActive(
                                parseBoolean(getValue(
                                                record,
                                                "active",
                                                "isActive",
                                                "is_active")));

                request.setAmenityIds(
                                parseLongList(getValue(
                                                record,
                                                "amenityIds",
                                                "amenity_ids")));

                request.setImages(
                                parseStringList(getValue(
                                                record,
                                                "images",
                                                "imageUrls",
                                                "image_urls")));

                return request;
        }

        // ============================================================
        // CSV VALUE HELPERS
        // ============================================================

        private String getValue(
                        CSVRecord record,
                        String... names) {

                if (record == null || names == null) {
                        return null;
                }

                for (String name : names) {

                        if (name == null) {
                                continue;
                        }

                        try {

                                if (record.isMapped(name)) {

                                        String value = record.get(name);

                                        if (hasText(value)) {
                                                return value.trim();
                                        }
                                }

                        } catch (IllegalArgumentException ignored) {
                                // Column not present.
                        }
                }

                return null;
        }

        private Long parseLong(String value) {

                if (!hasText(value)) {
                        return null;
                }

                try {
                        return Long.parseLong(value.trim());
                } catch (NumberFormatException exception) {
                        return null;
                }
        }

        private Integer parseInteger(String value) {

                if (!hasText(value)) {
                        return null;
                }

                try {
                        return Integer.parseInt(value.trim());
                } catch (NumberFormatException exception) {
                        return null;
                }
        }

        private BigDecimal parseBigDecimal(String value) {

                if (!hasText(value)) {
                        return null;
                }

                try {
                        return new BigDecimal(value.trim());
                } catch (NumberFormatException exception) {
                        return null;
                }
        }

        private Boolean parseBoolean(String value) {

                if (!hasText(value)) {
                        return null;
                }

                String normalized = value.trim().toLowerCase(Locale.ENGLISH);

                if (normalized.equals("true") ||
                                normalized.equals("yes") ||
                                normalized.equals("1")) {
                        return Boolean.TRUE;
                }

                if (normalized.equals("false") ||
                                normalized.equals("no") ||
                                normalized.equals("0")) {
                        return Boolean.FALSE;
                }

                return null;
        }

        private LocalTime parseTime(String value) {

                if (!hasText(value)) {
                        return null;
                }

                String text = value.trim();

                try {
                        return LocalTime.parse(text, CSV_TIME_FORMATTER);
                } catch (DateTimeParseException ignored) {
                        try {
                                return LocalTime.parse(text);
                        } catch (DateTimeParseException exception) {
                                return null;
                        }
                }
        }

        private List<Long> parseLongList(String value) {

                if (!hasText(value)) {
                        return null;
                }

                List<Long> ids = new ArrayList<>();

                for (String item : value.split("[,;]")) {

                        Long id = parseLong(item);

                        if (id != null) {
                                ids.add(id);
                        }
                }

                return ids;
        }

        private List<String> parseStringList(String value) {

                if (!hasText(value)) {
                        return null;
                }

                List<String> values = new ArrayList<>();

                for (String item : value.split("[,;]")) {

                        if (hasText(item)) {
                                values.add(item.trim());
                        }
                }

                return values;
        }

        private String normalizeName(String name) {

                return name == null
                                ? ""
                                : name.trim().toLowerCase(Locale.ENGLISH);
        }

        // ============================================================
        // HOTEL WEIGHT CALCULATION (100 POINTS)
        // ============================================================
        //
        // Price : 30
        // Rating : 25
        // Total Rooms : 15
        // Active : 10
        // Check-in : 5
        // Check-out : 5
        // Contact : 3
        // Website : 3
        // Description : 4
        //
        // Total : 100
        // ============================================================

        private Integer calculateHotelWeight(Hotel hotel) {

                if (hotel == null) {
                        return 0;
                }

                BigDecimal weight = BigDecimal.ZERO;

                weight = weight.add(
                                calculatePriceScore(hotel.getPricePerNight()));

                weight = weight.add(
                                calculateRatingScore(hotel));

                weight = weight.add(
                                calculateRoomsScore(hotel.getTotalRooms()));

                if (Boolean.TRUE.equals(hotel.getActive())) {
                        weight = weight.add(BigDecimal.valueOf(10));
                }

                weight = weight.add(
                                calculateCheckInScore(hotel.getCheckInTime()));

                weight = weight.add(
                                calculateCheckOutScore(hotel.getCheckOutTime()));

                if (hasText(hotel.getContactNumber())) {
                        weight = weight.add(BigDecimal.valueOf(3));
                }

                if (hasText(hotel.getWebsiteUrl())) {
                        weight = weight.add(BigDecimal.valueOf(3));
                }

                if (hasText(hotel.getDescription())) {
                        weight = weight.add(BigDecimal.valueOf(4));
                }

                return weight
                                .min(BigDecimal.valueOf(100))
                                .setScale(0, RoundingMode.HALF_UP)
                                .intValue();
        }

        private BigDecimal calculatePriceScore(BigDecimal pricePerNight) {

                if (pricePerNight == null ||
                                pricePerNight.signum() <= 0) {
                        return BigDecimal.ZERO;
                }

                if (pricePerNight.compareTo(BigDecimal.valueOf(1_000)) <= 0) {
                        return BigDecimal.valueOf(30);
                }

                if (pricePerNight.compareTo(BigDecimal.valueOf(2_000)) <= 0) {
                        return BigDecimal.valueOf(25);
                }

                if (pricePerNight.compareTo(BigDecimal.valueOf(5_000)) <= 0) {
                        return BigDecimal.valueOf(20);
                }

                if (pricePerNight.compareTo(BigDecimal.valueOf(10_000)) <= 0) {
                        return BigDecimal.valueOf(12);
                }

                if (pricePerNight.compareTo(BigDecimal.valueOf(20_000)) <= 0) {
                        return BigDecimal.valueOf(5);
                }

                return BigDecimal.ZERO;
        }

        private BigDecimal calculateRatingScore(Hotel hotel) {

                BigDecimal rating = hotel.getAverageRating();

                if (rating == null || rating.signum() <= 0) {

                        Integer stars = hotel.getStarRating();

                        rating = stars != null
                                        ? BigDecimal.valueOf(stars)
                                        : BigDecimal.ZERO;
                }

                if (rating.signum() <= 0) {
                        return BigDecimal.ZERO;
                }

                if (rating.compareTo(BigDecimal.valueOf(5)) >= 0) {
                        return BigDecimal.valueOf(25);
                }

                return rating.multiply(BigDecimal.valueOf(5))
                                .setScale(2, RoundingMode.HALF_UP);
        }

        private BigDecimal calculateRoomsScore(Integer totalRooms) {

                if (totalRooms == null || totalRooms <= 0) {
                        return BigDecimal.ZERO;
                }

                if (totalRooms <= 10) {
                        return BigDecimal.valueOf(5);
                }

                if (totalRooms <= 50) {
                        return BigDecimal.valueOf(8);
                }

                if (totalRooms <= 100) {
                        return BigDecimal.valueOf(12);
                }

                return BigDecimal.valueOf(15);
        }

        private BigDecimal calculateCheckInScore(LocalTime checkInTime) {

                if (checkInTime == null) {
                        return BigDecimal.ZERO;
                }

                if (!checkInTime.isAfter(LocalTime.of(12, 0))) {
                        return BigDecimal.valueOf(5);
                }

                if (!checkInTime.isAfter(LocalTime.of(14, 0))) {
                        return BigDecimal.valueOf(4);
                }

                if (!checkInTime.isAfter(LocalTime.of(15, 0))) {
                        return BigDecimal.valueOf(3);
                }

                if (!checkInTime.isAfter(LocalTime.of(16, 0))) {
                        return BigDecimal.valueOf(2);
                }

                return BigDecimal.ONE;
        }

        private BigDecimal calculateCheckOutScore(LocalTime checkOutTime) {

                if (checkOutTime == null) {
                        return BigDecimal.ZERO;
                }

                if (!checkOutTime.isBefore(LocalTime.of(12, 0))) {
                        return BigDecimal.valueOf(5);
                }

                if (!checkOutTime.isBefore(LocalTime.of(11, 0))) {
                        return BigDecimal.valueOf(4);
                }

                if (!checkOutTime.isBefore(LocalTime.of(10, 0))) {
                        return BigDecimal.valueOf(3);
                }

                if (!checkOutTime.isBefore(LocalTime.of(9, 0))) {
                        return BigDecimal.valueOf(2);
                }

                return BigDecimal.ONE;
        }

        // ============================================================
        // COMMON
        // ============================================================

        private boolean hasText(String value) {
                return value != null && !value.trim().isEmpty();
        }
}