package io.github.enzogomes2006.nexuscloud.account;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Entity
@Table(name = "accounts")
public class Account {
    public static final long INITIAL_QUOTA_BYTES = 5_000_000_000L;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @NotBlank
    @Email
    @Size(max = 254)
    @Column(nullable = false, length = 254, unique = true)
    private String email;

    // Receives an encoded adaptive hash only. Password encoding belongs to the future signup service.
    // No getter or generated toString exposes this field.
    @NotBlank
    @Column(name = "password_hash", nullable = false, columnDefinition = "text")
    private String passwordHash;

    @NotBlank
    @Column(name = "display_name", nullable = false, length = 100)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AccountStatus status = AccountStatus.ACTIVE;

    @Column(name = "quota_bytes", nullable = false)
    private long quotaBytes = INITIAL_QUOTA_BYTES;

    @Column(name = "used_bytes", nullable = false)
    private long usedBytes;

    @Column(name = "reserved_bytes", nullable = false)
    private long reservedBytes;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    protected Account() {
    }

    public Account(Role role, String email, String passwordHash, String displayName) {
        this.role = Objects.requireNonNull(role, "Role is required");
        this.email = canonicalizeEmail(email);
        this.passwordHash = Objects.requireNonNull(passwordHash, "Encoded password hash is required");
        changeDisplayName(displayName);
    }

    public static String canonicalizeEmail(String email) {
        String value = Objects.requireNonNull(email, "Email is required")
                .replaceAll("^[\\x09-\\x0D ]+|[\\x09-\\x0D ]+$", "");
        if (!value.matches("[!-~]+")) {
            throw new IllegalArgumentException("Email must contain printable ASCII without spaces");
        }
        return value.toLowerCase(Locale.ROOT);
    }

    public void changeDisplayName(String displayName) {
        if (displayName == null || displayName.isBlank()
                || displayName.codePointCount(0, displayName.length()) > 100) {
            throw new IllegalArgumentException("Display name must contain 1 to 100 characters");
        }
        this.displayName = displayName;
    }

    public UUID getId() { return id; }
    public Role getRole() { return role; }
    public String getEmail() { return email; }
    public String getDisplayName() { return displayName; }
    public AccountStatus getStatus() { return status; }
    public long getQuotaBytes() { return quotaBytes; }
    public long getUsedBytes() { return usedBytes; }
    public long getReservedBytes() { return reservedBytes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
