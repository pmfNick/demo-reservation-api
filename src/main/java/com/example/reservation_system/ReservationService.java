package com.example.reservation_system;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class ReservationService {

    private ReservationRepository repository;

    public ReservationService(ReservationRepository repository) {
        this.repository=repository;
    }

    public Reservation getReservationById(Long id) {

        ReservationEntity reservationEntity = repository.findById(id)
                .orElseThrow(()-> new EntityNotFoundException("Not found reservation by id = " + id));

        return toDomainReservation(reservationEntity);
    }

    public List<Reservation> findAllReservations() {

         List<ReservationEntity> allEntities = repository.findAll();

         List<Reservation> reservationList = allEntities
                 .stream()
                 .map(it ->toDomainReservation(it)
         ).toList();

        return reservationList;
    }

    public Reservation createReservation(Reservation reservationToCreate) {
        if (reservationToCreate.id()!= null){
            throw new IllegalArgumentException("Id should be empty");
        }
        if (reservationToCreate.status()!=null){
            throw new IllegalArgumentException("Status should be empty");
        }

        var entityToSave = new ReservationEntity(
                null,
                reservationToCreate.userId(),
                reservationToCreate.roomId(),
                reservationToCreate.startDate(),
                reservationToCreate.endDate(),
                ReservationStatus.PENDING
        );
        var savedEntity = repository.save(entityToSave);
        return toDomainReservation(savedEntity);
    }

    public Reservation updateReservation(
            Long id,
            Reservation reservationToUpdate) {
        var reservationEntity = repository.findById(id)
                .orElseThrow(()-> new EntityNotFoundException("Not found reservation by id = " + id));
        if (reservationEntity.getStatus() != ReservationStatus.PENDING){
            throw new IllegalArgumentException("Cannot modify reservation status");
        }
        var ReservationToUpdate = new ReservationEntity(
                reservationEntity.getId(),
                reservationToUpdate.userId(),
                reservationToUpdate.roomId(),
                reservationToUpdate.startDate(),
                reservationToUpdate.endDate(),
                ReservationStatus.PENDING
        );
        var updatedReservation =repository.save(ReservationToUpdate);
        return toDomainReservation(updatedReservation);
    }
    @Transactional
    public void cancelReservation(Long id) {
        if (!repository.existsById(id)){
            throw new EntityNotFoundException("Not found reservation by id = " + id);
        }
        repository.setStatus(id, ReservationStatus.CANCELED);

    }

    public Reservation approveReservation(Long id) {
        var reservationEntity = repository.findById(id)
                .orElseThrow(()-> new EntityNotFoundException("Not found reservation by id = " + id));

        if (reservationEntity.getStatus() != ReservationStatus.PENDING){
            throw new IllegalArgumentException("Cannot approve reservation status");
        }

        var isConflict =isReservationConflict(reservationEntity);
        if (isConflict){
            throw new IllegalArgumentException("Cannot approve reservation conflict");
        }
        reservationEntity.setStatus(ReservationStatus.APPROVED);
        repository.save(reservationEntity);
        return toDomainReservation(reservationEntity);
    }


    private boolean isReservationConflict(ReservationEntity reservation){
        var allReservations = repository.findAll();
        for (ReservationEntity existingReservation: allReservations){
            if (reservation.getId().equals(existingReservation.getId())){
                continue;
            }
            if (!reservation.getRoomId().equals(existingReservation.getRoomId())){
                continue;
            }
            if (!existingReservation.getStatus().equals(ReservationStatus.APPROVED)){
                continue;
            }
            if (reservation.getStartDate().isBefore(existingReservation.getEndDate())
                    && existingReservation.getStartDate().isBefore(reservation.getEndDate())){
                return true;
            }
        }
        return false;
    }

    private Reservation toDomainReservation(ReservationEntity reservationEntity){

        return new Reservation(
                reservationEntity.getId(),
                reservationEntity.getUserId(),
                reservationEntity.getRoomId(),
                reservationEntity.getStartDate(),
                reservationEntity.getEndDate(),
                reservationEntity.getStatus()
        );
    }

}
