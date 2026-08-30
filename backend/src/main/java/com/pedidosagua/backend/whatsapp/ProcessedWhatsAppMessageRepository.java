package com.pedidosagua.backend.whatsapp;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedWhatsAppMessageRepository extends JpaRepository<ProcessedWhatsAppMessage, Long> {
    boolean existsByWhatsappMessageId(String whatsappMessageId);
}

