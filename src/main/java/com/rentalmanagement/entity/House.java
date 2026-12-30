package com.rentalmanagement.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Permanent information about a rental unit.
 *
 * <p>Agreement-specific values such as rent, deposit, and occupancy are
 * deliberately not part of this entity.</p>
 */
@Entity
@Table(name = "house")
@Getter
@NoArgsConstructor
public class House {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID uuid;

    @Column(name = "house_number", nullable = false, unique = true, length = 50)
    private String houseNumber;

    @Column(name = "configuration", nullable = false, length = 20)
    private String configuration;

    @Column(name = "floor_number", nullable = false)
    private Short floorNumber;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public House(String houseNumber, String configuration, Short floorNumber) {
        this.houseNumber = houseNumber;
        this.configuration = configuration;
        this.floorNumber = floorNumber;
    }

    public void update(String houseNumber, String configuration, Short floorNumber) {
        this.houseNumber = houseNumber;
        this.configuration = configuration;
        this.floorNumber = floorNumber;
    }
}
