package vn.edu.hust.hotel.model;

import java.time.LocalDate;

/**
 * Kết quả thống kê doanh thu trong một khoảng ngày (tính cả hai đầu), theo ngày thanh toán.
 *
 * @param from           ngày bắt đầu
 * @param to             ngày kết thúc
 * @param invoiceCount   số hóa đơn đã thanh toán trong khoảng
 * @param roomRevenue    tổng tiền phòng
 * @param serviceRevenue tổng tiền dịch vụ
 * @param discount       tổng giảm giá
 * @param tax            tổng thuế
 * @param total          tổng doanh thu thực thu
 */
public record RevenueReport(
        LocalDate from,
        LocalDate to,
        int invoiceCount,
        long roomRevenue,
        long serviceRevenue,
        long discount,
        long tax,
        long total) {
}
