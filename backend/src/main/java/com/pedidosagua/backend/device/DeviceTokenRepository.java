package com.pedidosagua.backend.device;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeviceTokenRepository extends JpaRepository<DeviceToken, Long> {
    Optional<DeviceToken> findByToken(String token);
    List<DeviceToken> findByActiveTrue();
    List<DeviceToken> findByActiveTrueAndUser_Id(Long userId);
}
