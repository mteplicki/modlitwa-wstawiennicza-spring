package com.most.modlitwa_wstawiennicza.intencje.service;

import com.most.modlitwa_wstawiennicza.intencje.model.Assignment;
import com.most.modlitwa_wstawiennicza.intencje.model.EmailLog;
import com.most.modlitwa_wstawiennicza.intencje.model.Intention;
import com.most.modlitwa_wstawiennicza.intencje.model.Participant;
import com.most.modlitwa_wstawiennicza.intencje.repository.EmailLogRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.retry.RetryCallback;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import jakarta.mail.internet.MimeMessage;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
public class MailSenderService {

    private final JavaMailSender mailSender;
    private final RetryTemplate retryTemplate;
    private final EmailLogRepository emailLogRepository;
    private final SpringTemplateEngine templateEngine;
    private final int maxAttempts;

    public MailSenderService(JavaMailSender mailSender,
                             RetryTemplate retryTemplate,
                             EmailLogRepository emailLogRepository,
                             SpringTemplateEngine templateEngine,
                             @Value("${mail.retry.maxAttempts:3}") int maxAttempts) {
        this.mailSender = mailSender;
        this.retryTemplate = retryTemplate;
        this.emailLogRepository = emailLogRepository;
        this.templateEngine = templateEngine;
        this.maxAttempts = maxAttempts;
    }

    @Async("mailTaskExecutor")
    public CompletableFuture<Boolean> sendAssignmentEmail(Assignment assignment, String emailContent) {
        Participant participant = assignment.getParticipant();
        Intention intention = assignment.getIntention();

        String to = participant != null ? participant.getEmail() : null;
        String name = participant != null ? participant.getName() : "(brak uczestnika)";
        String subject = "Nowa intencja modlitewna";

        // przygotuj tekst zastępując placeholder {{imie}} wartością name
        String replacedText = emailContent == null ? "" : emailContent.replace("{{imie}}", name);

        // wykonaj z retryTemplate; używamy MailException jako typu wyjątkka obsługiwanego przez RetryTemplate
        Boolean result = retryTemplate.execute((RetryCallback<Boolean, MailException>) context -> {
            int attempt = context.getRetryCount() + 1;
            try {
                // przygotuj HTML przez Thymeleaf
                Context ctx = new Context();
                ctx.setVariable("participantName", name);
                ctx.setVariable("text", replacedText);
                ctx.setVariable("notTable", false); // dla przypisań - pokazujemy tabelę; zmień jeśli potrzebne
                ctx.setVariable("intentionContent", OptionalOfIntention(intention));
                ctx.setVariable("intentions", List.of(OptionalOfIntention(intention)));
                ctx.setVariable("names", List.of(name));

                String html = templateEngine.process("mail/assignment", ctx);

                MimeMessage mime = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(mime, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, "UTF-8");
                helper.setTo(to);
                helper.setSubject(subject);
                helper.setText(html, true); // true = HTML

                mailSender.send(mime);

                EmailLog log = EmailLog.builder()
                        .toAddress(to)
                        .subject(subject)
                        .body(html)
                        .sentAt(OffsetDateTime.now())
                        .success(true)
                        .attempts(attempt)
                        .assignmentId(assignment.getId())
                        .build();
                emailLogRepository.save(log);
                return true;
            } catch (MailException ex) {
                if (attempt >= maxAttempts) {
                    EmailLog log = EmailLog.builder()
                            .toAddress(to)
                            .subject(subject)
                            .body(replacedText)
                            .sentAt(OffsetDateTime.now())
                            .success(false)
                            .errorMessage(ex.getMessage())
                            .attempts(attempt)
                            .assignmentId(assignment.getId())
                            .build();
                    emailLogRepository.save(log);
                }
                throw ex;
            } catch (Exception ex) {
                // opakuj checked exceptions (np. MessagingException) w MailSendException, aby RetryTemplate mógł je obsłużyć
                MailSendException mse = new MailSendException("Błąd podczas przygotowania/wysyłki maila", ex);
                if (attempt >= maxAttempts) {
                    EmailLog log = EmailLog.builder()
                            .toAddress(to)
                            .subject(subject)
                            .body(replacedText)
                            .sentAt(OffsetDateTime.now())
                            .success(false)
                            .errorMessage(ex.getMessage())
                            .attempts(attempt)
                            .assignmentId(assignment.getId())
                            .build();
                    emailLogRepository.save(log);
                }
                throw mse;
            }
        });

        return CompletableFuture.completedFuture(Boolean.TRUE.equals(result));
    }

    private String OptionalOfIntention(Intention i) {
        if (i == null) return "(brak intencji)";
        String content = i.getContent();
        if (content != null && !content.isBlank()) return content;
        return i.getSubject() != null ? i.getSubject() : "(brak treści)";
    }
}