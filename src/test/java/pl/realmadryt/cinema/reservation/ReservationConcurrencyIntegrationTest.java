package pl.realmadryt.cinema.reservation;

import static org.junit.jupiter.api.Assertions.*;
import java.time.Instant;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import jakarta.persistence.EntityManager;
import org.springframework.transaction.support.TransactionTemplate;
import pl.realmadryt.cinema.movie.Category;
import pl.realmadryt.cinema.movie.Movie;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@ActiveProfiles("test")
class ReservationConcurrencyIntegrationTest {
 static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17.7");
 static { POSTGRES.start(); }
 @DynamicPropertySource static void database(DynamicPropertyRegistry r){
  r.add("spring.datasource.url",POSTGRES::getJdbcUrl);
  r.add("spring.datasource.username",POSTGRES::getUsername);
  r.add("spring.datasource.password",POSTGRES::getPassword);
 }
 @Autowired JdbcTemplate db;
 @Autowired ReservationService reservations;
 @Autowired EntityManager entityManager;
 @Autowired TransactionTemplate transactions;
 long screening,user1,user2;
 @BeforeEach void setup(){
  db.update("delete from reservations");db.update("delete from screenings");db.update("delete from movie_categories");db.update("delete from categories");db.update("delete from movies");db.update("delete from rooms");db.update("delete from users");
  user1=db.queryForObject("insert into users(first_name,last_name,email,password_hash,role,created_at) values ('A','A','a@example.test','hash','CUSTOMER',now()) returning id",Long.class);
  user2=db.queryForObject("insert into users(first_name,last_name,email,password_hash,role,created_at) values ('B','B','b@example.test','hash','CUSTOMER',now()) returning id",Long.class);
  long room=db.queryForObject("insert into rooms(name,capacity) values ('Sala',5) returning id",Long.class);
  long movie=db.queryForObject("insert into movies(title,duration_minutes) values ('Film',90) returning id",Long.class);
  screening=db.queryForObject("insert into screenings(movie_id,room_id,starts_at,ends_at) values (?,?,now()+interval '1 day',now()+interval '1 day 90 minutes') returning id",Long.class,movie,room);
 }
 @AfterAll static void stop(){POSTGRES.stop();}
 private boolean attempt(long user,int count,CountDownLatch ready,CountDownLatch start){
  try {ready.countDown();if(!start.await(10,TimeUnit.SECONDS))throw new IllegalStateException("timeout");reservations.createForUser(user,screening,count);return true;}
  catch(pl.realmadryt.cinema.common.ApiException e){return false;}
  catch(InterruptedException e){Thread.currentThread().interrupt();throw new IllegalStateException(e);}
 }
 private int compete(long firstUser,int firstCount,long secondUser,int secondCount)throws Exception{
  var ready=new CountDownLatch(2);var start=new CountDownLatch(1);var pool=Executors.newFixedThreadPool(2);
  try{var a=pool.submit(()->attempt(firstUser,firstCount,ready,start));var b=pool.submit(()->attempt(secondUser,secondCount,ready,start));assertTrue(ready.await(10,TimeUnit.SECONDS));start.countDown();return (a.get(15,TimeUnit.SECONDS)?1:0)+(b.get(15,TimeUnit.SECONDS)?1:0);}finally{pool.shutdownNow();}
 }
 private long total(){return db.queryForObject("select coalesce(sum(ticket_count),0) from reservations where screening_id=? and status='CONFIRMED'",Long.class,screening);}
 @Test void onlyOneRequestGetsLastSeat()throws Exception{
  reservations.createForUser(user1,screening,4);
  assertEquals(1,compete(user2,1,user2,1));assertEquals(5,total());
 }
 @Test void simultaneousRequestsCannotExceedPerUserLimit()throws Exception{
  assertEquals(1,compete(user1,3,user1,3));assertEquals(3,total());
 }
 @Test void limitIsAggregatedAcrossReservationsAndCancellationIsIdempotent(){
  var first=reservations.createForUser(user1,screening,2);
  reservations.createForUser(user1,screening,2);
  assertEquals(4,total());
  assertThrows(pl.realmadryt.cinema.common.ApiException.class,()->reservations.createForUser(user1,screening,1));
  var cancelled=reservations.cancelOwn(user1,first.id());
  var cancelledAgain=reservations.cancelOwn(user1,first.id());
  assertEquals(ReservationStatus.CANCELLED,cancelled.status());
  assertEquals(cancelled.cancelledAt(),cancelledAgain.cancelledAt());
  assertEquals(2,total());
  reservations.createForUser(user1,screening,2);
  assertEquals(4,total());
 }
 @Test void schemaEnforcesConstraintsAndSupportsManyCategories(){
  assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->db.update("insert into rooms(name,capacity) values ('Zero',0)"));
  assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->db.update("insert into users(first_name,last_name,email,password_hash,role,created_at) values ('C','C','a@example.test','hash','CUSTOMER',now())"));
  assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->db.update("insert into screenings(movie_id,room_id,starts_at,ends_at) values (999999,999999,now(),now()+interval '1 hour')"));
  long movie=db.queryForObject("select movie_id from screenings where id=?",Long.class,screening);
  long first=db.queryForObject("insert into categories(name) values ('Dramat') returning id",Long.class);
  long second=db.queryForObject("insert into categories(name) values ('Komedia') returning id",Long.class);
  db.update("insert into movie_categories(movie_id,category_id) values (?,?),(?,?)",movie,first,movie,second);
  assertEquals(2,db.queryForObject("select count(*) from movie_categories where movie_id=?",Integer.class,movie));
  assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->db.update("insert into categories(name) values ('dramat')"));
 }
 @Test void jpaPersistsAndLoadsMultipleCategoriesWithoutDeletingSharedCategory(){
  transactions.executeWithoutResult(status->{
   var drama=new Category("Dramat");var comedy=new Category("Komedia");
   entityManager.persist(drama);entityManager.persist(comedy);
   var movie=new Movie("Nowy film",null,90);movie.assignCategories(java.util.Set.of(drama,comedy));
   entityManager.persist(movie);entityManager.flush();var id=movie.getId();entityManager.clear();
   var loaded=entityManager.find(Movie.class,id);assertEquals(2,loaded.getCategories().size());
   entityManager.remove(loaded);entityManager.flush();
   assertEquals(2,entityManager.createQuery("select count(c) from Category c",Long.class).getSingleResult());
  });
 }
 @Test void cancellationAndCreationKeepCapacityConsistent()throws Exception{
  var old=reservations.createForUser(user1,screening,4);reservations.createForUser(user2,screening,1);
  var start=new CountDownLatch(1);var pool=Executors.newFixedThreadPool(2);
  try{
   var cancel=pool.submit(()->{start.await();return reservations.cancelOwn(user1,old.id());});
   var create=pool.submit(()->{start.await();try{reservations.createForUser(user2,screening,1);return true;}catch(pl.realmadryt.cinema.common.ApiException e){return false;}});
   start.countDown();assertEquals(ReservationStatus.CANCELLED,cancel.get(15,TimeUnit.SECONDS).status());
   boolean created=create.get(15,TimeUnit.SECONDS);assertEquals(created?2:1,total());assertTrue(total()<=5);
  }finally{pool.shutdownNow();}
 }
}
