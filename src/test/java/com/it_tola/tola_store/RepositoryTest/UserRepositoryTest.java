package com.it_tola.tola_store.RepositoryTest;


import com.it_tola.tola_store.Repository.UserRepository;
import com.it_tola.tola_store.common.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit / slice tests for {@link UserRepository}.
 *
 * @DataJpaTest spins up an in-memory (H2) database, configures Spring Data
 * JPA repositories, and wraps each test in a transaction that is rolled
 * back afterwards, so tests stay isolated from each other.
 * <p>
 * NOTE: Field/setter names for User are assumed based on common naming
 * conventions (id, email, phoneNumber, username). Adjust them to match
 * your actual entity class if it differs.
 */
@DataJpaTest
@ActiveProfiles("test") // expects application-test.properties/yml with H2 config, or Spring Boot's auto H2 config if h2 is on the test classpath
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();

        User user = new User();
        user.setEmail("jane.doe@example.com");
        user.setPhoneNumber("0123456789");
        user.setFirstName("janedoe");

        userRepository.save(user);
    }

    @Test
    @DisplayName("findByEmail returns the user when the email exists")
    void findByEmail_whenExists_returnsUser() {
        Optional<User> result = userRepository.findByEmail("jane.doe@example.com");

        assertThat(result).isPresent();
        assertThat(result.get().getUsername()).isEqualTo("janedoe");
    }

    @Test
    @DisplayName("findByEmail returns empty when the email does not exist")
    void findByEmail_whenNotExists_returnsEmpty() {
        Optional<User> result = userRepository.findByEmail("nobody@example.com");

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("findByPhoneNumber returns the user when the phone number exists")
    void findByPhoneNumber_whenExists_returnsUser() {
        Optional<User> result = userRepository.findByPhoneNumber("0123456789");

        assertThat(result).isPresent();
        assertThat(result.get().getEmail()).isEqualTo("jane.doe@example.com");
    }

    @Test
    @DisplayName("findByPhoneNumber returns empty when the phone number does not exist")
    void findByPhoneNumber_whenNotExists_returnsEmpty() {
        Optional<User> result = userRepository.findByPhoneNumber("9999999999");

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("existsByEmail returns true when the email exists")
    void existsByEmail_whenExists_returnsTrue() {
        boolean exists = userRepository.existsByEmail("jane.doe@example.com");

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("existsByEmail returns false when the email does not exist")
    void existsByEmail_whenNotExists_returnsFalse() {
        boolean exists = userRepository.existsByEmail("nobody@example.com");

        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("existsByPhoneNumber returns true when the phone number exists")
    void existsByPhoneNumber_whenExists_returnsTrue() {
        boolean exists = userRepository.existsByPhoneNumber("0123456789");

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("existsByPhoneNumber returns false when the phone number does not exist")
    void existsByPhoneNumber_whenNotExists_returnsFalse() {
        boolean exists = userRepository.existsByPhoneNumber("9999999999");

        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("findByUsername returns the user when the username exists")
    void findByUsername_whenExists_returnsUser() {
        Optional<User> result = userRepository.findByUsername("janedoe");

        assertThat(result).isPresent();
        assertThat(result.get().getEmail()).isEqualTo("jane.doe@example.com");
    }

    @Test
    @DisplayName("findByUsername returns empty when the username does not exist")
    void findByUsername_whenNotExists_returnsEmpty() {
        Optional<User> result = userRepository.findByUsername("nonexistent");

        assertThat(result).isEmpty();
    }
}