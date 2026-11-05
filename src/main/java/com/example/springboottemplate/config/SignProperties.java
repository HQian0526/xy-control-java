package com.example.springboottemplate.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "contract.sign")
public class SignProperties {
    private boolean enabled = true;
    /** 发起时平台自动确认签署；false 则需管理员在 PC 点一次平台签署 */
    private boolean autoSeal = true;
    private int expireDays = 7;
    private Platform platform = new Platform();

    @Data
    public static class Platform {
        private String companyName = "广州市星萤网络有限公司";
        private String creditCode = "";
        private String legalName = "";
        private String contactMobile = "";
    }
}
