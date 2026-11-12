package com.dailylife.account;

import com.dailylife.calendar.EventService;
import com.dailylife.notes.NoteService;
import com.dailylife.notifications.ReminderService;
import com.dailylife.tasks.TaskService;
import com.dailylife.user.UserService;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-AUTH-09 data export and FR-AUTH-10 account deletion. Owns no tables; uses the other modules' services. */
@Service
public class AccountService {

    public static final int EXPORT_FORMAT_VERSION = 1;

    private final UserService users;
    private final TaskService tasks;
    private final EventService events;
    private final NoteService notes;
    private final ReminderService reminders;
    private final Clock clock;

    public AccountService(UserService users, TaskService tasks, EventService events, NoteService notes,
                          ReminderService reminders, Clock clock) {
        this.users = users;
        this.tasks = tasks;
        this.events = events;
        this.notes = notes;
        this.reminders = reminders;
        this.clock = clock;
    }

    /** Everything the user owns, as one JSON document (passwords and tokens are never included). */
    @Transactional(readOnly = true)
    public Map<String, Object> export(UUID userId) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("format", "dailylife-export");
        out.put("version", EXPORT_FORMAT_VERSION);
        out.put("exportedAt", clock.instant());
        out.put("profile", users.getProfile(userId));
        out.put("settings", users.getSettings(userId));
        out.putAll(tasks.exportAll(userId));
        out.put("events", events.exportAll(userId));
        out.put("notes", notes.exportAll(userId));
        out.put("reminders", reminders.exportAll(userId));
        return out;
    }

    /** SADS 8.4 step 1: soft delete; the restore email and session revocation follow from the event. */
    public void requestDeletion(UUID userId, String password) {
        users.requestDeletion(userId, password);
    }
}
