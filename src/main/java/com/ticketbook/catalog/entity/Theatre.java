// catalog/entity/Theatre.java
package com.ticketbook.catalog.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "theatres")
public class Theatre {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "city_id")
    private City city;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 300)
    private String address;

    protected Theatre() {}

    public Theatre(City city, String name, String address) {
        this.city = city;
        this.name = name;
        this.address = address;
    }

    public Long getId() { return id; }
    public City getCity() { return city; }
    public String getName() { return name; }
    public String getAddress() { return address; }
}

