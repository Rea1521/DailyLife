package com.dailylife.tasks.dto;

/** The completed (or skipped) task plus the next occurrence created for a recurring series, if any. */
public record CompleteTaskResponse(TaskResponse task, TaskResponse nextOccurrence) {
}
