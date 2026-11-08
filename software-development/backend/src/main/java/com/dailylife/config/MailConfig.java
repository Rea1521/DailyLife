package com.dailylife.config;

import com.dailylife.common.mail.LoggingMailService;
import com.dailylife.common.mail.MailService;
import com.dailylife.common.mail.SmtpMailService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;

@Configuration
public class MailConfig {

    @Bean
    @ConditionalOnExpression("'${spring.mail.host:}' != ''")
    MailService smtpMailService(JavaMailSender sender, AppProperties props) {
        return new SmtpMailService(sender, props.mailFrom());
    }

    @Bean
    @ConditionalOnMissingBean(MailService.class)
    MailService loggingMailService() {
        return new LoggingMailService();
    }
}
