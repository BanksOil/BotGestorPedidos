package com.pedidosagua.backend.device;

import com.pedidosagua.backend.user.User;
import com.pedidosagua.backend.user.UserRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DeviceService {

    private final DeviceTokenRepository deviceTokenRepository;
    private final UserRepository userRepository;

    public DeviceToken register(Long userId, DeviceDtos.RegisterDeviceRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        DeviceToken deviceToken = deviceTokenRepository.findByToken(request.token())
                .orElse(DeviceToken.builder().token(request.token()).build());

        deviceToken.setUser(user);
        deviceToken.setPlatform(request.platform());
        deviceToken.setActive(true);
        return deviceTokenRepository.save(deviceToken);
    }

    public void unregister(DeviceDtos.UnregisterDeviceRequest request) {
        deviceTokenRepository.findByToken(request.token()).ifPresent(device -> {
            device.setActive(false);
            deviceTokenRepository.save(device);
        });
    }

    public List<DeviceToken> findActive() {
        return deviceTokenRepository.findByActiveTrue();
    }

    public List<DeviceToken> findActiveByUserId(Long userId) {
        if (userId == null) {
            return List.of();
        }
        return deviceTokenRepository.findByActiveTrueAndUser_Id(userId);
    }
}
