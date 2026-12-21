package vn.edu.hust.hotel.service;

import java.nio.file.Path;
import java.time.LocalDateTime;

import vn.edu.hust.hotel.repository.csv.CsvGuestRepository;
import vn.edu.hust.hotel.repository.csv.CsvInvoiceRepository;
import vn.edu.hust.hotel.repository.csv.CsvPaymentRepository;
import vn.edu.hust.hotel.repository.csv.CsvReservationRepository;
import vn.edu.hust.hotel.repository.csv.CsvRoomRepository;
import vn.edu.hust.hotel.repository.csv.CsvServiceItemRepository;
import vn.edu.hust.hotel.repository.csv.CsvServiceUsageRepository;
import vn.edu.hust.hotel.service.pricing.PricingContext;

/**
 * Dựng toàn bộ service thật của hai phân hệ trên một thư mục dữ liệu, dùng chung một đồng hồ chỉnh được.
 */
class HotelFixture {

    final MutableClock clock;
    final PricingContext pricing = new PricingContext();
    final GuestService guests;
    final RoomService rooms;
    final ReservationService reservations;
    final StayService stays;
    final ServiceCatalogService catalog;
    final ServiceUsageService usages;
    final InvoiceService invoices;
    final PaymentService payments;
    final RevenueService revenue;

    HotelFixture(Path dataDir, LocalDateTime now) {
        clock = new MutableClock(now);
        CsvGuestRepository guestRepo = new CsvGuestRepository(dataDir);
        CsvRoomRepository roomRepo = new CsvRoomRepository(dataDir);
        CsvReservationRepository reservationRepo = new CsvReservationRepository(dataDir);
        CsvServiceItemRepository itemRepo = new CsvServiceItemRepository(dataDir);
        CsvServiceUsageRepository usageRepo = new CsvServiceUsageRepository(dataDir);
        CsvInvoiceRepository invoiceRepo = new CsvInvoiceRepository(dataDir);
        CsvPaymentRepository paymentRepo = new CsvPaymentRepository(dataDir);

        guests = new GuestService(guestRepo);
        rooms = new RoomService(roomRepo, reservationRepo);
        reservations = new ReservationService(reservationRepo, roomRepo, guestRepo, pricing, clock);
        stays = new StayService(reservationRepo, pricing, clock);
        catalog = new ServiceCatalogService(itemRepo);
        usages = new ServiceUsageService(usageRepo, itemRepo, stays, clock);
        invoices = new InvoiceService(invoiceRepo, usageRepo, 0.1, clock);
        payments = new PaymentService(invoiceRepo, paymentRepo, clock);
        revenue = new RevenueService(invoiceRepo, paymentRepo);
    }
}
