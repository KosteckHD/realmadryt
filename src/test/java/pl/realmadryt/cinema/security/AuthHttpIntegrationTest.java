package pl.realmadryt.cinema.security;

import static org.junit.jupiter.api.Assertions.*;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.util.regex.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AuthHttpIntegrationTest {
 static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17.7");
 static { POSTGRES.start(); }
 @DynamicPropertySource static void database(DynamicPropertyRegistry r){r.add("spring.datasource.url",POSTGRES::getJdbcUrl);r.add("spring.datasource.username",POSTGRES::getUsername);r.add("spring.datasource.password",POSTGRES::getPassword);}
 @AfterAll static void stop(){POSTGRES.stop();}
 @LocalServerPort int port;
 @Autowired JdbcTemplate db;
 @Autowired PasswordEncoder passwords;
 HttpClient client;
 @BeforeEach void setup(){db.update("delete from reservations");db.update("delete from screenings");db.update("delete from movies");db.update("delete from rooms");db.update("delete from users");client=HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).connectTimeout(Duration.ofSeconds(10)).build();}
 HttpResponse<String> send(String path,String method,String content,String contentType,String token)throws Exception {
  var builder=HttpRequest.newBuilder(URI.create("http://localhost:"+port+path)).timeout(Duration.ofSeconds(10));
  if(contentType!=null)builder.header("Content-Type",contentType);
  if(token!=null)builder.header("X-CSRF-TOKEN",token);
  return client.send(builder.method(method,content==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(content)).build(),HttpResponse.BodyHandlers.ofString());
 }
 String csrf()throws Exception {
  var response=send("/api/auth/csrf","GET",null,null,null);assertEquals(200,response.statusCode());
  var match=Pattern.compile("\"token\"\s*:\s*\"([^\"]+)\"").matcher(response.body());assertTrue(match.find(),response.body());return match.group(1);
 }
 @Test void registrationLoginAuthorizationAndLogout()throws Exception {
  var token=csrf();
  String body="{\"firstName\":\"Anna\",\"lastName\":\"Nowak\",\"email\":\"anna@example.com\",\"password\":\"secure-password\"}";
  assertEquals(403,send("/api/auth/register","POST",body,"application/json",null).statusCode());
  var created=send("/api/auth/register","POST",body,"application/json",token);assertEquals(201,created.statusCode(),created.body());assertFalse(created.body().contains("password"));
  assertEquals(409,send("/api/auth/register","POST",body,"application/json",token).statusCode());
  assertEquals(401,send("/api/users/me","GET",null,null,null).statusCode());
  assertEquals(401,send("/api/auth/login","POST","email=anna%40example.com&password=incorrect","application/x-www-form-urlencoded",token).statusCode());
  assertEquals(204,send("/api/auth/login","POST","email=anna%40example.com&password=secure-password","application/x-www-form-urlencoded",token).statusCode());
  var me=send("/api/users/me","GET",null,null,null);assertEquals(200,me.statusCode(),me.body());assertTrue(me.body().contains("anna@example.com"));
  assertEquals(403,send("/api/users","GET",null,null,null).statusCode());
  token=csrf();assertEquals(204,send("/api/auth/logout","POST",null,null,token).statusCode());
  assertEquals(401,send("/api/users/me","GET",null,null,null).statusCode());
 }
 @Test void roleFieldCannotBeSuppliedDuringRegistration()throws Exception {
  var token=csrf();String body="{\"firstName\":\"Anna\",\"lastName\":\"Nowak\",\"email\":\"anna@example.com\",\"password\":\"secure-password\",\"role\":\"ADMIN\"}";
  var response=send("/api/auth/register","POST",body,"application/json",token);
  assertEquals(400,response.statusCode());
  assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("application/problem+json"));
  assertTrue(response.body().contains("Niepoprawny format"));
 }
 @Test void caseInsensitiveDuplicateEmailIsRejected() throws Exception {
  var token=csrf();
  String first="{\"firstName\":\"Anna\",\"lastName\":\"Nowak\",\"email\":\"Anna@Example.com\",\"password\":\"secure-password\"}";
  String second="{\"firstName\":\"Jan\",\"lastName\":\"Nowak\",\"email\":\"anna@example.com\",\"password\":\"secure-password\"}";
  assertEquals(201,send("/api/auth/register","POST",first,"application/json",token).statusCode());
  assertEquals(409,send("/api/auth/register","POST",second,"application/json",token).statusCode());
  assertEquals(1,db.queryForObject("select count(*) from users where email='anna@example.com'",Integer.class));
 }
 @Test void simultaneousRegistrationCreatesOnlyOneAccount() throws Exception {
  var token=csrf();
  String body="{\"firstName\":\"Anna\",\"lastName\":\"Nowak\",\"email\":\"anna@example.com\",\"password\":\"secure-password\"}";
  var ready=new java.util.concurrent.CountDownLatch(2);var start=new java.util.concurrent.CountDownLatch(1);
  var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
  try {
   java.util.concurrent.Callable<Integer> request=()->{ready.countDown();if(!start.await(10,java.util.concurrent.TimeUnit.SECONDS))throw new IllegalStateException("timeout");return send("/api/auth/register","POST",body,"application/json",token).statusCode();};
   var first=pool.submit(request);var second=pool.submit(request);
   assertTrue(ready.await(10,java.util.concurrent.TimeUnit.SECONDS));start.countDown();
   var statuses=java.util.List.of(first.get(15,java.util.concurrent.TimeUnit.SECONDS),second.get(15,java.util.concurrent.TimeUnit.SECONDS));
   assertTrue(statuses.contains(201),statuses.toString());assertTrue(statuses.contains(409),statuses.toString());
   assertEquals(1,db.queryForObject("select count(*) from users where email='anna@example.com'",Integer.class));
  } finally {pool.shutdownNow();}
 }
 @Test void invalidRegistrationFieldsAreRejected() throws Exception {
  var token=csrf();
  for(String body : java.util.List.of(
    "{\"firstName\":\" \u0020\",\"lastName\":\"Nowak\",\"email\":\"a@example.com\",\"password\":\"secure-password\"}",
    "{\"firstName\":\"Anna\",\"lastName\":\"Nowak\",\"email\":\"wrong-address\",\"password\":\"secure-password\"}",
    "{\"firstName\":\"Anna\",\"lastName\":\"Nowak\",\"email\":\"a@example.com\",\"password\":\"short\"}")) {
   var response=send("/api/auth/register","POST",body,"application/json",token);
   assertEquals(400,response.statusCode(),response.body());
  }
  assertEquals(0,db.queryForObject("select count(*) from users",Integer.class));
 }
 @Test void ownProfileUpdateKeepsSessionAndCannotChangeRole() throws Exception {
  long id=db.queryForObject("insert into users(first_name,last_name,email,password_hash,role,created_at) values ('Anna','Nowak','anna@example.test',?,'CUSTOMER',now()) returning id",Long.class,passwords.encode("secure-password"));
  long other=db.queryForObject("insert into users(first_name,last_name,email,password_hash,role,created_at) values ('Jan','Nowak','jan@example.test',?,'CUSTOMER',now()) returning id",Long.class,passwords.encode("secure-password"));
  var token=csrf();assertEquals(204,send("/api/auth/login","POST","email=anna%40example.test&password=secure-password","application/x-www-form-urlencoded",token).statusCode());
  token=csrf();
  String update="{\"firstName\":\"Anna\",\"lastName\":\"Nowa\",\"email\":\"new@example.test\"}";
  assertEquals(200,send("/api/users/me","PUT",update,"application/json",token).statusCode());
  var profile=send("/api/users/me","GET",null,null,null);assertEquals(200,profile.statusCode());assertTrue(profile.body().contains("new@example.test"));
  assertEquals(403,send("/api/users/"+other,"GET",null,null,null).statusCode());
  assertEquals(403,send("/api/users/"+other,"PUT",update,"application/json",token).statusCode());
  String escalation="{\"firstName\":\"Anna\",\"lastName\":\"Nowa\",\"email\":\"new@example.test\",\"role\":\"ADMIN\"}";
  assertEquals(400,send("/api/users/me","PUT",escalation,"application/json",token).statusCode());
  assertEquals("CUSTOMER",db.queryForObject("select role from users where id=?",String.class,id));
 }
 @Test void adminCrudAndDeletedAccountSession() throws Exception {
  long adminId=db.queryForObject("insert into users(first_name,last_name,email,password_hash,role,created_at) values ('Admin','Test','admin@example.test',?,'ADMIN',now()) returning id",Long.class,passwords.encode("admin-password"));
  var token=csrf();
  assertEquals(204,send("/api/auth/login","POST","email=admin%40example.test&password=admin-password","application/x-www-form-urlencoded",token).statusCode());
  token=csrf();
  String body="{\"firstName\":\"Jan\",\"lastName\":\"Kowalski\",\"email\":\"jan@example.test\",\"password\":\"secure-password\",\"role\":\"EMPLOYEE\"}";
  var created=send("/api/users","POST",body,"application/json",token);assertEquals(201,created.statusCode(),created.body());
  var match=Pattern.compile("\\\"id\\\":(\\d+)").matcher(created.body());assertTrue(match.find(),created.body());long employeeId=Long.parseLong(match.group(1));
  assertEquals(200,send("/api/users/"+employeeId,"GET",null,null,null).statusCode());
  String update="{\"firstName\":\"Jan\",\"lastName\":\"Nowy\",\"email\":\"jan@example.test\"}";
  assertEquals(200,send("/api/users/"+employeeId,"PUT",update,"application/json",token).statusCode());
  assertEquals(200,send("/api/users","GET",null,null,null).statusCode());
  assertEquals(409,send("/api/users/"+adminId,"DELETE",null,null,token).statusCode());
  var adminClient=client;client=HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).build();
  String employeeToken=csrf();assertEquals(204,send("/api/auth/login","POST","email=jan%40example.test&password=secure-password","application/x-www-form-urlencoded",employeeToken).statusCode());
  var employeeClient=client;client=adminClient;
  assertEquals(204,send("/api/users/"+employeeId,"DELETE",null,null,token).statusCode());
  client=employeeClient;assertEquals(401,send("/api/users/me","GET",null,null,null).statusCode());
 }
 @Test void adminCannotDeleteUserWithReservationHistory() throws Exception {
  db.update("insert into users(first_name,last_name,email,password_hash,role,created_at) values ('Admin','Test','admin@example.test',?,'ADMIN',now())",passwords.encode("admin-password"));
  long customer=db.queryForObject("insert into users(first_name,last_name,email,password_hash,role,created_at) values ('Anna','Nowak','anna@example.test','hash','CUSTOMER',now()) returning id",Long.class);
  long movie=db.queryForObject("insert into movies(title,duration_minutes) values ('Film',90) returning id",Long.class);
  long room=db.queryForObject("insert into rooms(name,capacity) values ('Sala',5) returning id",Long.class);
  long screening=db.queryForObject("insert into screenings(movie_id,room_id,starts_at,ends_at) values (?,?,now()+interval '1 day',now()+interval '1 day 90 minutes') returning id",Long.class,movie,room);
  db.update("insert into reservations(user_id,screening_id,ticket_count,status,created_at) values (?,?,1,'CONFIRMED',now())",customer,screening);
  var token=csrf();assertEquals(204,send("/api/auth/login","POST","email=admin%40example.test&password=admin-password","application/x-www-form-urlencoded",token).statusCode());
  token=csrf();assertEquals(409,send("/api/users/"+customer,"DELETE",null,null,token).statusCode());
  assertEquals(1,db.queryForObject("select count(*) from users where id=?",Integer.class,customer));
 }
}
