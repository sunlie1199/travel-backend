package com.travel.module.workspace.controller;

import com.travel.common.result.R;
import com.travel.module.auth.security.TravelPrincipal;
import com.travel.module.workspace.dto.Task;
import com.travel.module.workspace.dto.TaskRequest;
import com.travel.module.workspace.service.TaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/workspace/tasks")
@RequiredArgsConstructor
public class TaskController {
    private final TaskService service;

    @GetMapping
    public R<List<Task>> list(@AuthenticationPrincipal TravelPrincipal user,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate day) {
        return R.ok(service.list(user.accountId(), day));
    }

    @PostMapping
    public R<Task> create(@AuthenticationPrincipal TravelPrincipal user, @Valid @RequestBody TaskRequest body) {
        return R.ok(service.create(user.accountId(), body));
    }

    @PutMapping("/{id}")
    public R<Task> update(@AuthenticationPrincipal TravelPrincipal user, @PathVariable String id,
                          @Valid @RequestBody TaskRequest body) {
        return R.ok(service.update(user.accountId(), id, body));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@AuthenticationPrincipal TravelPrincipal user, @PathVariable String id) {
        service.delete(user.accountId(), id);
        return R.ok();
    }
}
