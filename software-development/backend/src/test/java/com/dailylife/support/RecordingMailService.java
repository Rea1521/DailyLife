package com.dailylife.support;

import com.dailylife.common.mail.MailService;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/** Captures outgoing email so tests can read reset links. */
public class RecordingMailService implements MailService {

    public record Sent(String to, String subject, String body) {
    }

    private final List<Sent> sent = new CopyOnWriteArrayList<>();

    private volatile boolean failNext;

    /** The next send throws, as if the mail provider were down. */
    public void failNext() {
        failNext = true;
    }

    @Override
    public void send(String to, String subject, String textBody) {
        if (failNext) {
            failNext = false;
            throw new IllegalStateException("Simulated mail outage");
        }
        sent.add(new Sent(to, subject, textBody));
    }

    public Optional<Sent> lastTo(String to) {
        for (int i = sent.size() - 1; i >= 0; i--) {
            if (sent.get(i).to().equalsIgnoreCase(to)) {
                return Optional.of(sent.get(i));
            }
        }
        return Optional.empty();
    }

    public long countTo(String to, String subjectPrefix) {
        return sent.stream().filter(s -> s.to().equalsIgnoreCase(to) && s.subject().startsWith(subjectPrefix)).count();
    }

    public long countTo(String to) {
        return sent.stream().filter(s -> s.to().equalsIgnoreCase(to)).count();
    }
}
