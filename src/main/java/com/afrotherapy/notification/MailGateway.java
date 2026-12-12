package com.afrotherapy.notification;

/**
 * Sends XFRORAVE mail.
 * Xfrizon's public support contact endpoint was reviewed and is not used here.
 * It delivers Xfrizon support messages and is not an audience or enquiry service.
 */
public interface MailGateway {

    boolean enabled();

    void send(String to, String subject, String text);
}
