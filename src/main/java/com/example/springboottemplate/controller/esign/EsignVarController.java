package com.example.springboottemplate.controller.esign;

import com.example.springboottemplate.annotation.OperLog;
import com.example.springboottemplate.annotation.OperTypes;
import com.example.springboottemplate.dto.Response;
import com.example.springboottemplate.entity.esign.EsignContractVar;
import com.example.springboottemplate.exception.BusinessException;
import com.example.springboottemplate.service.esign.EsignVarService;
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
@RequestMapping("/esign/var")
@Api(tags = "电子签合同变量")
public class EsignVarController {

    private final EsignVarService esignVarService;

    public EsignVarController(EsignVarService esignVarService) {
        this.esignVarService = esignVarService;
    }

    @GetMapping("/findVar")
    @ResponseBody
    @ApiOperation("查询合同变量")
    public Response findVar(EsignContractVar query, Integer pageNum, Integer pageSize,
                            HttpServletRequest request) {
        return wrap(() -> esignVarService.findVar(query, pageNum, pageSize, request));
    }

    @PostMapping("/addVar")
    @ResponseBody
    @ApiOperation("新增合同变量")
    @OperLog(module = "合同变量", type = OperTypes.ADD)
    public Response addVar(@RequestBody EsignContractVar body, HttpServletRequest request) {
        return wrap(() -> esignVarService.addVar(body, request));
    }

    @PutMapping("/updateVar")
    @ResponseBody
    @ApiOperation("修改合同变量")
    @OperLog(module = "合同变量", type = OperTypes.UPDATE)
    public Response updateVar(@RequestBody EsignContractVar body, HttpServletRequest request) {
        return wrap(() -> esignVarService.updateVar(body, request));
    }

    @DeleteMapping("/deleteVar")
    @ResponseBody
    @ApiOperation("删除合同变量")
    @OperLog(module = "合同变量", type = OperTypes.DELETE)
    public Response deleteVar(@RequestBody List<Long> idList, HttpServletRequest request) {
        return wrap(() -> esignVarService.deleteVar(idList, request));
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
