package com.dailylife.support;

import com.dailylife.common.mail.MailService;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration
public class TestMailConfig {

    @Bean
    @Primary
    RecordingMailService recordingMailService() {
        return new RecordingMailService();
    }
}
