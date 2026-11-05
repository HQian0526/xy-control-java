package com.example.springboottemplate.enums;

public final class EsignStatuses {
    public static final int CONTRACT_DRAFT = 0;
    public static final int CONTRACT_PENDING = 1;
    public static final int CONTRACT_DONE = 2;
    public static final int CONTRACT_VOID = 3;

    public static final int STAGE_NONE = 0;
    public static final int STAGE_SIGNING = 1;
    public static final int STAGE_DONE = 2;
    public static final int STAGE_VOID = 3;

    public static final int SIGNER_PENDING = 0;
    public static final int SIGNER_SIGNED = 1;
    public static final int SIGNER_REJECT = 2;

    public static final int ROLE_PLATFORM = 1;
    public static final int ROLE_MERCHANT = 2;

    public static final int PARTY_PERSON = 1;
    public static final int PARTY_ENTERPRISE = 2;

    private EsignStatuses() {
    }

    public static String contractStatusLabel(Integer status) {
        if (status == null) return "";
        return switch (status) {
            case CONTRACT_DRAFT -> "草稿";
            case CONTRACT_PENDING -> "待签署";
            case CONTRACT_DONE -> "已完成";
            case CONTRACT_VOID -> "已作废";
            default -> String.valueOf(status);
        };
    }

    public static String signerStatusLabel(Integer status) {
        if (status == null) return "";
        return switch (status) {
            case SIGNER_PENDING -> "待签";
            case SIGNER_SIGNED -> "已签";
            case SIGNER_REJECT -> "已拒签";
            default -> String.valueOf(status);
        };
    }

    public static String displayStatus(Integer contractStatus, Integer platformSignStatus, Integer merchantSignStatus) {
        if (contractStatus == null) return "";
        if (contractStatus == CONTRACT_DRAFT) return "草稿";
        if (contractStatus == CONTRACT_VOID) return "已作废";
        if (contractStatus == CONTRACT_DONE) return "已完成";
        if (platformSignStatus == null || platformSignStatus == SIGNER_PENDING) return "待平台签署";
        if (merchantSignStatus == null || merchantSignStatus == SIGNER_PENDING) return "待商家签署";
        return "待签署";
    }
}
