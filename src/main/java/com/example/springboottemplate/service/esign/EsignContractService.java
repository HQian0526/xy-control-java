package com.example.springboottemplate.service.esign;

import com.example.springboottemplate.dto.Response;
import com.example.springboottemplate.entity.esign.EsignContract;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.List;

public interface EsignContractService {
    Response findContract(EsignContract query, Integer pageNum, Integer pageSize, HttpServletRequest request);

    Response addContract(EsignContract body, HttpServletRequest request);

    Response updateContract(EsignContract body, HttpServletRequest request);

    Response previewContent(EsignContract body, HttpServletRequest request);

    Response deleteContract(List<Long> idList, HttpServletRequest request);

    Response getDetail(String contractNo, HttpServletRequest request);

    Response initiate(String contractNo, HttpServletRequest request);

    Response completePlatformSign(String contractNo, HttpServletRequest request);

    Response voidContract(String contractNo, String reason, HttpServletRequest request);

    void export(EsignContract query, HttpServletRequest request, HttpServletResponse response);

    void downloadFile(String contractNo, HttpServletRequest request, HttpServletResponse response);

    Response myList(String tab, Integer pageNum, Integer pageSize, HttpServletRequest request);

    Response myDetail(String contractNo, HttpServletRequest request);

    Response myComplete(String contractNo, String signImageUrl, HttpServletRequest request);
}
