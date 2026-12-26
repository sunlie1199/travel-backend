package com.travel.module.trip.controller;

import com.travel.common.result.R;
import com.travel.module.auth.security.TravelPrincipal;
import com.travel.module.trip.dto.Trip.*;
import com.travel.module.trip.service.TripService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/workspace/trips")
@RequiredArgsConstructor
public class TripController {
    private final TripService service;

    @GetMapping
    public R<List<Summary>> list(@AuthenticationPrincipal TravelPrincipal user) {
        return R.ok(service.list(user.accountId()));
    }

    @PostMapping
    public R<String> create(@AuthenticationPrincipal TravelPrincipal user, @Valid @RequestBody Form form) {
        return R.ok(service.create(user.accountId(), form));
    }

    @GetMapping("/{id}")
    public R<Detail> detail(@AuthenticationPrincipal TravelPrincipal user, @PathVariable String id) {
        return R.ok(service.detail(user.accountId(), id));
    }

    @PutMapping("/{id}")
    public R<Void> update(@AuthenticationPrincipal TravelPrincipal user, @PathVariable String id,
                          @RequestParam int revision, @Valid @RequestBody Form form) {
        service.update(user.accountId(), id, revision, form);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@AuthenticationPrincipal TravelPrincipal user, @PathVariable String id, @RequestParam int revision) {
        service.delete(user.accountId(), id, revision);
        return R.ok();
    }

    @PutMapping("/{id}/days/{day}")
    public R<Void> plan(@AuthenticationPrincipal TravelPrincipal user, @PathVariable String id, @RequestParam int revision,
                        @PathVariable @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate day,
                        @Valid @RequestBody DayPlan plan) {
        service.plan(user.accountId(), id, revision, day, plan);
        return R.ok();
    }

    @PostMapping("/{id}/expenses")
    public R<Void> add(@AuthenticationPrincipal TravelPrincipal user, @PathVariable String id,
                       @RequestParam int revision, @Valid @RequestBody Charge charge) {
        service.charge(user.accountId(), id, revision, null, charge);
        return R.ok();
    }

    @PutMapping("/{id}/expenses/{expense}")
    public R<Void> edit(@AuthenticationPrincipal TravelPrincipal user, @PathVariable String id,
                        @PathVariable String expense, @RequestParam int revision, @Valid @RequestBody Charge charge) {
        service.charge(user.accountId(), id, revision, expense, charge);
        return R.ok();
    }

    @DeleteMapping("/{id}/expenses/{expense}")
    public R<Void> deleteExpense(@AuthenticationPrincipal TravelPrincipal user, @PathVariable String id,
                                 @PathVariable String expense, @RequestParam int revision) {
        service.deleteExpense(user.accountId(), id, revision, expense);
        return R.ok();
    }

    @PostMapping("/{id}/journals/{entry}")
    public R<Void> link(@AuthenticationPrincipal TravelPrincipal user, @PathVariable String id, @PathVariable String entry) {
        service.link(user.accountId(), id, entry);
        return R.ok();
    }

    @DeleteMapping("/{id}/journals/{entry}")
    public R<Void> unlink(@AuthenticationPrincipal TravelPrincipal user, @PathVariable String id, @PathVariable String entry) {
        service.unlink(user.accountId(), id, entry);
        return R.ok();
    }
}
