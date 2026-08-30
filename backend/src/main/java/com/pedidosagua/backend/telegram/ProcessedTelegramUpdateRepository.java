package com.pedidosagua.backend.telegram;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedTelegramUpdateRepository extends JpaRepository<ProcessedTelegramUpdate, Long> {
    boolean existsByTelegramUpdateId(Long telegramUpdateId);
}
