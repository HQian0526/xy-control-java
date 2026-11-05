package com.example.springboottemplate.service.esign;

import com.example.springboottemplate.dto.Response;
import com.example.springboottemplate.entity.esign.EsignContractTemplate;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

public interface EsignTemplateService {
    Response findTemplate(EsignContractTemplate query, Integer pageNum, Integer pageSize, HttpServletRequest request);

    Response addTemplate(EsignContractTemplate body, HttpServletRequest request);

    Response updateTemplate(EsignContractTemplate body, HttpServletRequest request);

    Response deleteTemplate(List<Long> idList, HttpServletRequest request);
}
