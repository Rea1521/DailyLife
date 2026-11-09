package com.dailylife.calendar;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** FR-CAL-06: many-to-many link between tasks and events, owned by the calendar module. */
@Entity
@Table(name = "task_event_link")
class TaskEventLink {

    @Embeddable
    static class Key implements Serializable {

        @Column(name = "task_id", nullable = false)
        private UUID taskId;

        @Column(name = "event_id", nullable = false)
        private UUID eventId;

        protected Key() {
        }

        Key(UUID taskId, UUID eventId) {
            this.taskId = taskId;
            this.eventId = eventId;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Key k && Objects.equals(taskId, k.taskId) && Objects.equals(eventId, k.eventId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(taskId, eventId);
        }
    }

    @EmbeddedId
    private Key key;

    protected TaskEventLink() {
    }

    TaskEventLink(UUID taskId, UUID eventId) {
        this.key = new Key(taskId, eventId);
    }

    UUID taskId() { return key.taskId; }
    UUID eventId() { return key.eventId; }
}
