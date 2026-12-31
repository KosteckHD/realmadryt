package pl.realmadryt.cinema.reservation;

import java.time.Clock;
import java.time.Instant;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import pl.realmadryt.cinema.common.ApiException;
import pl.realmadryt.cinema.screening.Screening;
import pl.realmadryt.cinema.screening.ScreeningRepository;
import pl.realmadryt.cinema.user.UserRepository;

@Service
public class ReservationService {
 private final ReservationRepository reservations;
 private final ScreeningRepository screenings;
 private final UserRepository users;
 private final ApplicationEventPublisher events;
 private final int maximum;
 private final Clock clock;
 private final EntityManager entityManager;
 public ReservationService(ReservationRepository reservations,ScreeningRepository screenings,UserRepository users,ApplicationEventPublisher events,EntityManager entityManager,@Value("${cinema.max-tickets-per-user-per-screening}") int maximum) {
  if(maximum<=0) throw new IllegalArgumentException("cinema.max-tickets-per-user-per-screening must be positive");
  this.reservations=reservations;this.screenings=screenings;this.users=users;this.events=events;this.entityManager=entityManager;this.maximum=maximum;this.clock=Clock.systemUTC();
 }
 private Screening lock(Long id){return screenings.findLockedById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Nie znaleziono seansu."));}
 private void ensureFuture(Screening screening){if(!screening.getStartsAt().isAfter(Instant.now(clock)))throw new ApiException(HttpStatus.CONFLICT,"Seans już się rozpoczął.");}
 private Reservation own(Long userId,Long reservationId){return reservations.findByIdAndUserId(reservationId,userId).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Nie znaleziono rezerwacji."));}
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public ReservationView createForUser(Long userId,Long screeningId,int ticketCount){
  if(ticketCount<=0)throw new ApiException(HttpStatus.BAD_REQUEST,"Liczba biletów musi być dodatnia.");
  var user=users.findById(userId).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Nie znaleziono użytkownika."));
  var screening=lock(screeningId);ensureFuture(screening);
  long total=reservations.confirmedTickets(screeningId), personal=reservations.confirmedTicketsForUser(screeningId,userId);
  if(total+ticketCount>screening.getRoom().getCapacity() || personal+ticketCount>maximum)throw new ApiException(HttpStatus.CONFLICT,"Przekroczono limit biletów lub pojemność sali.");
  var saved=reservations.saveAndFlush(new Reservation(user,screening,ticketCount));
  events.publishEvent(new ReservationCreatedEvent(saved.getId(),screeningId,user.getEmail(),ticketCount));
  return ReservationView.from(saved);
 }
 @Transactional(readOnly=true) public ReservationView findOwn(Long userId,Long reservationId){return ReservationView.from(own(userId,reservationId));}
 @Transactional(readOnly=true) public Page<ReservationView> listOwn(Long userId,Pageable pageable){return reservations.findByUserId(userId,pageable).map(ReservationView::from);}
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public ReservationView cancelOwn(Long userId,Long reservationId){
  var initial=own(userId,reservationId);
  var screening=lock(initial.getScreening().getId());
  var reservation=own(userId,reservationId);
  entityManager.refresh(reservation);
  if(reservation.getStatus()==ReservationStatus.CANCELLED)return ReservationView.from(reservation);
  ensureFuture(screening);reservation.cancel(Instant.now(clock));reservations.flush();
  events.publishEvent(new ReservationCancelledEvent(reservation.getId(),screening.getId(),reservation.getUser().getEmail(),reservation.getTicketCount()));
  return ReservationView.from(reservation);
 }
}
