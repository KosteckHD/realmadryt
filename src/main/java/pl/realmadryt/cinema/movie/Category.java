package pl.realmadryt.cinema.movie;
import jakarta.persistence.*;
@Entity @Table(name="categories")
public class Category {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,columnDefinition="text") private String name;
 protected Category() {}
 public Category(String name) { rename(name); }
 public void rename(String name) {
  if (name == null || name.isBlank()) throw new IllegalArgumentException("Nazwa kategorii jest wymagana.");
  this.name = name.strip();
 }
 public Long getId(){return id;} public String getName(){return name;}
}
