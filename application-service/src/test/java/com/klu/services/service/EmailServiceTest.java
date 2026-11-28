package com.klu.services.service;

import com.klu.services.dto.CandidateDTO;
import com.klu.services.dto.JobDTO;
import com.klu.services.model.Application;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSender;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.LocalDateTime;

import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EmailServiceTest {

    @Test
    void sendApplicationConfirmationIncludesApplicationAndJobDetails() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        EmailService emailService = new EmailService(mailSender, "talentsync@example.com");
        Application application = new Application(42L, 10L, 100L, "resume.pdf", "APPLIED");
        CandidateDTO candidate = new CandidateDTO(100L, "candidate", "candidate@example.com", "ROLE_CANDIDATE");
        JobDTO job = new JobDTO(10L, "Acme", "Software Engineer", "Remote", "Role details", "OPEN");

        emailService.sendApplicationConfirmation(application, candidate, job, LocalDateTime.of(2026, 11, 28, 12, 0));

        ArgumentCaptor<SimpleMailMessage> messageCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify((MailSender) mailSender).send(messageCaptor.capture());
        SimpleMailMessage sentMessage = messageCaptor.getValue();
        assertTrue(sentMessage.getSubject().contains("Software Engineer"));
        assertTrue(sentMessage.getText().contains("Application ID: 42"));
        assertTrue(sentMessage.getText().contains("Company: Acme"));
        assertTrue(sentMessage.getText().contains("Application Status: APPLIED"));
    }

    @Test
    void sendApplicationConfirmationDoesNotPropagateSmtpFailure() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        doThrow(new MailSendException("SMTP unavailable"))
                .when((MailSender) mailSender).send(any(SimpleMailMessage.class));
        EmailService emailService = new EmailService(mailSender, "talentsync@example.com");
        Application application = new Application(42L, 10L, 100L, "resume.pdf", "APPLIED");
        CandidateDTO candidate = new CandidateDTO(100L, "candidate", "candidate@example.com", "ROLE_CANDIDATE");
        JobDTO job = new JobDTO(10L, "Acme", "Software Engineer", "Remote", "Role details", "OPEN");

        emailService.sendApplicationConfirmation(application, candidate, job, LocalDateTime.of(2026, 11, 28, 12, 0));

        verify((MailSender) mailSender).send(any(SimpleMailMessage.class));
    }
}
