package com.afrotherapy.notification;

public class UnconfiguredMailGateway implements MailGateway {

    @Override
    public boolean enabled() {
        return false;
    }

    @Override
    public void send(String to, String subject, String text) {
        throw new IllegalStateException("Email delivery is not configured");
    }
}
