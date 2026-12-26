package com.travel.module.journal.dto;

import javax.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

/** 仅暴露日记内容和受控的照片 ID。账号信息来自登录主体。 */
public final class Journal {
    private Journal() {}

    public enum Category { WORK, LIFE, TRAVEL }

    public record Draft(
            @NotNull LocalDate day,
            @NotNull @Pattern(regexp = "([01][0-9]|2[0-3]):[0-5][0-9]") String time,
            @NotNull Category category,
            @NotNull @Size(max = 100) String title,
            @NotNull @Size(max = 10000) String content,
            @NotNull @Size(max = 4) List<@NotBlank String> photos,
            @PositiveOrZero int revision, @Size(max=36) String tripId) {}

    public record Filter(LocalDate month, LocalDate day, Category category,
                         @Size(max = 100) String keyword, @Min(0) @Max(100000) int page,
                         @Size(max=36) String tripId, Boolean unlinked) {}

    public record Marker(LocalDate day, Category category, int total) {}
    public record Entry(String id, LocalDate day, String time, Category category, String title,
                        String content, int revision, List<String> photos) {}
    public record Page(List<Entry> items, int total) {}
    // 将两张图片封装为单个参数，避免 MyBatis-Plus 把顶层 byte[] 按批量实体处理。
    public record Attachment(Image original, byte[] thumbnail) {}
    public record Image(String type, byte[] bytes) {}
}
