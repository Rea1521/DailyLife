package com.dailylife.goals.dto;

import java.time.Instant;
import java.util.UUID;

public record MilestoneResponse(UUID id, String title, boolean done, Instant doneAt) {
}
