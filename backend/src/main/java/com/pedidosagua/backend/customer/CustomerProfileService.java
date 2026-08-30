package com.pedidosagua.backend.customer;

import com.pedidosagua.backend.conversation.MessagingChannel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomerProfileService {

    private final CustomerProfileRepository customerProfileRepository;

    public CustomerProfile resolveProfile(
            MessagingChannel channel,
            String channelUserId,
            String channelContact,
            String customerName
    ) {
        MessagingChannel resolvedChannel = channel == null ? MessagingChannel.WHATSAPP : channel;
        String resolvedUserId = channelUserId == null ? "" : channelUserId.trim();
        if (resolvedUserId.isBlank()) {
            throw new IllegalArgumentException("No fue posible identificar al cliente del canal");
        }

        CustomerProfile profile = customerProfileRepository.findByChannelAndChannelUserId(resolvedChannel, resolvedUserId)
                .orElse(CustomerProfile.builder()
                        .channel(resolvedChannel)
                        .channelUserId(resolvedUserId)
                        .build());

        String normalizedContact = normalize(channelContact);
        if (normalizedContact != null) {
            profile.setChannelContact(normalizedContact);
        }

        String normalizedName = normalize(customerName);
        if (normalizedName != null) {
            profile.setCustomerName(normalizedName);
        }

        return customerProfileRepository.save(profile);
    }

    public boolean hasPreferentialPricing(MessagingChannel channel, String channelUserId) {
        MessagingChannel resolvedChannel = channel == null ? MessagingChannel.WHATSAPP : channel;
        String resolvedUserId = channelUserId == null ? "" : channelUserId.trim();
        if (resolvedUserId.isBlank()) {
            return false;
        }

        return customerProfileRepository.findByChannelAndChannelUserId(resolvedChannel, resolvedUserId)
                .map(CustomerProfile::isPreferentialPricing)
                .orElse(false);
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isBlank() ? null : trimmed;
    }
}
