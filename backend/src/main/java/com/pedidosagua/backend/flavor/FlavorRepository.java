package com.pedidosagua.backend.flavor;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FlavorRepository extends JpaRepository<Flavor, Long> {
    List<Flavor> findAllByOrderByIdAsc();
    List<Flavor> findByActiveTrueOrderByIdAsc();
    Optional<Flavor> findByNameIgnoreCase(String name);
}

