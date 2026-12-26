package com.travel.module.workspace.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.time.LocalDate;

public record TaskRequest(@NotNull LocalDate day,
                          @NotBlank @Size(max = 120) String title,
                          @NotNull Boolean done) {}
