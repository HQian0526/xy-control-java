package com.example.springboottemplate.controller.esign;

import com.example.springboottemplate.annotation.OperLog;
import com.example.springboottemplate.annotation.OperTypes;
import com.example.springboottemplate.dto.Response;
import com.example.springboottemplate.entity.esign.EsignContract;
import com.example.springboottemplate.exception.BusinessException;
import com.example.springboottemplate.service.esign.EsignContractService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/esign/contract")
@Api(tags = "店铺电子合同")
public class EsignContractController {

    private final EsignContractService esignContractService;

    public EsignContractController(EsignContractService esignContractService) {
        this.esignContractService = esignContractService;
    }

    @GetMapping("/findContract")
    @ResponseBody
    @ApiOperation("分页查询合同")
    public Response findContract(EsignContract query, Integer pageNum, Integer pageSize, HttpServletRequest request) {
        return wrap(() -> esignContractService.findContract(query, pageNum, pageSize, request));
    }

    @PostMapping("/addContract")
    @ResponseBody
    @ApiOperation("新增合同草稿")
    @OperLog(module = "店铺合同", type = OperTypes.ADD)
    public Response addContract(@RequestBody EsignContract body, HttpServletRequest request) {
        return wrap(() -> esignContractService.addContract(body, request));
    }

    @PutMapping("/updateContract")
    @ResponseBody
    @ApiOperation("修改合同草稿")
    @OperLog(module = "店铺合同", type = OperTypes.UPDATE)
    public Response updateContract(@RequestBody EsignContract body, HttpServletRequest request) {
        return wrap(() -> esignContractService.updateContract(body, request));
    }

    @PostMapping("/previewContent")
    @ResponseBody
    @ApiOperation("按店铺信息填充正文变量，不落库")
    public Response previewContent(@RequestBody EsignContract body, HttpServletRequest request) {
        return wrap(() -> esignContractService.previewContent(body, request));
    }

    @DeleteMapping("/deleteContract")
    @ResponseBody
    @ApiOperation("删除草稿")
    @OperLog(module = "店铺合同", type = OperTypes.DELETE)
    public Response deleteContract(@RequestBody List<Long> idList, HttpServletRequest request) {
        return wrap(() -> esignContractService.deleteContract(idList, request));
    }

    @GetMapping("/detail/{contractNo}")
    @ResponseBody
    @ApiOperation("合同详情")
    public Response getDetail(@PathVariable String contractNo, HttpServletRequest request) {
        return wrap(() -> esignContractService.getDetail(contractNo, request));
    }

    @PostMapping("/initiate")
    @ResponseBody
    @ApiOperation("发起签署")
    @OperLog(module = "店铺合同", type = OperTypes.UPDATE)
    public Response initiate(@RequestBody Map<String, String> body, HttpServletRequest request) {
        String contractNo = body == null ? null : body.get("contractNo");
        return wrap(() -> esignContractService.initiate(contractNo, request));
    }

    @PostMapping("/platformSign")
    @ResponseBody
    @ApiOperation("平台完成签署（自动盖章失败时的 PC 内嵌签）")
    @OperLog(module = "店铺合同", type = OperTypes.UPDATE)
    public Response platformSign(@RequestBody Map<String, String> body, HttpServletRequest request) {
        String contractNo = body == null ? null : body.get("contractNo");
        return wrap(() -> esignContractService.completePlatformSign(contractNo, request));
    }

    @PostMapping("/void")
    @ResponseBody
    @ApiOperation("作废合同")
    @OperLog(module = "店铺合同", type = OperTypes.UPDATE)
    public Response voidContract(@RequestBody Map<String, String> body, HttpServletRequest request) {
        String contractNo = body == null ? null : body.get("contractNo");
        String reason = body == null ? null : body.get("reason");
        return wrap(() -> esignContractService.voidContract(contractNo, reason, request));
    }

    @GetMapping("/export")
    @ApiOperation("导出合同列表")
    public void export(EsignContract query, HttpServletRequest request, HttpServletResponse response) {
        try {
            esignContractService.export(query, request, response);
        } catch (BusinessException e) {
            writeJsonError(response, e.getMessage());
        } catch (Exception e) {
            writeJsonError(response, "导出失败: " + e.getMessage());
        }
    }

    @GetMapping("/file/{contractNo}")
    @ApiOperation("下载签署文件")
    public void downloadFile(@PathVariable String contractNo, HttpServletRequest request, HttpServletResponse response) {
        try {
            esignContractService.downloadFile(contractNo, request, response);
        } catch (BusinessException e) {
            writeJsonError(response, e.getMessage());
        } catch (Exception e) {
            writeJsonError(response, "下载失败: " + e.getMessage());
        }
    }

    @GetMapping("/my")
    @ResponseBody
    @ApiOperation("商家端合同列表")
    public Response myList(@RequestParam(required = false) String tab,
                           Integer pageNum, Integer pageSize, HttpServletRequest request) {
        return wrap(() -> esignContractService.myList(tab, pageNum, pageSize, request));
    }

    @GetMapping("/my/{contractNo}")
    @ResponseBody
    @ApiOperation("商家端合同详情")
    public Response myDetail(@PathVariable String contractNo, HttpServletRequest request) {
        return wrap(() -> esignContractService.myDetail(contractNo, request));
    }

    @PostMapping("/my/sign/{contractNo}/complete")
    @ResponseBody
    @ApiOperation("商家完成签署")
    @OperLog(module = "店铺合同", type = OperTypes.UPDATE)
    public Response myComplete(@PathVariable String contractNo,
                              @RequestBody(required = false) Map<String, String> body,
                              HttpServletRequest request) {
        String signImageUrl = body == null ? null : body.get("signImageUrl");
        return wrap(() -> esignContractService.myComplete(contractNo, signImageUrl, request));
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

    private void writeJsonError(HttpServletResponse response, String msg) {
        try {
            response.reset();
            response.setStatus(400);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":400,\"data\":null,\"msg\":\"" + msg.replace("\"", "'") + "\"}");
        } catch (Exception ignored) {
        }
    }

    @FunctionalInterface
    private interface SupplierWithEx {
        Response get() throws Exception;
    }
}
