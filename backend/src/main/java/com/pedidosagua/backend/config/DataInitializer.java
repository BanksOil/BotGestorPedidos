package com.pedidosagua.backend.config;

import com.pedidosagua.backend.flavor.Flavor;
import com.pedidosagua.backend.flavor.FlavorRepository;
import com.pedidosagua.backend.messaging.MessagingConfigService;
import com.pedidosagua.backend.user.User;
import com.pedidosagua.backend.user.UserRole;
import com.pedidosagua.backend.user.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final FlavorRepository flavorRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;
    private final MessagingConfigService messagingConfigService;

    @Override
    public void run(String... args) {
        messagingConfigService.ensureDefaults();

        if (userRepository.findByEmail(appProperties.adminEmail()).isEmpty()) {
            userRepository.save(User.builder()
                    .name(appProperties.adminName())
                    .email(appProperties.adminEmail())
                    .passwordHash(passwordEncoder.encode(appProperties.adminPassword()))
                    .role(UserRole.ADMIN)
                    .active(true)
                    .build());
        }

        List<String> flavors = List.of("Jamaica", "Horchata", "Limón", "Tamarindo", "Mango", "Fresa");
        for (String flavorName : flavors) {
            if (flavorRepository.findByNameIgnoreCase(flavorName).isEmpty()) {
                flavorRepository.save(Flavor.builder()
                        .name(flavorName)
                        .price(BigDecimal.ZERO)
                        .active(true)
                        .build());
            }
        }
    }
}
