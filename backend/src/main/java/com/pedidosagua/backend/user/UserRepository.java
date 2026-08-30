package com.pedidosagua.backend.user;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Optional<User> findByEmailIgnoreCase(String email);
    List<User> findAllByOrderByNameAscEmailAsc();
    List<User> findByActiveTrueAndRoleInOrderByNameAscEmailAsc(List<UserRole> roles);
}
