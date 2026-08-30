package com.pedidosagua.backend.order;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FlavorPreparationAssignmentRepository extends JpaRepository<FlavorPreparationAssignment, Long> {
    Optional<FlavorPreparationAssignment> findByFlavor_Id(Long flavorId);
}
