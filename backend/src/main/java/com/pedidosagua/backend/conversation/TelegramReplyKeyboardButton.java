package com.pedidosagua.backend.conversation;

public record TelegramReplyKeyboardButton(
        String text,
        boolean requestLocation
) {
    public TelegramReplyKeyboardButton(String text) {
        this(text, false);
    }
}
