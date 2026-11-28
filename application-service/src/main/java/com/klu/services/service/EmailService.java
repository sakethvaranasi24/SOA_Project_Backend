package com.klu.services.service;

import com.klu.services.dto.CandidateDTO;
import com.klu.services.dto.JobDTO;
import com.klu.services.model.Application;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);
    private static final DateTimeFormatter APPLICATION_DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final JavaMailSender mailSender;
    private final String senderAddress;

    public EmailService(
            JavaMailSender mailSender,
            @Value("${spring.mail.username:}") String senderAddress) {
        this.mailSender = mailSender;
        this.senderAddress = senderAddress;
    }

    public void sendApplicationConfirmation(
            Application application,
            CandidateDTO candidate,
            JobDTO job,
            LocalDateTime applicationDate) {
        if (candidate == null || job == null
                || !StringUtils.hasText(job.getRole())
                || !StringUtils.hasText(job.getCompanyName())) {
            logger.warn("Application {} was saved, but required candidate or job details are missing; confirmation email was not sent",
                    application.getApplicationId());
            return;
        }
        if (!StringUtils.hasText(candidate.getEmail())) {
            logger.warn("Application {} was saved, but the candidate has no registered email address",
                    application.getApplicationId());
            return;
        }
        if (!StringUtils.hasText(senderAddress)) {
            logger.error("Application {} was saved, but confirmation email could not be sent: MAIL_USERNAME is not configured",
                    application.getApplicationId());
            return;
        }

        String candidateName = StringUtils.hasText(candidate.getUsername())
                ? candidate.getUsername()
                : "Candidate";
        String jobTitle = job.getRole();
        String formattedApplicationDate = applicationDate.format(APPLICATION_DATE_FORMAT);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(senderAddress);
        message.setTo(candidate.getEmail());
        message.setSubject("Application Submitted Successfully – " + jobTitle);
        message.setText(
                "Dear " + candidateName + ",\n\n"
                        + "Thank you for applying through TalentSync.\n\n"
                        + "Your application has been successfully submitted.\n\n"
                        + "Application Details:\n\n"
                        + "Application ID: " + application.getApplicationId() + "\n"
                        + "Job Title: " + jobTitle + "\n"
                        + "Company: " + job.getCompanyName() + "\n"
                        + "Application Date: " + formattedApplicationDate + "\n"
                        + "Application Status: " + application.getStatus() + "\n\n"
                        + "Our recruitment team will review your application and contact you regarding further updates.\n\n"
                        + "Thank you for choosing TalentSync!\n\n"
                        + "Best Regards,\n"
                        + "TalentSync Recruitment Team");

        try {
            mailSender.send(message);
        } catch (MailException exception) {
            logger.error("Confirmation email delivery failed for saved application {}",
                    application.getApplicationId(), exception);
        }
    }
}
