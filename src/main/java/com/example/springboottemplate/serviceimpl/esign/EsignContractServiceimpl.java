package com.example.springboottemplate.serviceimpl.esign;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.example.springboottemplate.config.SignProperties;
import com.example.springboottemplate.dto.Response;
import com.example.springboottemplate.entity.Store;
import com.example.springboottemplate.entity.esign.EsignContract;
import com.example.springboottemplate.entity.esign.EsignContractEvent;
import com.example.springboottemplate.entity.esign.EsignContractSigner;
import com.example.springboottemplate.entity.esign.EsignContractTemplate;
import com.example.springboottemplate.entity.esign.EsignContractVar;
import com.example.springboottemplate.enums.EsignStatuses;
import com.example.springboottemplate.exception.BusinessException;
import com.example.springboottemplate.mapper.StoreMapper;
import com.example.springboottemplate.mapper.esign.EsignContractEventMapper;
import com.example.springboottemplate.mapper.esign.EsignContractMapper;
import com.example.springboottemplate.mapper.esign.EsignContractSignerMapper;
import com.example.springboottemplate.mapper.esign.EsignContractTemplateMapper;
import com.example.springboottemplate.mapper.esign.EsignContractVarMapper;
import com.example.springboottemplate.service.CosService;
import com.example.springboottemplate.service.esign.EsignContractService;
import com.example.springboottemplate.utils.EsignMaskUtil;
import com.example.springboottemplate.utils.LogicDeleteHelper;
import com.example.springboottemplate.utils.StoreAuthHelper;
import com.example.springboottemplate.utils.StoreAuthHelper.Operator;
import com.example.springboottemplate.utils.ValidateUtil;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class EsignContractServiceimpl implements EsignContractService {
    private static final Logger log = LoggerFactory.getLogger(EsignContractServiceimpl.class);

    private final EsignContractMapper contractMapper;
    private final EsignContractSignerMapper signerMapper;
    private final EsignContractEventMapper eventMapper;
    private final EsignContractTemplateMapper templateMapper;
    private final EsignContractVarMapper varMapper;
    private final StoreMapper storeMapper;
    private final StoreAuthHelper storeAuthHelper;
    private final LogicDeleteHelper logicDeleteHelper;
    private final SignProperties signProperties;
    private final CosService cosService;

    public EsignContractServiceimpl(EsignContractMapper contractMapper,
                                    EsignContractSignerMapper signerMapper,
                                    EsignContractEventMapper eventMapper,
                                    EsignContractTemplateMapper templateMapper,
                                    EsignContractVarMapper varMapper,
                                    StoreMapper storeMapper,
                                    StoreAuthHelper storeAuthHelper,
                                    LogicDeleteHelper logicDeleteHelper,
                                    SignProperties signProperties,
                                    CosService cosService) {
        this.contractMapper = contractMapper;
        this.signerMapper = signerMapper;
        this.eventMapper = eventMapper;
        this.templateMapper = templateMapper;
        this.varMapper = varMapper;
        this.storeMapper = storeMapper;
        this.storeAuthHelper = storeAuthHelper;
        this.logicDeleteHelper = logicDeleteHelper;
        this.signProperties = signProperties;
        this.cosService = cosService;
    }

    @Override
    public Response findContract(EsignContract query, Integer pageNum, Integer pageSize, HttpServletRequest request) {
        Operator operator = storeAuthHelper.requireMerchantOrAdmin(request);
        if (query == null) {
            query = new EsignContract();
        }
        Long storeId = storeAuthHelper.applyListStoreScope(operator, query.getStoreId());
        if (operator.isMerchant() && storeId == null) {
            return pageResponse(List.of(), pageNum, pageSize);
        }
        query.setStoreId(storeId);
        if (pageNum != null && pageSize != null) {
            PageHelper.startPage(pageNum, pageSize);
        }
        List<EsignContract> list = contractMapper.findContract(query);
        for (EsignContract item : list) {
            fillSignerSummary(item, false);
        }
        return pageResponse(list, pageNum, pageSize);
    }

    @Override
    public Response addContract(EsignContract body, HttpServletRequest request) {
        Operator operator = storeAuthHelper.requireAdmin(request);
        if (body == null || !StringUtils.hasText(body.getContractName())) {
            throw new BusinessException("合同名称不能为空");
        }
        if (body.getStoreId() == null) {
            throw new BusinessException("请选择店铺");
        }
        Store store = requireStore(body.getStoreId());
        EsignContractTemplate template = lookupTemplate(body.getTemplateId());
        if (template == null && !StringUtils.hasText(body.getContentSnapshot())) {
            throw new BusinessException("请选择合同模板或直接填写合同正文");
        }
        Date now = new Date();
        body.setId(IdWorker.getId());
        body.setContractNo(generateContractNo());
        body.setStoreName(store.getStoreName());
        if (template != null) {
            body.setTemplateId(template.getId());
            body.setPartyType(template.getPartyType());
        } else if (body.getPartyType() == null) {
            body.setPartyType(EsignStatuses.PARTY_PERSON);
        }
        body.setContractStatus(EsignStatuses.CONTRACT_DRAFT);
        body.setSignStage(EsignStatuses.STAGE_NONE);
        body.setDeleted(0);
        body.setVersion(0);
        body.setCreatedBy(operator.getUsername());
        body.setCreatedTime(now);
        fillContentSnapshot(body, store, template);
        if (!StringUtils.hasText(body.getContentSnapshot())) {
            throw new BusinessException("合同正文不能为空");
        }
        contractMapper.insert(body);
        replaceSigners(body, store);
        return Response.success(body);
    }

    @Override
    public Response updateContract(EsignContract body, HttpServletRequest request) {
        Operator operator = storeAuthHelper.requireAdmin(request);
        if (body == null || !StringUtils.hasText(body.getContractNo())) {
            throw new BusinessException("合同编号不能为空");
        }
        EsignContract exist = requireContract(body.getContractNo());
        if (exist.getContractStatus() != null && exist.getContractStatus() != EsignStatuses.CONTRACT_DRAFT) {
            throw new BusinessException("仅草稿可修改");
        }
        if (body.getStoreId() != null) {
            exist.setStoreId(body.getStoreId());
        }
        Store store = requireStore(exist.getStoreId());
        if (StringUtils.hasText(body.getContractName())) {
            exist.setContractName(body.getContractName());
        }
        if (body.getTemplateId() != null) {
            exist.setTemplateId(body.getTemplateId());
        }
        if (body.getPartyType() != null) {
            exist.setPartyType(body.getPartyType());
        }
        if (body.getStartDate() != null) {
            exist.setStartDate(body.getStartDate());
        }
        if (body.getEndDate() != null) {
            exist.setEndDate(body.getEndDate());
        }
        if (body.getTotalAmount() != null) {
            exist.setTotalAmount(body.getTotalAmount());
        }
        exist.setRemark(body.getRemark());
        if (body.getContentSnapshot() != null) {
            exist.setContentSnapshot(body.getContentSnapshot());
        }
        if (body.getVariablesJson() != null) {
            exist.setVariablesJson(body.getVariablesJson());
        }
        EsignContractTemplate template = lookupTemplate(exist.getTemplateId());
        if (template != null) {
            exist.setTemplateId(template.getId());
            exist.setPartyType(template.getPartyType());
        } else if (exist.getPartyType() == null) {
            exist.setPartyType(EsignStatuses.PARTY_PERSON);
        }
        exist.setStoreName(store.getStoreName());
        exist.setUpdateBy(operator.getUsername());
        exist.setUpdateTime(new Date());
        fillContentSnapshot(exist, store, template);
        if (!StringUtils.hasText(exist.getContentSnapshot())) {
            throw new BusinessException("合同正文不能为空");
        }
        contractMapper.updateById(exist);
        replaceSigners(exist, store);
        return Response.success(exist);
    }

    @Override
    public Response deleteContract(List<Long> idList, HttpServletRequest request) {
        storeAuthHelper.requireAdmin(request);
        if (ValidateUtil.isEmpty(idList)) {
            throw new BusinessException("ID列表不能为空");
        }
        for (Long id : idList) {
            EsignContract exist = contractMapper.selectById(id);
            if (exist != null && exist.getContractStatus() != null
                    && exist.getContractStatus() != EsignStatuses.CONTRACT_DRAFT) {
                throw new BusinessException("仅草稿可删除");
            }
        }
        logicDeleteHelper.deleteByIds("esign_contract", idList);
        return Response.success();
    }

    @Override
    public Response getDetail(String contractNo, HttpServletRequest request) {
        Operator operator = storeAuthHelper.requireMerchantOrAdmin(request);
        EsignContract contract = requireContract(contractNo);
        if (!operator.isAdmin()) {
            storeAuthHelper.assertCanWriteStore(operator, contract.getStoreId());
        }
        fillSignerSummary(contract, true);
        return Response.success(contract);
    }

    @Override
    public Response previewContent(EsignContract body, HttpServletRequest request) {
        storeAuthHelper.requireAdmin(request);
        if (body == null || body.getStoreId() == null) {
            throw new BusinessException("请选择店铺");
        }
        Store store = requireStore(body.getStoreId());
        EsignContractTemplate template = lookupTemplate(body.getTemplateId());
        fillContentSnapshot(body, store, template);
        if (!StringUtils.hasText(body.getContentSnapshot())) {
            throw new BusinessException("请选择合同模板或先填写合同正文");
        }
        Map<String, Object> data = new HashMap<>();
        data.put("content", body.getContentSnapshot());
        data.put("variablesJson", body.getVariablesJson());
        return Response.success(data);
    }

    @Override
    public Response initiate(String contractNo, HttpServletRequest request) {
        Operator operator = storeAuthHelper.requireAdmin(request);
        EsignContract contract = requireContract(contractNo);
        if (contract.getContractStatus() != null && contract.getContractStatus() == EsignStatuses.CONTRACT_VOID) {
            throw new BusinessException("已作废的合同不能发起");
        }
        if (contract.getContractStatus() != null && contract.getContractStatus() == EsignStatuses.CONTRACT_DONE) {
            throw new BusinessException("合同已完成签署");
        }
        if (contract.getSignStage() != null && contract.getSignStage() == EsignStatuses.STAGE_SIGNING
                && StringUtils.hasText(contract.getSignFlowId())) {
            fillSignerSummary(contract, true);
            Map<String, Object> exists = new HashMap<>();
            exists.put("flowId", contract.getSignFlowId());
            exists.put("platformAutoSealed", contract.getPlatformSignStatus() != null
                    && contract.getPlatformSignStatus() == EsignStatuses.SIGNER_SIGNED);
            exists.put("message", "签署流程已存在");
            exists.put("contractNo", contract.getContractNo());
            exists.put("detail", contract);
            return Response.success(exists);
        }
        Store store = requireStore(contract.getStoreId());
        EsignContractTemplate template = lookupTemplate(contract.getTemplateId());
        fillContentSnapshot(contract, store, template);
        if (!StringUtils.hasText(contract.getContentSnapshot())) {
            throw new BusinessException("合同正文不能为空，请先在草稿中填写");
        }
        List<EsignContractSigner> signers = listSigners(contract.getContractNo());
        if (signers.isEmpty()) {
            replaceSigners(contract, store);
            signers = listSigners(contract.getContractNo());
        }
        Date now = new Date();
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, Math.max(signProperties.getExpireDays(), 1));
        boolean autoSeal = signProperties.isAutoSeal();
        String flowId = "LOCAL" + IdWorker.getId();
        contract.setSignProvider("local");
        contract.setSignFlowId(flowId);
        contract.setSignExpireAt(cal.getTime());
        contract.setContractStatus(EsignStatuses.CONTRACT_PENDING);
        contract.setSignStage(EsignStatuses.STAGE_SIGNING);
        contract.setPlatformSignMode(autoSeal ? "auto" : "manual");
        contract.setUpdateBy(operator.getUsername());
        contract.setUpdateTime(now);
        if (autoSeal) {
            markSignerSigned(signers, EsignStatuses.ROLE_PLATFORM, now);
            contract.setPushTime(now);
        }
        contractMapper.updateById(contract);
        Map<String, Object> data = new HashMap<>();
        data.put("flowId", flowId);
        data.put("platformAutoSealed", autoSeal);
        data.put("message", autoSeal ? "平台已确认签署，已推送给商家" : "请管理员在本页完成平台签署");
        data.put("contractNo", contract.getContractNo());
        fillSignerSummary(contract, true);
        data.put("detail", contract);
        saveEvent(contract.getContractNo(), flowId, "local",
                "FLOW_CREATED", "local:" + flowId + ":FLOW_CREATED", null);
        return Response.success(data);
    }

    @Override
    public Response completePlatformSign(String contractNo, HttpServletRequest request) {
        Operator operator = storeAuthHelper.requireAdmin(request);
        EsignContract contract = requireContract(contractNo);
        if (contract.getSignStage() == null || contract.getSignStage() != EsignStatuses.STAGE_SIGNING) {
            throw new BusinessException("当前合同未在签署中");
        }
        List<EsignContractSigner> signers = listSigners(contract.getContractNo());
        EsignContractSigner platform = findSigner(signers, EsignStatuses.ROLE_PLATFORM);
        if (platform != null && platform.getSignStatus() != null && platform.getSignStatus() == EsignStatuses.SIGNER_SIGNED) {
            fillSignerSummary(contract, true);
            return Response.success(contract);
        }
        Date now = new Date();
        markSignerSigned(signers, EsignStatuses.ROLE_PLATFORM, now);
        if (contract.getPushTime() == null) {
            contract.setPushTime(now);
        }
        contract.setUpdateBy(operator.getUsername());
        contract.setUpdateTime(now);
        maybeComplete(contract, signers, now);
        contractMapper.updateById(contract);
        fillSignerSummary(contract, true);
        return Response.success(contract);
    }

    @Override
    public Response voidContract(String contractNo, String reason, HttpServletRequest request) {
        Operator operator = storeAuthHelper.requireAdmin(request);
        EsignContract contract = requireContract(contractNo);
        if (contract.getContractStatus() != null && contract.getContractStatus() == EsignStatuses.CONTRACT_DONE) {
            throw new BusinessException("已完成的合同请走线下补充协议，不能直接作废");
        }
        Date now = new Date();
        contract.setContractStatus(EsignStatuses.CONTRACT_VOID);
        contract.setSignStage(EsignStatuses.STAGE_VOID);
        contract.setRemark(appendRemark(contract.getRemark(), reason));
        contract.setUpdateBy(operator.getUsername());
        contract.setUpdateTime(now);
        contractMapper.updateById(contract);
        return Response.success();
    }

    @Override
    public void export(EsignContract query, HttpServletRequest request, HttpServletResponse response) {
        Operator operator = storeAuthHelper.requireMerchantOrAdmin(request);
        if (query == null) {
            query = new EsignContract();
        }
        Long storeId = storeAuthHelper.applyListStoreScope(operator, query.getStoreId());
        if (operator.isMerchant() && storeId == null) {
            writeCsv(response, List.of());
            return;
        }
        query.setStoreId(storeId);
        List<EsignContract> list = contractMapper.findContract(query);
        if (list.size() > 5000) {
            throw new BusinessException("导出超过5000条，请缩小筛选范围");
        }
        for (EsignContract item : list) {
            fillSignerSummary(item, false);
        }
        writeCsv(response, list);
    }

    @Override
    public void downloadFile(String contractNo, HttpServletRequest request, HttpServletResponse response) {
        Operator operator = storeAuthHelper.requireMerchantOrAdmin(request);
        EsignContract contract = requireContract(contractNo);
        if (!operator.isAdmin()) {
            storeAuthHelper.assertCanWriteStore(operator, contract.getStoreId());
        }
        byte[] bytes = buildSignedFile(contract);
        writeDownload(response, bytes, contract.getContractNo() + ".txt", "text/plain;charset=UTF-8");
    }

    @Override
    public Response myList(String tab, Integer pageNum, Integer pageSize, HttpServletRequest request) {
        Operator operator = storeAuthHelper.requireMerchantOrAdmin(request);
        Long storeId = storeAuthHelper.resolveCurrentOwnedStoreId(
                operator.getUserId(), operator.getHeaderStoreId());
        if (storeId == null) {
            throw new BusinessException("当前账号未绑定店铺");
        }
        EsignContract query = new EsignContract();
        query.setStoreId(storeId);
        query.setPushedOnly(true);
        if ("done".equals(tab)) {
            query.setContractStatus(EsignStatuses.CONTRACT_DONE);
        } else if ("void".equals(tab)) {
            query.setContractStatus(EsignStatuses.CONTRACT_VOID);
        } else {
            query.setContractStatus(EsignStatuses.CONTRACT_PENDING);
        }
        if (pageNum != null && pageSize != null) {
            PageHelper.startPage(pageNum, pageSize);
        }
        List<EsignContract> list = contractMapper.findContract(query);
        for (EsignContract item : list) {
            fillSignerSummary(item, false);
            item.setMySignStatus(item.getMerchantSignStatus());
            item.setPartyRole(EsignStatuses.ROLE_MERCHANT);
        }
        return pageResponse(list, pageNum, pageSize);
    }

    @Override
    public Response myDetail(String contractNo, HttpServletRequest request) {
        Operator operator = storeAuthHelper.requireMerchantOrAdmin(request);
        EsignContract contract = requireVisibleToMerchant(contractNo, operator);
        fillSignerSummary(contract, true);
        return Response.success(contract);
    }

    @Override
    public Response myComplete(String contractNo, String signImageUrl, HttpServletRequest request) {
        Operator operator = storeAuthHelper.requireMerchantOrAdmin(request);
        EsignContract contract = requireVisibleToMerchant(contractNo, operator);
        List<EsignContractSigner> signers = listSigners(contract.getContractNo());
        EsignContractSigner merchant = findSigner(signers, EsignStatuses.ROLE_MERCHANT);
        if (merchant != null && merchant.getSignStatus() != null
                && merchant.getSignStatus() == EsignStatuses.SIGNER_SIGNED) {
            fillSignerSummary(contract, true);
            return Response.success(contract);
        }
        if (!StringUtils.hasText(signImageUrl)) {
            throw new BusinessException("请先完成手写签名");
        }
        Date now = new Date();
        markSignerSigned(signers, EsignStatuses.ROLE_MERCHANT, now);
        merchant = findSigner(signers, EsignStatuses.ROLE_MERCHANT);
        if (merchant != null) {
            merchant.setSignImageUrl(signImageUrl.trim());
            signerMapper.updateById(merchant);
        }
        contract.setUpdateTime(now);
        maybeComplete(contract, signers, now);
        contractMapper.updateById(contract);
        fillSignerSummary(contract, true);
        return Response.success(contract);
    }

    private EsignContract requireVisibleToMerchant(String contractNo, Operator operator) {
        EsignContract contract = requireContract(contractNo);
        storeAuthHelper.assertCanWriteStore(operator, contract.getStoreId());
        if (contract.getPushTime() == null && (contract.getContractStatus() == null
                || contract.getContractStatus() == EsignStatuses.CONTRACT_PENDING
                || contract.getContractStatus() == EsignStatuses.CONTRACT_DRAFT)) {
            throw new BusinessException("合同尚未推送到商家端");
        }
        return contract;
    }

    private void maybeComplete(EsignContract contract, List<EsignContractSigner> signers, Date now) {
        boolean allSigned = !signers.isEmpty() && signers.stream()
                .allMatch(s -> s.getSignStatus() != null && s.getSignStatus() == EsignStatuses.SIGNER_SIGNED);
        if (!allSigned) {
            return;
        }
        contract.setContractStatus(EsignStatuses.CONTRACT_DONE);
        contract.setSignStage(EsignStatuses.STAGE_DONE);
        contract.setSignDate(now);
        try {
            byte[] bytes = buildSignedFile(contract);
            String objectName = "esign/" + contract.getContractNo() + ".txt";
            cosService.upload(bytes, objectName, "text/plain;charset=UTF-8");
            contract.setSignedFileUrl(cosService.buildObjectPath(objectName));
        } catch (Exception e) {
            log.warn("归档签署文件失败 contractNo={}", contract.getContractNo(), e);
        }
    }

    private void markSignerSigned(List<EsignContractSigner> signers, int role, Date now) {
        for (EsignContractSigner signer : signers) {
            if (signer.getPartyRole() != null && signer.getPartyRole() == role) {
                signer.setSignStatus(EsignStatuses.SIGNER_SIGNED);
                signer.setSignTime(now);
                signer.setUpdateTime(now);
                signerMapper.updateById(signer);
            }
        }
    }

    private void fillSignerSummary(EsignContract contract, boolean includeContent) {
        List<EsignContractSigner> signers = listSigners(contract.getContractNo());
        EsignContractSigner platform = findSigner(signers, EsignStatuses.ROLE_PLATFORM);
        EsignContractSigner merchant = findSigner(signers, EsignStatuses.ROLE_MERCHANT);
        contract.setPlatformSignStatus(platform == null ? null : platform.getSignStatus());
        contract.setMerchantSignStatus(merchant == null ? null : merchant.getSignStatus());
        contract.setPlatformSignStatusLabel(EsignStatuses.signerStatusLabel(contract.getPlatformSignStatus()));
        contract.setMerchantSignStatusLabel(EsignStatuses.signerStatusLabel(contract.getMerchantSignStatus()));
        contract.setStatusLabel(EsignStatuses.displayStatus(
                contract.getContractStatus(), contract.getPlatformSignStatus(), contract.getMerchantSignStatus()));
        contract.setPartyTypeLabel(contract.getPartyType() != null && contract.getPartyType() == 2 ? "企业" : "个人");
        if (includeContent) {
            for (EsignContractSigner signer : signers) {
                signer.setPartyRoleLabel(signer.getPartyRole() != null && signer.getPartyRole() == 1 ? "平台（甲方）" : "商家（乙方）");
                signer.setSignStatusLabel(EsignStatuses.signerStatusLabel(signer.getSignStatus()));
                signer.setSignerMobile(EsignMaskUtil.maskMobile(signer.getSignerMobile()));
                signer.setSignerIdNo(EsignMaskUtil.maskIdNo(signer.getSignerIdNo()));
                signer.setSignUrl(null);
            }
            contract.setSigners(signers);
        } else {
            contract.setContentSnapshot(null);
            contract.setSigners(null);
        }
    }

    private List<EsignContractSigner> listSigners(String contractNo) {
        return signerMapper.selectList(new LambdaQueryWrapper<EsignContractSigner>()
                .eq(EsignContractSigner::getContractNo, contractNo)
                .eq(EsignContractSigner::getDeleted, 0)
                .orderByAsc(EsignContractSigner::getSignOrder));
    }

    private EsignContractSigner findSigner(List<EsignContractSigner> signers, int role) {
        if (signers == null) return null;
        for (EsignContractSigner signer : signers) {
            if (signer.getPartyRole() != null && signer.getPartyRole() == role) {
                return signer;
            }
        }
        return null;
    }

    private void replaceSigners(EsignContract contract, Store store) {
        List<EsignContractSigner> old = listSigners(contract.getContractNo());
        for (EsignContractSigner signer : old) {
            signerMapper.deleteById(signer.getId());
        }
        Date now = new Date();
        SignProperties.Platform platform = signProperties.getPlatform();
        EsignContractSigner platformSigner = EsignContractSigner.builder()
                .id(IdWorker.getId())
                .contractNo(contract.getContractNo())
                .partyRole(EsignStatuses.ROLE_PLATFORM)
                .partyType(EsignStatuses.PARTY_ENTERPRISE)
                .signerName(platform.getCompanyName())
                .companyName(platform.getCompanyName())
                .creditCode(platform.getCreditCode())
                .signerMobile(platform.getContactMobile())
                .signOrder(1)
                .signStatus(EsignStatuses.SIGNER_PENDING)
                .createdTime(now)
                .deleted(0)
                .build();
        signerMapper.insert(platformSigner);

        boolean enterprise = contract.getPartyType() != null && contract.getPartyType() == EsignStatuses.PARTY_ENTERPRISE;
        String signerName = StringUtils.hasText(store.getIdentityName()) ? store.getIdentityName() : store.getStoreName();
        if (!StringUtils.hasText(signerName)) {
            throw new BusinessException("店铺缺少签署人姓名，请先完善商家资料");
        }
        if (enterprise && !StringUtils.hasText(store.getIdentityCompanyName())) {
            throw new BusinessException("企业签需要工商主体名称，请先完善商家资料或改用个人签");
        }
        EsignContractSigner merchantSigner = EsignContractSigner.builder()
                .id(IdWorker.getId())
                .contractNo(contract.getContractNo())
                .partyRole(EsignStatuses.ROLE_MERCHANT)
                .partyType(enterprise ? EsignStatuses.PARTY_ENTERPRISE : EsignStatuses.PARTY_PERSON)
                .storeId(store.getStoreId())
                .userId(store.getUserId())
                .signerName(signerName)
                .signerMobile(store.getIdentityPhone())
                .signerIdNo(store.getIdentityNo())
                .companyName(store.getIdentityCompanyName())
                .signOrder(2)
                .signStatus(EsignStatuses.SIGNER_PENDING)
                .createdTime(now)
                .deleted(0)
                .build();
        signerMapper.insert(merchantSigner);
    }

    private void fillContentSnapshot(EsignContract contract, Store store, EsignContractTemplate template) {
        String content = contract.getContentSnapshot();
        if (!StringUtils.hasText(content) && template != null) {
            content = template.getContent() == null ? "" : template.getContent();
        }
        if (content == null) {
            content = "";
        }
        Map<String, String> extras = parseVariables(contract.getVariablesJson());
        Map<String, String> vars = new LinkedHashMap<>();
        List<EsignContractVar> defs = loadEnabledVars();
        if (defs.isEmpty()) {
            vars.putAll(builtinVars(store, contract));
        } else {
            for (EsignContractVar def : defs) {
                if (!StringUtils.hasText(def.getVarKey())) {
                    continue;
                }
                if (def.getSourceType() != null && def.getSourceType() == 1) {
                    vars.put(def.getVarKey(), resolveSystemField(def.getSourceField(), store, contract));
                } else {
                    String extra = extras.get(def.getVarKey());
                    vars.put(def.getVarKey(), extra != null ? extra : nvl(def.getDefaultValue()));
                }
            }
        }
        for (Map.Entry<String, String> extra : extras.entrySet()) {
            vars.putIfAbsent(extra.getKey(), extra.getValue());
        }
        for (Map.Entry<String, String> entry : vars.entrySet()) {
            content = content.replace("{{" + entry.getKey() + "}}", entry.getValue() == null ? "" : entry.getValue());
        }
        contract.setContentSnapshot(content);
        contract.setVariablesJson(JSON.toJSONString(vars));
    }

    private List<EsignContractVar> loadEnabledVars() {
        try {
            EsignContractVar query = new EsignContractVar();
            query.setStatus(1);
            List<EsignContractVar> list = varMapper.findVar(query);
            return list == null ? List.of() : list;
        } catch (Exception e) {
            log.warn("load contract vars failed, fallback builtin", e);
            return List.of();
        }
    }

    private Map<String, String> builtinVars(Store store, EsignContract contract) {
        Map<String, String> vars = new LinkedHashMap<>();
        vars.put("platformName", nvl(signProperties.getPlatform().getCompanyName()));
        vars.put("storeName", nvl(store.getStoreName()));
        vars.put("signerName", nvl(store.getIdentityName(), store.getStoreName()));
        vars.put("signerMobile", nvl(store.getIdentityPhone()));
        vars.put("signerIdNo", nvl(store.getIdentityNo()));
        vars.put("companyName", nvl(store.getIdentityCompanyName()));
        vars.put("creditCode", "");
        vars.put("startDate", formatDate(contract.getStartDate()));
        vars.put("endDate", formatDate(contract.getEndDate()));
        vars.put("totalAmount", contract.getTotalAmount() == null ? "0.00" : contract.getTotalAmount().toPlainString());
        return vars;
    }

    private String resolveSystemField(String field, Store store, EsignContract contract) {
        String key = field == null ? "" : field;
        return switch (key) {
            case "platformName" -> nvl(signProperties.getPlatform().getCompanyName());
            case "storeName" -> nvl(store.getStoreName());
            case "signerName" -> nvl(store.getIdentityName(), store.getStoreName());
            case "signerMobile" -> nvl(store.getIdentityPhone());
            case "signerIdNo" -> nvl(store.getIdentityNo());
            case "companyName" -> nvl(store.getIdentityCompanyName());
            case "identityEmail" -> nvl(store.getIdentityEmail());
            case "startDate" -> formatDate(contract.getStartDate());
            case "endDate" -> formatDate(contract.getEndDate());
            case "totalAmount" -> contract.getTotalAmount() == null ? "0.00" : contract.getTotalAmount().toPlainString();
            case "remark" -> nvl(contract.getRemark());
            default -> "";
        };
    }

    private Map<String, String> parseVariables(String json) {
        Map<String, String> extras = new HashMap<>();
        if (!StringUtils.hasText(json)) {
            return extras;
        }
        try {
            Map<String, Object> obj = JSON.parseObject(json);
            if (obj == null) {
                return extras;
            }
            for (Map.Entry<String, Object> entry : obj.entrySet()) {
                extras.put(entry.getKey(), entry.getValue() == null ? "" : String.valueOf(entry.getValue()));
            }
        } catch (Exception ignored) {
        }
        return extras;
    }

    private EsignContractTemplate lookupTemplate(Long templateId) {
        if (templateId == null) {
            return null;
        }
        EsignContractTemplate template = templateMapper.selectById(templateId);
        if (template == null || (template.getDeleted() != null && template.getDeleted() == 1)) {
            throw new BusinessException("合同模板不存在");
        }
        if (template.getStatus() != null && template.getStatus() == 0) {
            throw new BusinessException("合同模板已停用");
        }
        return template;
    }

    private Store requireStore(Long storeId) {
        Store store = storeMapper.selectByStoreId(storeId);
        if (store == null) {
            throw new BusinessException("店铺不存在");
        }
        return store;
    }

    private EsignContract requireContract(String contractNo) {
        if (!StringUtils.hasText(contractNo)) {
            throw new BusinessException("合同编号不能为空");
        }
        EsignContract contract = contractMapper.selectByContractNo(contractNo);
        if (contract == null) {
            throw new BusinessException("合同不存在");
        }
        return contract;
    }

    private byte[] buildSignedFile(EsignContract contract) {
        StringBuilder sb = new StringBuilder();
        sb.append(nvl(contract.getContractName())).append('\n');
        sb.append("合同编号：").append(contract.getContractNo()).append('\n');
        sb.append("店铺：").append(nvl(contract.getStoreName())).append('\n');
        sb.append("状态：").append(nvl(contract.getStatusLabel(), EsignStatuses.contractStatusLabel(contract.getContractStatus()))).append('\n');
        sb.append('\n');
        sb.append(nvl(contract.getContentSnapshot()));
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private void writeCsv(HttpServletResponse response, List<EsignContract> list) {
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("合同编号,合同名称,店铺,乙方身份,业务状态,平台签署,商家签署,金额,开始日期,结束日期,创建时间\n");
        SimpleDateFormat day = new SimpleDateFormat("yyyy-MM-dd");
        SimpleDateFormat ts = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        for (EsignContract item : list) {
            sb.append(csv(item.getContractNo())).append(',')
                    .append(csv(item.getContractName())).append(',')
                    .append(csv(item.getStoreName())).append(',')
                    .append(csv(item.getPartyTypeLabel())).append(',')
                    .append(csv(item.getStatusLabel())).append(',')
                    .append(csv(item.getPlatformSignStatusLabel())).append(',')
                    .append(csv(item.getMerchantSignStatusLabel())).append(',')
                    .append(item.getTotalAmount() == null ? "" : item.getTotalAmount().toPlainString()).append(',')
                    .append(item.getStartDate() == null ? "" : day.format(item.getStartDate())).append(',')
                    .append(item.getEndDate() == null ? "" : day.format(item.getEndDate())).append(',')
                    .append(item.getCreatedTime() == null ? "" : ts.format(item.getCreatedTime()))
                    .append('\n');
        }
        writeDownload(response, sb.toString().getBytes(StandardCharsets.UTF_8),
                "esign-contracts.csv", "text/csv;charset=UTF-8");
    }

    private void writeDownload(HttpServletResponse response, byte[] bytes, String filename, String contentType) {
        try {
            String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
            response.setContentType(contentType);
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encoded);
            response.setContentLength(bytes.length);
            OutputStream out = response.getOutputStream();
            out.write(bytes);
            out.flush();
        } catch (Exception e) {
            throw new BusinessException("导出失败: " + e.getMessage(), e);
        }
    }

    private Response pageResponse(List<?> list, Integer pageNum, Integer pageSize) {
        PageInfo<?> pageInfo = new PageInfo<>(list);
        Map<String, Object> data = new HashMap<>();
        data.put("list", pageInfo.getList());
        data.put("total", pageInfo.getTotal());
        data.put("pages", pageInfo.getPages());
        data.put("pageNum", pageNum == null ? pageInfo.getPageNum() : pageNum);
        data.put("pageSize", pageSize == null ? pageInfo.getPageSize() : pageSize);
        return new Response(200, data, "操作成功");
    }

    private void saveEvent(String contractNo, String flowId, String provider, String eventType,
                           String idempotentKey, String payload) {
        try {
            eventMapper.insert(EsignContractEvent.builder()
                    .id(IdWorker.getId())
                    .contractNo(contractNo)
                    .flowId(flowId)
                    .provider(provider)
                    .eventType(eventType)
                    .idempotentKey(idempotentKey)
                    .rawPayload(payload)
                    .processStatus(1)
                    .createdTime(new Date())
                    .build());
        } catch (DuplicateKeyException ignored) {
        }
    }

    private String generateContractNo() {
        return "XYHT" + IdWorker.getId();
    }

    private String nvl(String value) {
        return value == null ? "" : value;
    }

    private String nvl(String value, String fallback) {
        return StringUtils.hasText(value) ? value : nvl(fallback);
    }

    private String formatDate(Date date) {
        if (date == null) return "";
        return new SimpleDateFormat("yyyy-MM-dd").format(date);
    }

    private String csv(String value) {
        if (value == null) return "";
        String v = value.replace("\"", "\"\"");
        if (v.contains(",") || v.contains("\n") || v.contains("\"")) {
            return "\"" + v + "\"";
        }
        return v;
    }

    private String appendRemark(String origin, String extra) {
        if (!StringUtils.hasText(extra)) return origin;
        if (!StringUtils.hasText(origin)) return extra;
        return origin + "；" + extra;
    }
}
