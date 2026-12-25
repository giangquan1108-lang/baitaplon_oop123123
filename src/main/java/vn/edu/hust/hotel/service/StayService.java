package vn.edu.hust.hotel.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

import vn.edu.hust.hotel.exception.HotelException;
import vn.edu.hust.hotel.exception.NotFoundException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.CheckoutEvent;
import vn.edu.hust.hotel.model.Permission;
import vn.edu.hust.hotel.model.Reservation;
import vn.edu.hust.hotel.model.ReservationStatus;
import vn.edu.hust.hotel.model.StayInfo;
import vn.edu.hust.hotel.repository.ReservationRepository;
import vn.edu.hust.hotel.service.pricing.PricingContext;

/**
 * UC05 – Nhận phòng, UC06 – Trả phòng.
 * <p>
 * Lớp này là nguồn phát sự kiện trả phòng (chủ thể trong mẫu Observer): phân hệ 2 đăng ký qua
 * {@link #addCheckoutListener} và được báo mỗi khi khách trả phòng. Lớp cũng cho phân hệ 2 biết lượt lưu trú
 * nào đang diễn ra qua {@link StayLookup}.
 */
public class StayService implements StayLookup, CheckoutEventSource {

    private final ReservationRepository reservations;
    private final PricingContext pricing;
    private final Clock clock;
    private final AccessControl access;
    private final List<CheckoutListener> listeners = new CopyOnWriteArrayList<>();

    public StayService(ReservationRepository reservations, PricingContext pricing, Clock clock, AccessControl access) {
        this.reservations = Objects.requireNonNull(reservations);
        this.pricing = Objects.requireNonNull(pricing);
        this.clock = Objects.requireNonNull(clock);
        this.access = Objects.requireNonNull(access);
    }

    /** Nhận phòng: chỉ được trong khoảng từ ngày nhận tới trước ngày trả đã đặt. */
    public Reservation checkIn(String reservationId) {
        access.require(Permission.HANDLE_STAYS);
        Reservation reservation = getReservation(reservationId);
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate today = now.toLocalDate();
        if (reservation.getStatus() == ReservationStatus.BOOKED) {
            if (today.isBefore(reservation.getCheckInDate())) {
                throw new ValidationException("Chưa đến ngày nhận phòng " + reservation.getCheckInDate()
                        + " của đặt phòng " + reservation.getId());
            }
            if (!today.isBefore(reservation.getCheckOutDate())) {
                throw new ValidationException("Đặt phòng " + reservation.getId() + " đã quá ngày trả phòng "
                        + reservation.getCheckOutDate() + ", không thể nhận phòng");
            }
            boolean occupied = reservations.findByRoomNumber(reservation.getRoomNumber()).stream()
                    .anyMatch(r -> r.getStatus() == ReservationStatus.CHECKED_IN);
            if (occupied) {
                throw new ValidationException("Phòng " + reservation.getRoomNumber()
                        + " vẫn còn khách đang ở, hãy trả phòng trước khi cho khách mới nhận phòng");
            }
        }
        reservation.checkIn(now);
        reservations.save(reservation);
        return reservation;
    }

    /**
     * Trả phòng: tính tiền phòng theo chiến lược hiện hành cho các đêm từ ngày nhận thực tế tới ngày trả thực tế
     * (tối thiểu 1 đêm), lưu lại rồi báo cho mọi người nghe.
     *
     * @throws HotelException nếu một người nghe xử lý lỗi; khi đó phòng vẫn đã được trả, có thể gọi
     *                        {@link #republishCheckout(String)} để báo lại
     */
    public Reservation checkOut(String reservationId) {
        access.require(Permission.HANDLE_STAYS);
        Reservation reservation = getReservation(reservationId);
        if (reservation.getStatus() != ReservationStatus.CHECKED_IN) {
            throw new ValidationException("Đặt phòng " + reservation.getId() + " đang ở trạng thái '"
                    + reservation.getStatus().getDisplayName() + "', chỉ trả phòng được khi khách đang ở");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate from = reservation.getCheckedInAt().toLocalDate();
        LocalDate to = now.toLocalDate();
        if (!to.isAfter(from)) {
            to = from.plusDays(1);
        }
        long charge = pricing.calculate(reservation.bookedRoom(), from, to);
        reservation.checkOut(now, charge);
        reservations.save(reservation);
        notifyListeners(toEvent(reservation));
        return reservation;
    }

    /** Báo lại sự kiện trả phòng của một lượt đã trả phòng (ví dụ khi lần báo trước bị lỗi). */
    public void republishCheckout(String reservationId) {
        access.require(Permission.HANDLE_STAYS);
        Reservation reservation = getReservation(reservationId);
        if (reservation.getStatus() != ReservationStatus.CHECKED_OUT) {
            throw new ValidationException("Đặt phòng " + reservation.getId() + " chưa trả phòng");
        }
        notifyListeners(toEvent(reservation));
    }

    @Override
    public Optional<StayInfo> findActiveStay(String reservationId) {
        return reservations.findById(reservationId)
                .filter(r -> r.getStatus() == ReservationStatus.CHECKED_IN)
                .map(r -> new StayInfo(r.getId(), r.getGuestId(), r.getRoomNumber()));
    }

    /** Các lượt khách đang ở. */
    public List<Reservation> listCurrentStays() {
        return reservations.findAll().stream().filter(r -> r.getStatus() == ReservationStatus.CHECKED_IN).toList();
    }

    @Override
    public void addCheckoutListener(CheckoutListener listener) {
        Objects.requireNonNull(listener, "listener");
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    @Override
    public void removeCheckoutListener(CheckoutListener listener) {
        listeners.remove(listener);
    }

    private void notifyListeners(CheckoutEvent event) {
        RuntimeException firstFailure = null;
        for (CheckoutListener listener : listeners) {
            try {
                listener.onCheckout(event);
            } catch (RuntimeException e) {
                if (firstFailure == null) {
                    firstFailure = e;
                }
            }
        }
        if (firstFailure != null) {
            throw new HotelException("Đã trả phòng " + event.reservationId()
                    + " nhưng xử lý sau trả phòng bị lỗi: " + firstFailure.getMessage(), firstFailure);
        }
    }

    private static CheckoutEvent toEvent(Reservation r) {
        return new CheckoutEvent(r.getId(), r.getGuestId(), r.getRoomNumber(), r.getCheckedInAt().toLocalDate(),
                r.getCheckedOutAt().toLocalDate(), r.getRoomCharge());
    }

    private Reservation getReservation(String reservationId) {
        return reservations.findById(reservationId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy đặt phòng có mã " + reservationId));
    }
}
