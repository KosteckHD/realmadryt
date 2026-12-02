package pl.realmadryt.cinema.movie;
import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;
@Entity @Table(name="movies")
public class Movie {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,columnDefinition="text") private String title;
 @Column(columnDefinition="text") private String description;
 @Column(name="duration_minutes",nullable=false) private int durationMinutes;
 @ManyToMany(fetch=FetchType.LAZY) @JoinTable(name="movie_categories",joinColumns=@JoinColumn(name="movie_id"),inverseJoinColumns=@JoinColumn(name="category_id")) private Set<Category> categories=new HashSet<>();
 protected Movie() {}
 public Movie(String title,String description,int durationMinutes){if(durationMinutes<=0) throw new IllegalArgumentException("durationMinutes must be positive"); this.title=title;this.description=description;this.durationMinutes=durationMinutes;}
 public void assignCategories(Set<Category> values){categories.clear();categories.addAll(values);}
 public Long getId(){return id;} public String getTitle(){return title;} public String getDescription(){return description;} public int getDurationMinutes(){return durationMinutes;} public Set<Category> getCategories(){return Set.copyOf(categories);}
}
