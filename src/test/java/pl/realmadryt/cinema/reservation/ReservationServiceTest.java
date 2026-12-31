package pl.realmadryt.cinema.reservation;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import java.time.Instant;
import java.util.Optional;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import pl.realmadryt.cinema.common.ApiException;
import pl.realmadryt.cinema.movie.Movie;
import pl.realmadryt.cinema.room.Room;
import pl.realmadryt.cinema.screening.Screening;
import pl.realmadryt.cinema.screening.ScreeningRepository;
import pl.realmadryt.cinema.user.*;

class ReservationServiceTest {
 private ReservationRepository reservations;
 private ScreeningRepository screenings;
 private UserRepository users;
 private ApplicationEventPublisher events;
 private EntityManager entityManager;
 private ReservationService service;
 private User user;
 private Screening screening;
 @BeforeEach void setUp(){
  reservations=mock(ReservationRepository.class);screenings=mock(ScreeningRepository.class);users=mock(UserRepository.class);
  events=mock(ApplicationEventPublisher.class);entityManager=mock(EntityManager.class);
  service=new ReservationService(reservations,screenings,users,events,entityManager,4);
  user=new User("Anna","Nowak","anna@example.com","hash",Role.CUSTOMER);
  screening=new Screening(new Movie("Film",null,90),new Room("Sala",5),Instant.now().plusSeconds(3600),Instant.now().plusSeconds(9000));
  when(users.findById(1L)).thenReturn(Optional.of(user));
  when(screenings.findLockedById(2L)).thenReturn(Optional.of(screening));
  when(reservations.saveAndFlush(any(Reservation.class))).thenAnswer(call->call.getArgument(0));
 }
 @Test void rejectsNonPositiveTicketCount(){assertThrows(ApiException.class,()->service.createForUser(1L,2L,0));verifyNoInteractions(screenings);}
 @Test void permitsExactlyLimitAndPublishesCreatedEvent(){
  when(reservations.confirmedTickets(2L)).thenReturn(1L);
  when(reservations.confirmedTicketsForUser(2L,1L)).thenReturn(1L);
  var result=service.createForUser(1L,2L,3);
  assertEquals(3,result.ticketCount());assertEquals(ReservationStatus.CONFIRMED,result.status());
  verify(events).publishEvent(any(ReservationCreatedEvent.class));
  var order=inOrder(screenings,reservations);
  order.verify(screenings).findLockedById(2L);order.verify(reservations).confirmedTickets(2L);
 }
 @Test void rejectsUserLimitAcrossMultipleReservations(){
  when(reservations.confirmedTicketsForUser(2L,1L)).thenReturn(3L);
  assertThrows(ApiException.class,()->service.createForUser(1L,2L,2));verify(reservations,never()).saveAndFlush(any());
 }
 @Test void rejectsWhenRoomCapacityWouldBeExceeded(){
  when(reservations.confirmedTickets(2L)).thenReturn(4L);
  assertThrows(ApiException.class,()->service.createForUser(1L,2L,2));verify(reservations,never()).saveAndFlush(any());
 }
 @Test void rejectsPastScreening(){
  var past=new Screening(new Movie("Film",null,90),new Room("Sala",5),Instant.now().minusSeconds(10),Instant.now().plusSeconds(90));
  when(screenings.findLockedById(2L)).thenReturn(Optional.of(past));
  assertThrows(ApiException.class,()->service.createForUser(1L,2L,1));verify(reservations,never()).saveAndFlush(any());
 }
 @Test void rejectsAnotherUsersReservation(){
  when(reservations.findByIdAndUserId(8L,1L)).thenReturn(Optional.empty());
  assertThrows(ApiException.class,()->service.cancelOwn(1L,8L));verifyNoInteractions(screenings);
 }
}
