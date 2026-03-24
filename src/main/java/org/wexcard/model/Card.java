package org.wexcard.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "cards")
public class Card {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private long creditLimitInCents;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public long getCreditLimitInCents() { return creditLimitInCents; }
    public void setCreditLimitInCents(long creditLimitInCents) { this.creditLimitInCents = creditLimitInCents; }
    public Instant getCreatedAt() { return createdAt; }
}
