package com.dailylife.common.mail;

/** Outbound email. Implementations: SMTP (Brevo in production) or log-only for local development. */
public interface MailService {

    void send(String to, String subject, String textBody);
}
