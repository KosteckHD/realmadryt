package pl.realmadryt.cinema.room;
import jakarta.persistence.*;
@Entity @Table(name="rooms")
public class Room {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,unique=true,columnDefinition="text") private String name;
 @Column(nullable=false) private int capacity;
 protected Room() {}
 public Room(String name,int capacity){if(capacity<=0)throw new IllegalArgumentException("capacity must be positive");this.name=name;this.capacity=capacity;}
 public Long getId(){return id;} public String getName(){return name;} public int getCapacity(){return capacity;}
}
