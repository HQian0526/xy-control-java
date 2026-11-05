package com.example.springboottemplate.controller.esign;

import com.example.springboottemplate.annotation.OperLog;
import com.example.springboottemplate.annotation.OperTypes;
import com.example.springboottemplate.dto.Response;
import com.example.springboottemplate.entity.esign.EsignContractTemplate;
import com.example.springboottemplate.exception.BusinessException;
import com.example.springboottemplate.service.esign.EsignTemplateService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;

@Controller
@RequestMapping("/esign/template")
@Api(tags = "电子签合同模板")
public class EsignTemplateController {

    private final EsignTemplateService esignTemplateService;

    public EsignTemplateController(EsignTemplateService esignTemplateService) {
        this.esignTemplateService = esignTemplateService;
    }

    @GetMapping("/findTemplate")
    @ResponseBody
    @ApiOperation("查询合同模板")
    public Response findTemplate(EsignContractTemplate query, Integer pageNum, Integer pageSize,
                                 HttpServletRequest request) {
        return wrap(() -> esignTemplateService.findTemplate(query, pageNum, pageSize, request));
    }

    @PostMapping("/addTemplate")
    @ResponseBody
    @ApiOperation("新增合同模板")
    @OperLog(module = "合同模板", type = OperTypes.ADD)
    public Response addTemplate(@RequestBody EsignContractTemplate body, HttpServletRequest request) {
        return wrap(() -> esignTemplateService.addTemplate(body, request));
    }

    @PutMapping("/updateTemplate")
    @ResponseBody
    @ApiOperation("修改合同模板")
    @OperLog(module = "合同模板", type = OperTypes.UPDATE)
    public Response updateTemplate(@RequestBody EsignContractTemplate body, HttpServletRequest request) {
        return wrap(() -> esignTemplateService.updateTemplate(body, request));
    }

    @DeleteMapping("/deleteTemplate")
    @ResponseBody
    @ApiOperation("删除合同模板")
    @OperLog(module = "合同模板", type = OperTypes.DELETE)
    public Response deleteTemplate(@RequestBody List<Long> idList, HttpServletRequest request) {
        return wrap(() -> esignTemplateService.deleteTemplate(idList, request));
    }

    private Response wrap(SupplierWithEx supplier) {
        try {
            return supplier.get();
        } catch (BusinessException e) {
            return Response.fail(400, e.getMessage());
        } catch (Exception e) {
            return Response.fail("操作失败: " + e.getMessage());
        }
    }

    @FunctionalInterface
    private interface SupplierWithEx {
        Response get() throws Exception;
    }
}
