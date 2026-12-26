package com.travel.module.workspace.dto;

import java.time.LocalDate;

public record Task(String id, LocalDate day, String title, boolean done) {}
