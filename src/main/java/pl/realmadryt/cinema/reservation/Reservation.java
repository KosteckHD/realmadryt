package pl.realmadryt.cinema.reservation;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import pl.realmadryt.cinema.user.User;
import pl.realmadryt.cinema.screening.Screening;
@Entity @Table(name="reservations")
public class Reservation {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false) private User user;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="screening_id",nullable=false) private Screening screening;
 @Column(name="ticket_count",nullable=false) private int ticketCount;
 @Enumerated(EnumType.STRING) @Column(nullable=false,columnDefinition="text") private ReservationStatus status;
 @Column(name="created_at",nullable=false) private Instant createdAt;
 @Column(name="cancelled_at") private Instant cancelledAt;
 protected Reservation() {}
 public Reservation(User user,Screening screening,int ticketCount){if(ticketCount<=0)throw new IllegalArgumentException("ticketCount must be positive");this.user=user;this.screening=screening;this.ticketCount=ticketCount;this.status=ReservationStatus.CONFIRMED;this.createdAt=Instant.now().truncatedTo(ChronoUnit.MICROS);}
 public void cancel(Instant now){if(status==ReservationStatus.CONFIRMED){status=ReservationStatus.CANCELLED;cancelledAt=now.truncatedTo(ChronoUnit.MICROS);}}
 public Long getId(){return id;} public User getUser(){return user;} public Screening getScreening(){return screening;} public int getTicketCount(){return ticketCount;} public ReservationStatus getStatus(){return status;} public Instant getCreatedAt(){return createdAt;} public Instant getCancelledAt(){return cancelledAt;}
}
