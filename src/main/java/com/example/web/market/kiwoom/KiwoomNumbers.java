package com.example.web.market.kiwoom;

/** 키움 숫자 문자열 변환: "+70000" → 70000, "-000123" → -123, "" → null */
final class KiwoomNumbers {

    private KiwoomNumbers() {
    }

    static Double num(String s) {
        if (s == null) return null;
        String t = s.trim().replace(",", "").replace("+", "");
        if (t.isEmpty()) return null;
        try {
            return Double.parseDouble(t);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 가격 필드: 부호는 등락 방향 표시라서 절대값만 사용 */
    static Double price(String s) {
        Double v = num(s);
        return v == null ? null : Math.abs(v);
    }

    static Long count(String s) {
        Double v = num(s);
        return v == null ? null : Math.abs(v.longValue());
    }
}
