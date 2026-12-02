// catalog/entity/City.java
package com.ticketbook.catalog.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "cities")
public class City {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 100)
    private String state;

    protected City() {}

    public City(String name, String state) {
        this.name = name;
        this.state = state;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getState() { return state; }
}
