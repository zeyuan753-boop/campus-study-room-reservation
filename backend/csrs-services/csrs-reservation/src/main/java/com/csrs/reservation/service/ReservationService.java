package com.csrs.reservation.service;

import com.csrs.reservation.domain.Reservation;
import com.csrs.reservation.dto.CreateReservationDTO;
import com.csrs.reservation.dto.ReservationDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

public interface ReservationService {
    ReservationDTO create(CreateReservationDTO dto);
    ReservationDTO cancel(Long reservationId, Long userId);
    ReservationDTO getById(Long id);
    Page<ReservationDTO> pageMyReservations(Long userId, int page, int size);
    void processNoShows();
    void processAutoCheckouts();
}
