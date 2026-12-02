// catalog/entity/Screen.java
package com.ticketbook.catalog.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "screens")
public class Screen {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "theatre_id")
    private Theatre theatre;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(name = "total_seats", nullable = false)
    private int totalSeats;

    protected Screen() {}

    public Screen(Theatre theatre, String name, int totalSeats) {
        this.theatre = theatre;
        this.name = name;
        this.totalSeats = totalSeats;
    }

    public Long getId() { return id; }
    public Theatre getTheatre() { return theatre; }
    public String getName() { return name; }
    public int getTotalSeats() { return totalSeats; }
}