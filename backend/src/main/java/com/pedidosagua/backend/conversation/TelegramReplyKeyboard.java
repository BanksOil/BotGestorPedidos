package com.pedidosagua.backend.conversation;

import java.util.List;

public record TelegramReplyKeyboard(
        List<List<TelegramReplyKeyboardButton>> rows,
        boolean resizeKeyboard,
        boolean oneTimeKeyboard,
        boolean persistent,
        String inputFieldPlaceholder
) {
}
