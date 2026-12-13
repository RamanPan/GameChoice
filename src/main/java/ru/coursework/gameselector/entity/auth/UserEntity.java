package ru.coursework.gameselector.entity.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import ru.coursework.gameselector.entity.base.UuidEntity;
import ru.coursework.gameselector.entity.embedded.AuditMetadata;

/** Хранит данные входа и назначенные роли владельца учётной записи. */
@Entity
@Table(name = "users")
public class UserEntity extends UuidEntity {

    @Column(name = "normalized_email", nullable = false, length = 320)
    private String normalizedEmail;

    @Column(name = "password_hash", nullable = false, length = 60)
    private String passwordHash;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_code"))
    private Set<RoleEntity> roles = new HashSet<>();

    @Version private long version;

    @Embedded private AuditMetadata audit = new AuditMetadata();

    protected UserEntity() {}

    public UserEntity(String email, String passwordHash) {
        this.normalizedEmail = Objects.requireNonNull(email).strip().toLowerCase(Locale.ROOT);
        this.passwordHash = Objects.requireNonNull(passwordHash);
    }

    public void changePasswordHash(String passwordHash) {
        this.passwordHash = Objects.requireNonNull(passwordHash);
    }

    public void addRole(RoleEntity role) {
        roles.add(Objects.requireNonNull(role));
    }

    public void removeRole(RoleEntity role) {
        roles.remove(role);
    }

    public String getNormalizedEmail() {
        return normalizedEmail;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Set<RoleEntity> getRoles() {
        return Collections.unmodifiableSet(roles);
    }

    public long getVersion() {
        return version;
    }

    public AuditMetadata getAudit() {
        return audit;
    }
}
