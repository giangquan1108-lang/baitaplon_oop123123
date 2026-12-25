package vn.edu.hust.hotel;

import java.nio.file.Path;
import java.time.Clock;
import java.util.Objects;

import vn.edu.hust.hotel.config.AppConfig;
import vn.edu.hust.hotel.repository.csv.CsvGuestRepository;
import vn.edu.hust.hotel.repository.csv.CsvInvoiceRepository;
import vn.edu.hust.hotel.repository.csv.CsvPaymentRepository;
import vn.edu.hust.hotel.repository.csv.CsvReservationRepository;
import vn.edu.hust.hotel.repository.csv.CsvRoomRepository;
import vn.edu.hust.hotel.repository.csv.CsvServiceItemRepository;
import vn.edu.hust.hotel.repository.csv.CsvServiceUsageRepository;
import vn.edu.hust.hotel.repository.csv.CsvUserRepository;
import vn.edu.hust.hotel.service.AuthService;
import vn.edu.hust.hotel.service.GuestService;
import vn.edu.hust.hotel.service.HousekeepingService;
import vn.edu.hust.hotel.service.InvoiceService;
import vn.edu.hust.hotel.service.PasswordHasher;
import vn.edu.hust.hotel.service.PaymentService;
import vn.edu.hust.hotel.service.ReservationService;
import vn.edu.hust.hotel.service.RevenueService;
import vn.edu.hust.hotel.service.RoomService;
import vn.edu.hust.hotel.service.ServiceCatalogService;
import vn.edu.hust.hotel.service.ServiceUsageService;
import vn.edu.hust.hotel.service.StayService;
import vn.edu.hust.hotel.service.pricing.PricingContext;

/**
 * Nơi duy nhất tạo các repository và service rồi nối chúng với nhau. Tầng giao diện chỉ lấy service từ đây,
 * không tự tạo repository hay đọc file.
 */
public class AppContext {

    private final AppConfig config;
    private final Clock clock;
    private final PricingContext pricing = new PricingContext();
    private final AuthService auth;
    private final RoomService rooms;
    private final ReservationService reservations;
    private final StayService stays;
    private final GuestService guests;
    private final ServiceCatalogService catalog;
    private final ServiceUsageService usages;
    private final InvoiceService invoices;
    private final PaymentService payments;
    private final RevenueService revenue;
    private final HousekeepingService housekeeping;

    public AppContext(AppConfig config) {
        this(config, Clock.systemDefaultZone());
    }

    public AppContext(AppConfig config, Clock clock) {
        this.config = Objects.requireNonNull(config);
        this.clock = Objects.requireNonNull(clock);
        Path dataDir = config.getDataDir();

        CsvGuestRepository guestRepo = new CsvGuestRepository(dataDir);
        CsvRoomRepository roomRepo = new CsvRoomRepository(dataDir);
        CsvReservationRepository reservationRepo = new CsvReservationRepository(dataDir);
        CsvServiceItemRepository itemRepo = new CsvServiceItemRepository(dataDir);
        CsvServiceUsageRepository usageRepo = new CsvServiceUsageRepository(dataDir);
        CsvInvoiceRepository invoiceRepo = new CsvInvoiceRepository(dataDir);
        CsvPaymentRepository paymentRepo = new CsvPaymentRepository(dataDir);

        auth = new AuthService(new CsvUserRepository(dataDir), new PasswordHasher());
        rooms = new RoomService(roomRepo, reservationRepo, pricing, auth);
        reservations = new ReservationService(reservationRepo, roomRepo, guestRepo, pricing, clock, auth);
        stays = new StayService(reservationRepo, pricing, clock, auth);
        guests = new GuestService(guestRepo, auth);
        catalog = new ServiceCatalogService(itemRepo, auth);
        usages = new ServiceUsageService(usageRepo, itemRepo, stays, clock, auth);
        invoices = new InvoiceService(invoiceRepo, usageRepo, config.getTaxRate(), clock, auth);
        payments = new PaymentService(invoiceRepo, paymentRepo, clock, auth);
        revenue = new RevenueService(invoiceRepo, paymentRepo, auth);

        housekeeping = new HousekeepingService(auth);

        // Observer: trả phòng ở phân hệ 1 thì hóa đơn được lập và phòng vào danh sách chờ dọn.
        invoices.registerWith(stays);
        housekeeping.registerWith(stays);
    }

    public AppConfig getConfig() {
        return config;
    }

    public Clock getClock() {
        return clock;
    }

    public PricingContext getPricing() {
        return pricing;
    }

    public AuthService getAuth() {
        return auth;
    }

    public RoomService getRooms() {
        return rooms;
    }

    public ReservationService getReservations() {
        return reservations;
    }

    public StayService getStays() {
        return stays;
    }

    public GuestService getGuests() {
        return guests;
    }

    public ServiceCatalogService getCatalog() {
        return catalog;
    }

    public ServiceUsageService getUsages() {
        return usages;
    }

    public InvoiceService getInvoices() {
        return invoices;
    }

    public PaymentService getPayments() {
        return payments;
    }

    public RevenueService getRevenue() {
        return revenue;
    }

    public HousekeepingService getHousekeeping() {
        return housekeeping;
    }
}
