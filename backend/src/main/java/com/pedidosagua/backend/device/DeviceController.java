package com.pedidosagua.backend.device;

import com.pedidosagua.backend.user.User;
import com.pedidosagua.backend.user.UserRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/devices")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService deviceService;
    private final UserRepository userRepository;

    @PostMapping("/register")
    public DeviceToken register(
            Authentication authentication,
            @Valid @RequestBody DeviceDtos.RegisterDeviceRequest request
    ) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        return deviceService.register(user.getId(), request);
    }

    @PostMapping("/unregister")
    public void unregister(@Valid @RequestBody DeviceDtos.UnregisterDeviceRequest request) {
        deviceService.unregister(request);
    }
}

