package pl.realmadryt.cinema.screening;
import jakarta.persistence.*;
import java.time.Instant;
import pl.realmadryt.cinema.movie.Movie;
import pl.realmadryt.cinema.room.Room;
@Entity @Table(name="screenings")
public class Screening {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="movie_id",nullable=false) private Movie movie;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="room_id",nullable=false) private Room room;
 @Column(name="starts_at",nullable=false) private Instant startsAt;
 @Column(name="ends_at",nullable=false) private Instant endsAt;
 protected Screening() {}
 public Screening(Movie movie,Room room,Instant startsAt,Instant endsAt){if(!endsAt.isAfter(startsAt))throw new IllegalArgumentException("invalid time interval");this.movie=movie;this.room=room;this.startsAt=startsAt;this.endsAt=endsAt;}
 public Long getId(){return id;} public Movie getMovie(){return movie;} public Room getRoom(){return room;} public Instant getStartsAt(){return startsAt;} public Instant getEndsAt(){return endsAt;}
}
