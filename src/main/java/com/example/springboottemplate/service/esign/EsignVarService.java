package com.example.springboottemplate.service.esign;

import com.example.springboottemplate.dto.Response;
import com.example.springboottemplate.entity.esign.EsignContractVar;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

public interface EsignVarService {
    Response findVar(EsignContractVar query, Integer pageNum, Integer pageSize, HttpServletRequest request);

    Response addVar(EsignContractVar body, HttpServletRequest request);

    Response updateVar(EsignContractVar body, HttpServletRequest request);

    Response deleteVar(List<Long> idList, HttpServletRequest request);
}
