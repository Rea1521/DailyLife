package com.dailylife.common.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Local development only: writes emails to the log instead of sending them. */
public class LoggingMailService implements MailService {

    private static final Logger log = LoggerFactory.getLogger(LoggingMailService.class);

    @Override
    public void send(String to, String subject, String textBody) {
        log.info("[dev mail] subject='{}'", subject);
        log.debug("[dev mail] body:\n{}", textBody);
    }
}
