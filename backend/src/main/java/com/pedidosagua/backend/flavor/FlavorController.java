package com.pedidosagua.backend.flavor;

import com.pedidosagua.backend.flavor.FlavorDtos.CreateFlavorRequest;
import com.pedidosagua.backend.flavor.FlavorDtos.UpdateFlavorRequest;
import com.pedidosagua.backend.flavor.FlavorDtos.UpdateFlavorStatusRequest;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/flavors")
@RequiredArgsConstructor
public class FlavorController {

    private final FlavorService flavorService;

    @GetMapping
    public List<Flavor> findAll(@RequestParam(defaultValue = "true") boolean includeInactive) {
        return flavorService.findAll(includeInactive);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')")
    public Flavor create(@Valid @RequestBody CreateFlavorRequest request) {
        return flavorService.create(request);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')")
    public Flavor update(@PathVariable Long id, @Valid @RequestBody UpdateFlavorRequest request) {
        return flavorService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')")
    public Flavor updateStatus(@PathVariable Long id, @RequestBody UpdateFlavorStatusRequest request) {
        return flavorService.updateStatus(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')")
    public void delete(@PathVariable Long id) {
        flavorService.delete(id);
    }
}
