package com.pedidosagua.backend.flavor;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FlavorService {

    private final FlavorRepository flavorRepository;

    public List<Flavor> findAll(boolean includeInactive) {
        return includeInactive ? flavorRepository.findAllByOrderByIdAsc() : flavorRepository.findByActiveTrueOrderByIdAsc();
    }

    public Flavor findById(Long id) {
        return flavorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Sabor no encontrado"));
    }

    public Flavor create(FlavorDtos.CreateFlavorRequest request) {
        flavorRepository.findByNameIgnoreCase(request.name().trim()).ifPresent(flavor -> {
            throw new IllegalArgumentException("Ya existe un sabor con ese nombre");
        });

        return flavorRepository.save(Flavor.builder()
                .name(request.name().trim())
                .price(request.price())
                .colorHex(normalizeColorHex(request.colorHex()))
                .seasonal(request.seasonal())
                .active(true)
                .build());
    }

    public Flavor update(Long id, FlavorDtos.UpdateFlavorRequest request) {
        Flavor flavor = findById(id);
        flavor.setName(request.name().trim());
        flavor.setPrice(request.price());
        flavor.setColorHex(normalizeColorHex(request.colorHex()));
        flavor.setSeasonal(request.seasonal());
        return flavorRepository.save(flavor);
    }

    public Flavor updateStatus(Long id, FlavorDtos.UpdateFlavorStatusRequest request) {
        Flavor flavor = findById(id);
        flavor.setActive(request.active());
        return flavorRepository.save(flavor);
    }

    public void delete(Long id) {
        Flavor flavor = findById(id);
        flavorRepository.delete(flavor);
    }

    private String normalizeColorHex(String colorHex) {
        return colorHex == null ? null : colorHex.trim().toUpperCase();
    }
}
