package com.example.springboottemplate.mapper.esign;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.springboottemplate.entity.esign.EsignContractVar;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface EsignContractVarMapper extends BaseMapper<EsignContractVar> {
    List<EsignContractVar> findVar(EsignContractVar query);
}
