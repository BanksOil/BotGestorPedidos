package com.pedidosagua.backend.conversation;

import java.util.List;

public record TelegramInlineKeyboard(
        List<List<TelegramInlineKeyboardButton>> rows
) {
}
