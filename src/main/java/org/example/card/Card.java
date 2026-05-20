package org.example.card;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "cards", indexes = {
        @Index(name = "idx_cards_hash", columnList = "number_hash", unique = true)
})
public class Card {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "number_enc", nullable = false, length = 2048)
    private String numberEncrypted;

    @Column(name = "number_hash", nullable = false, unique = true, length = 64)
    private String numberHash;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public Card() {}

    public Card(String numberEncrypted, String numberHash) {
        this.numberEncrypted = numberEncrypted;
        this.numberHash = numberHash;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getNumberEncrypted() {
        return numberEncrypted;
    }

    public void setNumberEncrypted(String numberEncrypted) {
        this.numberEncrypted = numberEncrypted;
    }

    public String getNumberHash() {
        return numberHash;
    }

    public void setNumberHash(String numberHash) {
        this.numberHash = numberHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
