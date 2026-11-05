package com.example.springboottemplate.serviceimpl.esign;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.example.springboottemplate.dto.Response;
import com.example.springboottemplate.entity.esign.EsignContractTemplate;
import com.example.springboottemplate.exception.BusinessException;
import com.example.springboottemplate.mapper.esign.EsignContractTemplateMapper;
import com.example.springboottemplate.service.esign.EsignTemplateService;
import com.example.springboottemplate.utils.LogicDeleteHelper;
import com.example.springboottemplate.utils.StoreAuthHelper;
import com.example.springboottemplate.utils.StoreAuthHelper.Operator;
import com.example.springboottemplate.utils.ValidateUtil;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class EsignTemplateServiceimpl implements EsignTemplateService {

    private final EsignContractTemplateMapper templateMapper;
    private final StoreAuthHelper storeAuthHelper;
    private final LogicDeleteHelper logicDeleteHelper;

    public EsignTemplateServiceimpl(EsignContractTemplateMapper templateMapper,
                                    StoreAuthHelper storeAuthHelper,
                                    LogicDeleteHelper logicDeleteHelper) {
        this.templateMapper = templateMapper;
        this.storeAuthHelper = storeAuthHelper;
        this.logicDeleteHelper = logicDeleteHelper;
    }

    @Override
    public Response findTemplate(EsignContractTemplate query, Integer pageNum, Integer pageSize,
                                 HttpServletRequest request) {
        storeAuthHelper.requireMerchantOrAdmin(request);
        if (query == null) {
            query = new EsignContractTemplate();
        }
        if (pageNum != null && pageSize != null) {
            PageHelper.startPage(pageNum, pageSize);
        }
        List<EsignContractTemplate> list = templateMapper.findTemplate(query);
        PageInfo<EsignContractTemplate> pageInfo = new PageInfo<>(list);
        Map<String, Object> data = new HashMap<>();
        data.put("list", pageInfo.getList());
        data.put("total", pageInfo.getTotal());
        data.put("pages", pageInfo.getPages());
        data.put("pageNum", pageInfo.getPageNum());
        data.put("pageSize", pageInfo.getPageSize());
        return new Response(200, data, "操作成功");
    }

    @Override
    public Response addTemplate(EsignContractTemplate body, HttpServletRequest request) {
        Operator operator = storeAuthHelper.requireAdmin(request);
        if (body == null || !StringUtils.hasText(body.getTemplateName())) {
            throw new BusinessException("模板名称不能为空");
        }
        if (body.getPartyType() == null) {
            body.setPartyType(1);
        }
        body.setId(IdWorker.getId());
        if (!StringUtils.hasText(body.getProvider())) {
            body.setProvider("local");
        }
        if (body.getStatus() == null) {
            body.setStatus(1);
        }
        body.setDeleted(0);
        body.setCreatedBy(operator.getUsername());
        body.setCreatedTime(new Date());
        templateMapper.insert(body);
        return Response.success(body);
    }

    @Override
    public Response updateTemplate(EsignContractTemplate body, HttpServletRequest request) {
        Operator operator = storeAuthHelper.requireAdmin(request);
        if (body == null || body.getId() == null) {
            throw new BusinessException("模板ID不能为空");
        }
        EsignContractTemplate exist = templateMapper.selectById(body.getId());
        if (exist == null) {
            throw new BusinessException("模板不存在");
        }
        body.setUpdateBy(operator.getUsername());
        body.setUpdateTime(new Date());
        templateMapper.updateById(body);
        return Response.success();
    }

    @Override
    public Response deleteTemplate(List<Long> idList, HttpServletRequest request) {
        storeAuthHelper.requireAdmin(request);
        if (ValidateUtil.isEmpty(idList)) {
            throw new BusinessException("ID列表不能为空");
        }
        logicDeleteHelper.deleteByIds("esign_contract_template", idList);
        return Response.success();
    }
}
