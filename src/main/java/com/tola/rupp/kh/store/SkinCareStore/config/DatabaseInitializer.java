package com.tola.rupp.kh.store.SkinCareStore.config;

import jakarta.annotation.Nonnull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DatabaseInitializer implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(@Nonnull String... args) {
        log.info("Checking database constraints for tbl_users...");
        try {
            jdbcTemplate.execute("ALTER TABLE tbl_users ALTER COLUMN phone_number DROP NOT NULL");
            jdbcTemplate.execute("ALTER TABLE tbl_users ALTER COLUMN password DROP NOT NULL");
            jdbcTemplate.execute("ALTER TABLE tbl_users ALTER COLUMN last_name DROP NOT NULL");
            jdbcTemplate.execute("ALTER TABLE tbl_users ALTER COLUMN gender DROP NOT NULL");
            jdbcTemplate.execute("ALTER TABLE tbl_users ADD COLUMN IF NOT EXISTS ip_address VARCHAR(100)");
            jdbcTemplate.execute("ALTER TABLE tbl_users ADD COLUMN IF NOT EXISTS device_name VARCHAR(255)");
            jdbcTemplate.execute("ALTER TABLE tbl_address ADD COLUMN IF NOT EXISTS recipient_name VARCHAR(100)");
            jdbcTemplate.execute("ALTER TABLE tbl_address ADD COLUMN IF NOT EXISTS phone_number VARCHAR(50)");
            jdbcTemplate.execute("ALTER TABLE tbl_address ADD COLUMN IF NOT EXISTS is_default BOOLEAN DEFAULT FALSE");
            jdbcTemplate.execute("ALTER TABLE tbl_categories ADD COLUMN IF NOT EXISTS image_url TEXT");
            log.info("Successfully updated constraints and columns on tbl_users, tbl_address, and tbl_categories.");
        } catch (Exception e) {
            log.error("Failed to alter tbl_users constraints: {}", e.getMessage());
        }
    }
}
