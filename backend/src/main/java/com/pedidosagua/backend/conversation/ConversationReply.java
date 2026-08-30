package com.pedidosagua.backend.conversation;

public record ConversationReply(
        String text,
        boolean sendTelegramIntroSticker,
        TelegramInlineKeyboard telegramInlineKeyboard,
        TelegramReplyKeyboard telegramReplyKeyboard,
        boolean replaceTelegramMessage
) {
    public static ConversationReply text(String value) {
        return new ConversationReply(value, false, null, null, false);
    }

    public static ConversationReply intro(String value, boolean sendTelegramIntroSticker) {
        return new ConversationReply(value, sendTelegramIntroSticker, null, null, false);
    }

    public static ConversationReply telegramKeyboard(String value, TelegramInlineKeyboard keyboard, boolean replaceTelegramMessage) {
        return new ConversationReply(value, false, keyboard, null, replaceTelegramMessage);
    }

    public static ConversationReply telegramReplyKeyboard(String value, TelegramReplyKeyboard keyboard) {
        return new ConversationReply(value, false, null, keyboard, false);
    }
}
