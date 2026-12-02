package pl.realmadryt.cinema.user;
import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="users")
public class User {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="first_name", nullable=false, columnDefinition="text") private String firstName;
 @Column(name="last_name", nullable=false, columnDefinition="text") private String lastName;
 @Column(nullable=false, unique=true, columnDefinition="text") private String email;
 @Column(name="password_hash", nullable=false, columnDefinition="text") private String passwordHash;
 @Enumerated(EnumType.STRING) @Column(nullable=false, columnDefinition="text") private Role role;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 protected User() {}
 public User(String firstName,String lastName,String email,String passwordHash,Role role) {
  this.firstName=firstName; this.lastName=lastName; this.email=email; this.passwordHash=passwordHash; this.role=role; this.createdAt=Instant.now();
 }
 public void changeContactDetails(String firstName,String lastName,String email) { this.firstName=firstName; this.lastName=lastName; this.email=email; }
 public Long getId(){return id;} public String getFirstName(){return firstName;} public String getLastName(){return lastName;}
 public String getEmail(){return email;} public String getPasswordHash(){return passwordHash;} public Role getRole(){return role;} public Instant getCreatedAt(){return createdAt;}
}
