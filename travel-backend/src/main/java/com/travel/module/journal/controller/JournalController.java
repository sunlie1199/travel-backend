package com.travel.module.journal.controller;

import com.travel.common.result.R;
import com.travel.module.auth.security.TravelPrincipal;
import com.travel.module.journal.dto.Journal.*;
import com.travel.module.journal.service.JournalService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/workspace/journal")
@RequiredArgsConstructor
public class JournalController {
    private final JournalService service;

    @GetMapping("/calendar")
    public R<List<Marker>> calendar(@AuthenticationPrincipal TravelPrincipal user,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate month) {
        return R.ok(service.calendar(user.accountId(), month));
    }

    // 私人关键词放在请求体中，避免出现在 URL 和代理访问日志里。
    @PostMapping("/search")
    public R<Page> search(@AuthenticationPrincipal TravelPrincipal user, @Valid @RequestBody Filter filter) {
        return R.ok(service.search(user.accountId(), filter));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<String> create(@AuthenticationPrincipal TravelPrincipal user,
            @Valid @RequestPart("draft") Draft draft,
            @RequestPart(value = "files", required = false) List<MultipartFile> files) {
        return R.ok(service.save(user.accountId(), null, draft, files == null ? List.of() : files));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<String> update(@AuthenticationPrincipal TravelPrincipal user, @PathVariable String id,
            @Valid @RequestPart("draft") Draft draft,
            @RequestPart(value = "files", required = false) List<MultipartFile> files) {
        return R.ok(service.save(user.accountId(), id, draft, files == null ? List.of() : files));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@AuthenticationPrincipal TravelPrincipal user, @PathVariable String id,
                          @RequestParam int revision) {
        service.delete(user.accountId(), id, revision);
        return R.ok();
    }

    @GetMapping("/photos/{photo}")
    public ResponseEntity<byte[]> photo(@AuthenticationPrincipal TravelPrincipal user, @PathVariable String photo,
                                        @RequestParam(defaultValue = "false") boolean small) {
        Image image = service.image(user.accountId(), photo, small);
        if (image == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(image.type())).body(image.bytes());
    }
}
