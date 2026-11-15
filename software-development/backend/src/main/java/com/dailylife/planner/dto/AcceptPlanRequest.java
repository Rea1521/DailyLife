package com.dailylife.planner.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record AcceptPlanRequest(
        @NotEmpty(message = "Choose at least one block.") @Size(max = 50, message = "At most 50 blocks.")
        @Valid List<Block> blocks) {

    public record Block(@NotNull UUID taskId, @NotNull OffsetDateTime startAt, @NotNull OffsetDateTime endAt) {
    }
}
