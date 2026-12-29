package com.smartfurniture.dto.common;

/** Các quy tắc kiểm tra dữ liệu nhập, dùng chung cho nhiều DTO. */
public final class InputRules {

    public static final String USERNAME = "[A-Za-z0-9._]{4,50}";
    public static final String USERNAME_MESSAGE = "Tên đăng nhập từ 4 đến 50 ký tự, chỉ gồm chữ không dấu, số, dấu chấm và gạch dưới";

    // Chỉ nhận ký tự không dấu vì BCrypt giới hạn 72 byte, mà chữ có dấu chiếm nhiều hơn 1 byte
    public static final String PASSWORD = "[ -~]{8,72}";
    public static final String PASSWORD_MESSAGE = "Mật khẩu từ 8 đến 72 ký tự, không dùng chữ có dấu";

    public static final String PHONE = "0[0-9]{9}";
    public static final String PHONE_MESSAGE = "Số điện thoại gồm 10 chữ số, bắt đầu bằng 0";

    public static final String BANK_ACCOUNT = "[A-Za-z0-9]{4,30}";
    public static final String BANK_ACCOUNT_MESSAGE = "Số tài khoản từ 4 đến 30 ký tự, chỉ gồm chữ không dấu và số";

    public static final String NOT_BLANK = ".*\\S.*";
    public static final String NOT_BLANK_MESSAGE = "Không được để trống";

    public static final String VOUCHER_CODE = "[A-Z0-9_-]{3,30}";
    public static final String VOUCHER_CODE_MESSAGE = "Mã voucher từ 3 đến 30 ký tự, chỉ gồm chữ in hoa không dấu, số, gạch ngang và gạch dưới";

    public static final String CAMPAIGN_CODE = "[a-z0-9_-]{3,100}";
    public static final String CAMPAIGN_CODE_MESSAGE = "Mã chiến dịch từ 3 đến 100 ký tự, chỉ gồm chữ thường không dấu, số, gạch ngang và gạch dưới";

    private InputRules() {
    }
}
