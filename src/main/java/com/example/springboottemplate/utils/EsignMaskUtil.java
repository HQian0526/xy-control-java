package com.example.springboottemplate.utils;

import org.springframework.util.StringUtils;

public final class EsignMaskUtil {
    private EsignMaskUtil() {
    }

    public static String maskMobile(String mobile) {
        if (!StringUtils.hasText(mobile) || mobile.length() < 7) {
            return mobile;
        }
        return mobile.substring(0, 3) + "****" + mobile.substring(mobile.length() - 4);
    }

    public static String maskIdNo(String idNo) {
        if (!StringUtils.hasText(idNo) || idNo.length() < 8) {
            return idNo;
        }
        return idNo.substring(0, 4) + "**********" + idNo.substring(idNo.length() - 4);
    }
}
