package vn.edu.hust.hotel.service;

import vn.edu.hust.hotel.exception.AccessDeniedException;
import vn.edu.hust.hotel.model.Permission;

/**
 * Nơi các service hỏi "người đang dùng chương trình có được làm việc này không" trước khi thay đổi dữ liệu.
 * Service chỉ biết interface này, không biết việc đăng nhập diễn ra thế nào.
 */
@FunctionalInterface
public interface AccessControl {

    /**
     * Cho đi tiếp nếu có quyền.
     *
     * @throws AccessDeniedException nếu chưa đăng nhập hoặc không có quyền
     */
    void require(Permission permission);
}
