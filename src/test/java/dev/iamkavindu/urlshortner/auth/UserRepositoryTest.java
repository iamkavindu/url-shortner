package dev.iamkavindu.urlshortner.auth;

import static org.assertj.core.api.Assertions.assertThat;

import dev.iamkavindu.urlshortner.TestcontainersConfiguration;
import java.util.UUID;
import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jooq.test.autoconfigure.JooqTest;
import org.springframework.context.annotation.Import;

@JooqTest
@Import(TestcontainersConfiguration.class)
class UserRepositoryTest {

    @Autowired
    private DSLContext dsl;

    private UserRepository repository;

    @BeforeEach
    void setUp() {
        repository = new UserRepository(dsl);
    }

    @Test
    void findOrCreate_createsNewUser() {
        User user = repository.findOrCreate("newuser@example.com");

        assertThat(user).isNotNull();
        assertThat(user.id()).isNotNull();
        assertThat(user.email()).isEqualTo("newuser@example.com");
    }

    @Test
    void findOrCreate_returnsExistingUser() {
        User first = repository.findOrCreate("existing@example.com");
        User second = repository.findOrCreate("existing@example.com");

        assertThat(second.id()).isEqualTo(first.id());
        assertThat(second.email()).isEqualTo("existing@example.com");
    }

    @Test
    void findById_returnsUser() {
        User created = repository.findOrCreate("findbyid@example.com");

        var found = repository.findById(created.id());

        assertThat(found).isPresent();
        assertThat(found.get().email()).isEqualTo("findbyid@example.com");
    }

    @Test
    void findById_returnsEmptyForNonexistentId() {
        var found = repository.findById(UUID.randomUUID());

        assertThat(found).isEmpty();
    }

    @Test
    void findByEmail_returnsUser() {
        repository.findOrCreate("findbyemail@example.com");

        var found = repository.findByEmail("findbyemail@example.com");

        assertThat(found).isPresent();
        assertThat(found.get().email()).isEqualTo("findbyemail@example.com");
    }

    @Test
    void findByEmail_returnsEmptyForNonexistentEmail() {
        var found = repository.findByEmail("nonexistent@example.com");

        assertThat(found).isEmpty();
    }
}
