package com.pedidosagua.backend.messaging;

import com.pedidosagua.backend.conversation.MessagingChannel;
import com.pedidosagua.backend.messaging.MessagingConfigDtos.MessagingConfigResponse;
import com.pedidosagua.backend.messaging.MessagingConfigDtos.UpdateMessagingConfigRequest;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/messaging-configs")
@RequiredArgsConstructor
public class MessagingConfigController {

    private final MessagingConfigService messagingConfigService;

    @GetMapping
    public List<MessagingConfigResponse> findAll() {
        return messagingConfigService.findAll();
    }

    @GetMapping("/{channel}")
    public MessagingConfigResponse findByChannel(@PathVariable MessagingChannel channel) {
        return messagingConfigService.findByChannel(channel);
    }

    @PutMapping("/{channel}")
    public MessagingConfigResponse update(
            @PathVariable MessagingChannel channel,
            @RequestBody UpdateMessagingConfigRequest request
    ) {
        return messagingConfigService.update(channel, request);
    }
}
