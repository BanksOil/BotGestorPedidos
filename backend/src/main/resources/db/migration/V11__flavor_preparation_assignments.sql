CREATE TABLE IF NOT EXISTS flavor_preparation_assignments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    flavor_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_flavor_preparation_assignments_flavor UNIQUE (flavor_id),
    CONSTRAINT fk_flavor_preparation_assignments_flavor
        FOREIGN KEY (flavor_id) REFERENCES flavors(id) ON DELETE CASCADE,
    CONSTRAINT fk_flavor_preparation_assignments_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
