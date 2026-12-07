package com.campus.student.common.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * 身份证工具：18 位校验位算法、生日与性别推导、脱敏。
 *
 * 「身份证可空」不等于「不校验」——只要填了就必须过校验，
 * 否则库里会混进校验位错、带空格的脏数据，后期清洗极麻烦。
 */
public final class IdCardUtil {

    private IdCardUtil() {}

    /** 加权因子与校验码表（GB 11643-1999） */
    private static final int[] WEIGHT = {7, 9, 10, 5, 8, 4, 2, 1, 6, 3, 7, 9, 10, 5, 8, 4, 2};
    private static final char[] CHECK_CODE = {'1', '0', 'X', '9', '8', '7', '6', '5', '4', '3', '2'};

    public static boolean isBlank(String idCard) {
        return idCard == null || idCard.trim().isEmpty();
    }

    /**
     * 校验 18 位身份证。
     * 空值由调用方决定是否允许，这里只判「非空时的合法性」。
     */
    public static boolean isValid(String idCard) {
        if (isBlank(idCard)) {
            return false;
        }
        String s = idCard.trim().toUpperCase();
        if (!s.matches("\\d{17}[\\dX]")) {
            return false;
        }

        // 校验位
        int sum = 0;
        for (int i = 0; i < 17; i++) {
            sum += (s.charAt(i) - '0') * WEIGHT[i];
        }
        if (s.charAt(17) != CHECK_CODE[sum % 11]) {
            return false;
        }

        // 出生日期必须真实存在（防 20260231 这种）
        LocalDate birth = parseBirthday(s);
        return birth != null
                && !birth.isAfter(LocalDate.now())
                && birth.getYear() >= 1900;
    }

    /** 取出生日期（第 7-14 位），格式非法返回 null */
    public static LocalDate parseBirthday(String idCard) {
        if (isBlank(idCard) || idCard.length() < 14) {
            return null;
        }
        try {
            return LocalDate.parse(idCard.trim().substring(6, 14),
                    DateTimeFormatter.ofPattern("yyyyMMdd"));
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** 取性别：第 17 位奇数为男(1)、偶数为女(2)；无法判断返回 null */
    public static Integer parseGender(String idCard) {
        if (isBlank(idCard) || idCard.length() < 17) {
            return null;
        }
        char c = idCard.trim().charAt(16);
        if (c < '0' || c > '9') {
            return null;
        }
        return ((c - '0') % 2 == 1) ? 1 : 2;
    }

    /** 脱敏：保留前 4 后 4，中间用 * 替换 */
    public static String mask(String idCard) {
        if (isBlank(idCard)) {
            return null;
        }
        String s = idCard.trim();
        if (s.length() <= 8) {
            return "****";
        }
        return s.substring(0, 4) + "**********" + s.substring(s.length() - 4);
    }

    /** 手机号脱敏：保留前 3 后 4 */
    public static String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
