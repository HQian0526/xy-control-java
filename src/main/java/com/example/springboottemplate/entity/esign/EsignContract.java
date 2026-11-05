package com.example.springboottemplate.entity.esign;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@TableName("esign_contract")
@ApiModel(description = "店铺电子合同")
public class EsignContract {
    @TableId(type = IdType.INPUT)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @ApiModelProperty("合同编号")
    private String contractNo;

    @ApiModelProperty("合同名称")
    private String contractName;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long templateId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long storeId;

    private String storeName;

    @ApiModelProperty("乙方签署身份 1个人 2企业")
    private Integer partyType;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "Asia/Shanghai")
    private Date startDate;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "Asia/Shanghai")
    private Date endDate;

    private BigDecimal totalAmount;
    private String remark;
    private String contentSnapshot;
    private String variablesJson;

    @ApiModelProperty("0草稿 1待签署 2已完成 3已作废")
    private Integer contractStatus;

    @ApiModelProperty("0未发起 1签署中 2已完成 3已作废")
    private Integer signStage;

    private String signProvider;
    private String signFlowId;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private Date signExpireAt;

    private String platformSignMode;
    private String signedFileUrl;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private Date signDate;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private Date pushTime;

    private Integer version;
    private String createdBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private Date createdTime;

    private String updateBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private Date updateTime;

    @TableLogic
    private Integer deleted;

    @TableField(exist = false)
    private String statusLabel;

    @TableField(exist = false)
    private String partyTypeLabel;

    @TableField(exist = false)
    private String platformSignStatusLabel;

    @TableField(exist = false)
    private String merchantSignStatusLabel;

    @TableField(exist = false)
    private Integer platformSignStatus;

    @TableField(exist = false)
    private Integer merchantSignStatus;

    @TableField(exist = false)
    private Integer mySignStatus;

    @TableField(exist = false)
    private Integer partyRole;

    @TableField(exist = false)
    private Boolean pushedOnly;

    @TableField(exist = false)
    private List<EsignContractSigner> signers;
}
