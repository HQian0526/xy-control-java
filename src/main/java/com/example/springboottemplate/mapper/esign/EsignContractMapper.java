package com.example.springboottemplate.mapper.esign;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.springboottemplate.entity.esign.EsignContract;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface EsignContractMapper extends BaseMapper<EsignContract> {
    List<EsignContract> findContract(EsignContract query);

    EsignContract selectByContractNo(@Param("contractNo") String contractNo);
}
