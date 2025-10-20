package com.most.modlitwa_wstawiennicza.intencje.service;

import jakarta.annotation.PostConstruct;
import jakarta.mail.*;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.most.modlitwa_wstawiennicza.intencje.model.Intention;
import com.most.modlitwa_wstawiennicza.intencje.repository.IntentionRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.time.OffsetDateTime;
import java.util.*;

@Service
public class IntentionService {

    private final IntentionRepository intentionRepository;

    // preferuje zmienną środowiskową GMAIL_USERNAME, w przeciwnym razie użyje właściwości gmail.username
    @Value("#{systemEnvironment['GMAIL_USERNAME']}")
    private String gmailUsername;

    @Value("#{systemEnvironment['GMAIL_PASSWORD']}")
    private String gmailPassword;

    @PostConstruct
    private void validateEnv() {
        if (gmailUsername == null || gmailUsername.isBlank()) {
            throw new IllegalStateException("Brakuje zmiennej środowiskowej GMAIL_USERNAME");
        }
        if (gmailPassword == null || gmailPassword.isBlank()) {
            throw new IllegalStateException("Brakuje zmiennej środowiskowej GMAIL_PASSWORD");
        }
    }

    public IntentionService(IntentionRepository intentionRepository) {
        this.intentionRepository = intentionRepository;
    }

    @Transactional
    public Intention addIntention(String content, String sender, OffsetDateTime receivedAt) {
        Intention intention = new Intention();
        intention.setContent(content);
        intention.setSenderName(sender);
        intention.setReceivedAt(receivedAt);
        return intentionRepository.save(intention);
    }

    /**
     * Ręczne dodanie nowej intencji (np. z panelu admina)
     */
    @Transactional
    public Intention addIntention(String content, String sender) {
        return addIntention(content, sender, OffsetDateTime.now());
    }

    /**
     * Pobranie wszystkich intencji (np. do wyświetlenia w panelu)
     */
    public List<Intention> getAllIntentionsBetweenDates(OffsetDateTime start, OffsetDateTime end) {
        return intentionRepository.findAllByReceivedAtBetween(start, end);
    }

    /**
     * Pobranie tylko nieprzydzielonych intencji
     */
    public List<Intention> getUnassignedIntentions() {
        return intentionRepository.findAllNotInSentBatches();
    }

    /**
     * Usunięcie intencji
     */
    @Transactional
    public void deleteIntention(UUID id) {
        intentionRepository.deleteById(id);
    }


    public static String hashMimeMessage(MimeMessage message) {
        try {
            String sender = message.getFrom() != null && message.getFrom().length > 0
                    ? message.getFrom()[0].toString()
                    : "";
            String subject = message.getSubject() != null ? message.getSubject() : "";
            String content = extractText(message);

            String date = "";
            if (message.getReceivedDate() != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                date = sdf.format(message.getReceivedDate());
            }

            String combined = sender + "|" + subject + "|" + content + "|" + date;

            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(combined.getBytes(StandardCharsets.UTF_8));

            // Konwersja do hex
            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();

        } catch (NoSuchAlgorithmException | MessagingException | java.io.IOException e) {
            throw new RuntimeException("Błąd podczas generowania hash dla wiadomości", e);
        }
    }

    /**
     * Pobranie wiadomości z Gmaila (IMAP)
     * Wymaga włączenia IMAP i utworzenia hasła aplikacji na koncie Gmail.
     */
    @Transactional
    public int importIntentionsFromGmail() {
        List<Intention> toSave = new ArrayList<>();
        Store store = null;
        Folder inbox = null;
        Folder processed = null;

        try {
            Properties props = new Properties();
            props.put("mail.store.protocol", "imaps");
            Session session = Session.getDefaultInstance(props, null);
            store = session.getStore("imaps");

            store.connect("imap.gmail.com", gmailUsername, gmailPassword);
            inbox = store.getFolder("INBOX");
            processed = store.getFolder("stored_sheet");
            inbox.open(Folder.READ_WRITE);
            processed.open(Folder.READ_WRITE);

            // pobierz istniejące hashe, aby uniknąć duplikatów
            Set<String> existingHashes = intentionRepository.findAllHashes();

            Message[] messages = inbox.getMessages();
            List<Message> toMark = new ArrayList<>();

            for (Message msg : messages) {
                if (!(msg instanceof MimeMessage)) continue;
                MimeMessage mm = (MimeMessage) msg;

                String hash = hashMimeMessage(mm);
                if (hash != null && existingHashes.contains(hash)) {
                    // już w bazie — pomiń
                    continue;
                }

                String text = extractText(mm);
                String sender = extractSender(text);
                String content = extractContent(text);

                Intention intention = Intention.builder()
                        .content(content != null ? content : "(brak treści)")
                        .senderName(sender)
                        .hash(hash)
                        .build();

                toSave.add(intention);
                toMark.add(msg);
                if (hash != null) existingHashes.add(hash); // unikaj duplikatów w tej samej sesji
            }

            if (!toSave.isEmpty()) {
                intentionRepository.saveAll(toSave);
                // przenieś do folderu "Processed" i oznacz jako przeczytane
                for (Message msg : toMark) {
                    // przenieś do folderu "Processed"
                    if (!processed.exists()) processed.create(Folder.HOLDS_MESSAGES);
                    inbox.copyMessages(new Message[]{msg}, processed);
                }
                for (Message msg : toMark) {
                    // usuń z INBOX
                    inbox.setFlags(new Message[]{msg}, new Flags(Flags.Flag.DELETED), true);
                }
            }
            return toSave.size();
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        } finally {
            try {
                if (inbox != null && inbox.isOpen()) inbox.close(false);
            } catch (MessagingException ignored) {}
            try {
                if (processed != null && processed.isOpen()) processed.close(false);
            } catch (MessagingException ignored) {}
            try {
                if (store != null && store.isConnected()) store.close();
            } catch (MessagingException ignored) {}
        }
    }

    private static String extractText(Message message) throws java.io.IOException, MessagingException {
        if (message.isMimeType("text/plain")) {
            return message.getContent().toString();
        } else if (message.isMimeType("multipart/*")) {
            Multipart multipart = (Multipart) message.getContent();
            for (int i = 0; i < multipart.getCount(); i++) {
                BodyPart bodyPart = multipart.getBodyPart(i);
                if (bodyPart.isMimeType("text/plain")) {
                    return bodyPart.getContent().toString();
                }
            }
        }
        return null;
    }
    
    private String extractSender(String message) {
        // Placeholder for subject extraction logic if needed in the future
        return message;
    }

    private String extractContent(String message) {
        // Placeholder for body extraction logic if needed in the future
        return message;
    }

    public static OffsetDateTime parseDateTime(String end) {
        return OffsetDateTime.parse(end);
    }
}