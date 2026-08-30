package com.pedidosagua.backend.conversation;

public record TelegramInlineKeyboardButton(
        String text,
        String callbackData,
        String style
) {
    public TelegramInlineKeyboardButton(String text, String callbackData) {
        this(text, callbackData, null);
    }
}
