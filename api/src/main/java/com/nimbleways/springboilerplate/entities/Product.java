package com.nimbleways.springboilerplate.entities;

import lombok.*;

import java.time.LocalDate;

import javax.persistence.*;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "products")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "lead_time")
    private Integer leadTime;

    @Column(name = "available")
    private Integer available;

    @Column(name = "type")
    private String type;

    @Column(name = "name")
    private String name;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(name = "season_start_date")
    private LocalDate seasonStartDate;

    @Column(name = "season_end_date")
    private LocalDate seasonEndDate;

    // --- stock -----------------------------------------------------------------

    public boolean hasStock() {
        return available > 0;
    }

    public void takeOneFromStock() {
        available = available - 1;
    }

    public void markOutOfStock() {
        available = 0;
    }

    public boolean hasLeadTime() {
        return leadTime > 0;
    }

    // --- season (SEASONAL products) -------------------------------------------------

    /** The season is the open interval (start, end): boundary days are out of season. */
    public boolean isInSeason(LocalDate today) {
        return today.isAfter(seasonStartDate) && today.isBefore(seasonEndDate);
    }

    public boolean seasonHasNotStarted(LocalDate today) {
        return seasonStartDate.isAfter(today);
    }

    /** True when a restock ordered today would land after the season ends. */
    public boolean restockLandsAfterSeason(LocalDate today) {
        return today.plusDays(leadTime).isAfter(seasonEndDate);
    }

    // --- expiry (EXPIRABLE products) ---------------------------------------------

    /** A product expires at the start of its expiry date. */
    public boolean isExpired(LocalDate today) {
        return !expiryDate.isAfter(today);
    }
}
