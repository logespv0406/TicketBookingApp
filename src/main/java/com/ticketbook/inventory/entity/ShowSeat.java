// inventory/entity/ShowSeat.java
package com.ticketbook.inventory.entity;

import com.ticketbook.catalog.entity.Seat;
import com.ticketbook.catalog.entity.Show;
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
import jakarta.persistence.Version;

import java.math.BigDecimal;

@Entity
@Table(name = "show_seats")
public class ShowSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "show_id")
    private Show show;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seat_id")
    private Seat seat;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SeatStatus status = SeatStatus.AVAILABLE;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    // Optimistic locking: if two transactions change the same row, the second one fails
    @Version
    @Column(nullable = false)
    private long version;

    protected ShowSeat() {}

    public Long getId() { return id; }
    public Show getShow() { return show; }
    public Seat getSeat() { return seat; }
    public SeatStatus getStatus() { return status; }
    public BigDecimal getPrice() { return price; }
    public long getVersion() { return version; }

    // State transitions: used by the locking and booking code in Weeks 4 and 5.
    // The guards make an illegal transition impossible instead of silently allowed.
    public void lock()    { require(SeatStatus.AVAILABLE); this.status = SeatStatus.LOCKED; }
    public void book()    { require(SeatStatus.LOCKED);    this.status = SeatStatus.BOOKED; }
    public void release() { require(SeatStatus.LOCKED);    this.status = SeatStatus.AVAILABLE; }

    private void require(SeatStatus expected) {
        if (this.status != expected) {
            throw new IllegalStateException("Seat is " + status + ", expected " + expected);
        }
    }
}