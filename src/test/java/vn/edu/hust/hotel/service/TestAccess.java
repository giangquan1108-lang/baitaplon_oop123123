package vn.edu.hust.hotel.service;

/**
 * Cho phép mọi thao tác, dùng trong các test không bàn đến phân quyền.
 */
final class TestAccess {

    static final AccessControl ALLOW_ALL = permission -> {
    };

    private TestAccess() {
    }
}
