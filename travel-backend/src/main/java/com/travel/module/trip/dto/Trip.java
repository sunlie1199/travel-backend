package com.travel.module.trip.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import javax.validation.Valid;
import javax.validation.constraints.*;

public final class Trip {
    private Trip() {}

    public enum State { DRAFT, CONFIRMED, COMPLETED, CANCELLED }
    public enum StopState { PLANNED, VISITED, SKIPPED }
    public enum Kind { TRANSPORT, STAY, FOOD, TICKET, SHOPPING, OTHER }

    public record Form(
            @NotBlank @Size(max=80) String title,
            @NotNull @Size(max=80) String origin,
            @NotBlank @Size(max=100) String destination,
            @NotNull LocalDate start, @NotNull LocalDate end,
            @NotNull @Size(max=200) String companions,
            @NotNull @Size(max=1000) String preferences,
            @NotNull @PositiveOrZero @Digits(integer=10, fraction=2) BigDecimal budget,
            @NotNull State status) {}

    public record Summary(String id, String title, String origin, String destination, LocalDate start,
                          LocalDate end, String companions, String preferences, BigDecimal budget,
                          State status, int revision, BigDecimal spent, int visited, int stops) {}

    public record Stop(@NotNull @Pattern(regexp="^$|^([01][0-9]|2[0-3]):[0-5][0-9]$") String time,
                       @NotBlank @Size(max=120) String place,
                       @Size(max=64) String destinationId, @NotNull @Size(max=1000) String notes,
                       @NotNull StopState status) {}

    public record DayPlan(@NotNull @Size(max=100) List<@NotNull @Valid Stop> stops) {}
    public record Visit(LocalDate day, String time, String place, String destinationId, String notes, StopState status) {}

    public record Charge(@NotNull LocalDate day, @NotNull Kind category,
                         @NotBlank @Size(max=120) String description,
                         @NotNull @Positive @Digits(integer=10, fraction=2) BigDecimal amount) {}

    public record Expense(String id, LocalDate day, Kind category, String description, BigDecimal amount) {}
    public record Photo(String id, LocalDate day) {}
    public record Detail(Summary trip, List<Visit> stops, List<Expense> expenses, List<Photo> photos) {}
}
