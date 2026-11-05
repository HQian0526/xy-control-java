package com.example.springboottemplate.serviceimpl.esign;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.example.springboottemplate.dto.Response;
import com.example.springboottemplate.entity.esign.EsignContractVar;
import com.example.springboottemplate.exception.BusinessException;
import com.example.springboottemplate.mapper.esign.EsignContractVarMapper;
import com.example.springboottemplate.service.esign.EsignVarService;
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
import java.util.regex.Pattern;

@Service
@Transactional
public class EsignVarServiceimpl implements EsignVarService {

    private static final Pattern VAR_KEY = Pattern.compile("^[A-Za-z][A-Za-z0-9_]{0,63}$");

    private final EsignContractVarMapper varMapper;
    private final StoreAuthHelper storeAuthHelper;
    private final LogicDeleteHelper logicDeleteHelper;

    public EsignVarServiceimpl(EsignContractVarMapper varMapper,
                               StoreAuthHelper storeAuthHelper,
                               LogicDeleteHelper logicDeleteHelper) {
        this.varMapper = varMapper;
        this.storeAuthHelper = storeAuthHelper;
        this.logicDeleteHelper = logicDeleteHelper;
    }

    @Override
    public Response findVar(EsignContractVar query, Integer pageNum, Integer pageSize,
                            HttpServletRequest request) {
        storeAuthHelper.requireMerchantOrAdmin(request);
        if (query == null) {
            query = new EsignContractVar();
        }
        if (pageNum != null && pageSize != null) {
            PageHelper.startPage(pageNum, pageSize);
        }
        List<EsignContractVar> list = varMapper.findVar(query);
        for (EsignContractVar item : list) {
            fillLabel(item);
        }
        PageInfo<EsignContractVar> pageInfo = new PageInfo<>(list);
        Map<String, Object> data = new HashMap<>();
        data.put("list", pageInfo.getList());
        data.put("total", pageInfo.getTotal());
        data.put("pages", pageInfo.getPages());
        data.put("pageNum", pageInfo.getPageNum());
        data.put("pageSize", pageInfo.getPageSize());
        return new Response(200, data, "操作成功");
    }

    @Override
    public Response addVar(EsignContractVar body, HttpServletRequest request) {
        Operator operator = storeAuthHelper.requireAdmin(request);
        if (body == null || !StringUtils.hasText(body.getVarKey()) || !StringUtils.hasText(body.getVarLabel())) {
            throw new BusinessException("变量标识和名称不能为空");
        }
        String key = body.getVarKey().trim();
        if (!VAR_KEY.matcher(key).matches()) {
            throw new BusinessException("变量标识需以字母开头，仅含字母数字下划线");
        }
        if (existsKey(key, null)) {
            throw new BusinessException("变量标识已存在");
        }
        body.setId(IdWorker.getId());
        body.setVarKey(key);
        body.setVarLabel(body.getVarLabel().trim());
        body.setSourceType(2);
        body.setSourceField(null);
        body.setBuiltin(0);
        if (body.getSort() == null) {
            body.setSort(0);
        }
        if (body.getStatus() == null) {
            body.setStatus(1);
        }
        body.setDeleted(0);
        body.setCreatedBy(operator.getUsername());
        body.setCreatedTime(new Date());
        varMapper.insert(body);
        fillLabel(body);
        return Response.success(body);
    }

    @Override
    public Response updateVar(EsignContractVar body, HttpServletRequest request) {
        Operator operator = storeAuthHelper.requireAdmin(request);
        if (body == null || body.getId() == null) {
            throw new BusinessException("变量ID不能为空");
        }
        EsignContractVar exist = varMapper.selectById(body.getId());
        if (exist == null) {
            throw new BusinessException("变量不存在");
        }
        boolean builtin = exist.getBuiltin() != null && exist.getBuiltin() == 1;
        if (builtin) {
            body.setVarKey(exist.getVarKey());
            body.setSourceType(exist.getSourceType());
            body.setSourceField(exist.getSourceField());
            body.setBuiltin(1);
        } else {
            if (!StringUtils.hasText(body.getVarKey())) {
                throw new BusinessException("变量标识不能为空");
            }
            String key = body.getVarKey().trim();
            if (!VAR_KEY.matcher(key).matches()) {
                throw new BusinessException("变量标识需以字母开头，仅含字母数字下划线");
            }
            if (existsKey(key, exist.getId())) {
                throw new BusinessException("变量标识已存在");
            }
            body.setVarKey(key);
            body.setSourceType(2);
            body.setSourceField(null);
            body.setBuiltin(0);
        }
        if (!StringUtils.hasText(body.getVarLabel())) {
            throw new BusinessException("变量名称不能为空");
        }
        body.setVarLabel(body.getVarLabel().trim());
        body.setUpdateBy(operator.getUsername());
        body.setUpdateTime(new Date());
        varMapper.updateById(body);
        return Response.success();
    }

    @Override
    public Response deleteVar(List<Long> idList, HttpServletRequest request) {
        storeAuthHelper.requireAdmin(request);
        if (ValidateUtil.isEmpty(idList)) {
            throw new BusinessException("ID列表不能为空");
        }
        for (Long id : idList) {
            EsignContractVar exist = varMapper.selectById(id);
            if (exist != null && exist.getBuiltin() != null && exist.getBuiltin() == 1) {
                throw new BusinessException("内置变量不能删除：" + exist.getVarLabel());
            }
        }
        logicDeleteHelper.deleteByIds("esign_contract_var", idList);
        return Response.success();
    }

    private boolean existsKey(String varKey, Long excludeId) {
        EsignContractVar query = new EsignContractVar();
        List<EsignContractVar> list = varMapper.findVar(query);
        for (EsignContractVar item : list) {
            if (varKey.equalsIgnoreCase(item.getVarKey())
                    && (excludeId == null || !excludeId.equals(item.getId()))) {
                return true;
            }
        }
        return false;
    }

    private void fillLabel(EsignContractVar item) {
        if (item.getSourceType() != null && item.getSourceType() == 1) {
            item.setSourceTypeLabel("系统");
        } else {
            item.setSourceTypeLabel("自定义");
        }
    }
}
