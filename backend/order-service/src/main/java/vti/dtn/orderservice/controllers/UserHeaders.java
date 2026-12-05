package vti.dtn.orderservice.controllers;

/**
 * Hằng số header xác định user hiện tại (tạm thời, trước khi có auth-service).
 * TODO: thay bằng JWT (claim {@code sub} / {@code preferred_username}) khi thêm oauth2-resource-server.
 */
final class UserHeaders {
    static final String USER_ID = "X-User-Id";
    static final String USERNAME = "X-Username";

    private UserHeaders() {
    }

    /**
     * Trả về {@code username} nếu có giá trị; nếu bị thiếu hoặc rỗng thì dùng {@code userId} làm mặc định.
     *
     * @param username giá trị từ header {@code X-Username} (có thể {@code null})
     * @param userId   giá trị từ header {@code X-User-Id}
     * @return tên hiển thị của user
     */
    static String usernameOrDefault(String username, String userId) {
        return username == null || username.isBlank() ? userId : username;
    }
}
