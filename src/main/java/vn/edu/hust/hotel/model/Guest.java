package vn.edu.hust.hotel.model;

import java.util.Objects;

/**
 * Hồ sơ khách hàng.
 */
public class Guest {

    private final String id;
    private String fullName;
    private String idNumber;
    private String phone;
    private String email;
    private String nationality;

    public Guest(String id, String fullName, String idNumber, String phone, String email, String nationality) {
        this.id = Objects.requireNonNull(id, "id");
        this.fullName = fullName;
        this.idNumber = idNumber;
        this.phone = phone;
        this.email = email;
        this.nationality = nationality;
    }

    public String getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    /** Số CCCD hoặc hộ chiếu. */
    public String getIdNumber() {
        return idNumber;
    }

    public void setIdNumber(String idNumber) {
        this.idNumber = idNumber;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getNationality() {
        return nationality;
    }

    public void setNationality(String nationality) {
        this.nationality = nationality;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Guest other)) {
            return false;
        }
        return id.equals(other.id)
                && Objects.equals(fullName, other.fullName)
                && Objects.equals(idNumber, other.idNumber)
                && Objects.equals(phone, other.phone)
                && Objects.equals(email, other.email)
                && Objects.equals(nationality, other.nationality);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, fullName, idNumber, phone, email, nationality);
    }

    @Override
    public String toString() {
        return id + " - " + fullName;
    }
}
