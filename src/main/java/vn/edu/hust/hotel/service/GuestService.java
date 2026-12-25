package vn.edu.hust.hotel.service;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

import vn.edu.hust.hotel.exception.NotFoundException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.Guest;
import vn.edu.hust.hotel.model.Permission;
import vn.edu.hust.hotel.repository.GuestRepository;

/**
 * UC07 – Quản lý hồ sơ khách: thêm, sửa, tìm kiếm.
 */
public class GuestService {

    private static final Pattern ID_NUMBER = Pattern.compile("[A-Z0-9]{6,20}");
    private static final Pattern PHONE = Pattern.compile("\\+?[0-9]{8,15}");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    private final GuestRepository guests;
    private final AccessControl access;

    public GuestService(GuestRepository guests, AccessControl access) {
        this.guests = Objects.requireNonNull(guests);
        this.access = Objects.requireNonNull(access);
    }

    /**
     * Thêm khách mới. Họ tên và số giấy tờ (CCCD/hộ chiếu) là bắt buộc, số giấy tờ không được trùng.
     * Số điện thoại và email có thể bỏ trống, nhưng nếu có thì phải đúng định dạng.
     */
    public Guest addGuest(String fullName, String idNumber, String phone, String email, String nationality) {
        access.require(Permission.MANAGE_GUESTS);
        Guest guest = new Guest(guests.nextId(), null, null, null, null, null);
        applyFields(guest, fullName, idNumber, phone, email, nationality);
        guests.save(guest);
        return guest;
    }

    /** Sửa hồ sơ khách đã có, kiểm tra như khi thêm mới. */
    public Guest updateGuest(String id, String fullName, String idNumber, String phone, String email,
            String nationality) {
        access.require(Permission.MANAGE_GUESTS);
        Guest guest = getGuest(id);
        applyFields(guest, fullName, idNumber, phone, email, nationality);
        guests.save(guest);
        return guest;
    }

    public Guest getGuest(String id) {
        return guests.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy khách có mã " + id));
    }

    public List<Guest> listAll() {
        return guests.findAll();
    }

    /**
     * Tìm khách có họ tên chứa từ khóa (không phân biệt hoa thường, gõ có dấu hay không dấu đều được),
     * hoặc số điện thoại, số giấy tờ chứa từ khóa. Từ khóa rỗng trả về toàn bộ danh sách.
     */
    public List<Guest> search(String keyword) {
        String key = TextUtils.searchKey(keyword);
        if (key.isEmpty()) {
            return listAll();
        }
        String phoneKey = normalizePhone(keyword);
        String digits = phoneKey.matches("\\+?[0-9]+") ? phoneKey : "";
        String idKey = TextUtils.clean(keyword).replace(" ", "").toUpperCase(Locale.ROOT);
        return guests.findAll().stream()
                .filter(g -> TextUtils.searchKey(g.getFullName()).contains(key)
                        || (!digits.isEmpty() && normalizePhone(g.getPhone()).contains(digits))
                        || g.getIdNumber().toUpperCase(Locale.ROOT).contains(idKey))
                .toList();
    }

    private void applyFields(Guest guest, String fullName, String idNumber, String phone, String email,
            String nationality) {
        String name = TextUtils.required(fullName, "Họ tên khách");
        String idNo = TextUtils.required(idNumber, "Số giấy tờ (CCCD/hộ chiếu)").replace(" ", "")
                .toUpperCase(Locale.ROOT);
        if (!ID_NUMBER.matcher(idNo).matches()) {
            throw new ValidationException("Số giấy tờ chỉ gồm chữ và số, dài 6 đến 20 ký tự, đang là '" + idNo + "'");
        }
        boolean duplicated = guests.findAll().stream()
                .anyMatch(g -> !g.getId().equals(guest.getId()) && g.getIdNumber().equalsIgnoreCase(idNo));
        if (duplicated) {
            throw new ValidationException("Số giấy tờ " + idNo + " đã thuộc về một khách khác");
        }

        String phoneValue = normalizePhone(phone);
        if (!phoneValue.isEmpty() && !PHONE.matcher(phoneValue).matches()) {
            throw new ValidationException("Số điện thoại không hợp lệ: '" + TextUtils.clean(phone) + "'");
        }
        String emailValue = TextUtils.clean(email);
        if (!emailValue.isEmpty() && !EMAIL.matcher(emailValue).matches()) {
            throw new ValidationException("Email không hợp lệ: '" + emailValue + "'");
        }

        guest.setFullName(name);
        guest.setIdNumber(idNo);
        guest.setPhone(phoneValue);
        guest.setEmail(emailValue);
        guest.setNationality(TextUtils.clean(nationality));
    }

    /** Bỏ khoảng trắng, dấu chấm, gạch ngang và ngoặc mà người dùng hay gõ trong số điện thoại. */
    private static String normalizePhone(String phone) {
        return phone == null ? "" : phone.replaceAll("[\\s.\\-()]", "");
    }
}
