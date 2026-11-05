package com.example.springboottemplate.mapper.esign;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.springboottemplate.entity.esign.EsignContractTemplate;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface EsignContractTemplateMapper extends BaseMapper<EsignContractTemplate> {
    List<EsignContractTemplate> findTemplate(EsignContractTemplate query);
}
