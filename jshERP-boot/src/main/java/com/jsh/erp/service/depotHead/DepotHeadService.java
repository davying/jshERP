package com.jsh.erp.service.depotHead;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.google.common.collect.Lists;
import com.jsh.erp.constants.BusinessConstants;
import com.jsh.erp.constants.ExceptionConstants;
import com.jsh.erp.datasource.entitie.custom.SampleManagementLog;
import com.jsh.erp.datasource.entitie.custom.WarehouseManagement;
import com.jsh.erp.datasource.entities.*;
import com.jsh.erp.datasource.mappers.DepotHeadMapper;
import com.jsh.erp.datasource.mappers.DepotHeadMapperEx;
import com.jsh.erp.datasource.mappers.DepotItemMapperEx;
import com.jsh.erp.datasource.mappers.UserMapperEx;
import com.jsh.erp.datasource.vo.*;
import com.jsh.erp.exception.BusinessRunTimeException;
import com.jsh.erp.exception.JshException;
import com.jsh.erp.service.account.AccountService;
import com.jsh.erp.service.accountHead.AccountHeadService;
import com.jsh.erp.service.accountItem.AccountItemService;
import com.jsh.erp.service.custom.DepotHeadNewService;
import com.jsh.erp.service.custom.SampleManagementLogService;
import com.jsh.erp.service.custom.WarehouseManagementService;
import com.jsh.erp.service.depot.DepotService;
import com.jsh.erp.service.depotItem.DepotItemService;
import com.jsh.erp.service.log.LogService;
import com.jsh.erp.service.orgaUserRel.OrgaUserRelService;
import com.jsh.erp.service.person.PersonService;
import com.jsh.erp.service.role.RoleService;
import com.jsh.erp.service.serialNumber.SerialNumberService;
import com.jsh.erp.service.supplier.SupplierService;
import com.jsh.erp.service.systemConfig.SystemConfigService;
import com.jsh.erp.service.user.UserService;
import com.jsh.erp.service.userBusiness.UserBusinessService;
import com.jsh.erp.utils.StringUtil;
import com.jsh.erp.utils.Tools;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.*;
import java.util.stream.Collectors;

import static com.jsh.erp.utils.Tools.getCenternTime;

@Service
@Slf4j
public class DepotHeadService {

    @Resource
    DepotItemService depotItemService;
    @Resource
    DepotItemMapperEx depotItemMapperEx;
    @Autowired
    private DepotHeadNewService depotHeadNewService;
    private Logger logger = LoggerFactory.getLogger(DepotHeadService.class);
    @Resource
    private DepotHeadMapper depotHeadMapper;
    @Resource
    private DepotHeadMapperEx depotHeadMapperEx;
    @Resource
    private UserService userService;
    @Resource
    private RoleService roleService;
    @Resource
    private DepotService depotService;
    @Resource
    private SupplierService supplierService;
    @Resource
    private UserBusinessService userBusinessService;
    @Resource
    private SystemConfigService systemConfigService;
    @Resource
    private SerialNumberService serialNumberService;
    @Resource
    private OrgaUserRelService orgaUserRelService;
    @Resource
    private PersonService personService;
    @Resource
    private AccountService accountService;
    @Resource
    private AccountHeadService accountHeadService;
    @Resource
    private AccountItemService accountItemService;
    @Resource
    private LogService logService;
    @Autowired
    private SampleManagementLogService sampleManagementLogService;
    @Autowired
    private WarehouseManagementService warehouseManagementService;
    @Autowired
    private UserMapperEx userMapperEx;

    public DepotHead getDepotHead(long id) throws Exception {
        DepotHead result = null;
        try {
            result = depotHeadMapper.selectByPrimaryKey(id);
        } catch (Exception e) {
            JshException.readFail(logger, e);
        }
        return result;
    }

    public List<DepotHead> getDepotHead() throws Exception {
        DepotHeadExample example = new DepotHeadExample();
        example.createCriteria().andDeleteFlagNotEqualTo(BusinessConstants.DELETE_FLAG_DELETED);
        List<DepotHead> list = null;
        try {
            list = depotHeadMapper.selectByExample(example);
        } catch (Exception e) {
            JshException.readFail(logger, e);
        }
        return list;
    }

    public List<DepotHeadVo4List> select(String type, String subType, String roleType, String hasDebt, String status, String purchaseStatus, String number, String linkNumber,
                                         String beginTime, String endTime, String materialParam, Long organId, Long creator, Long depotId, Long accountId, String remark, int offset, int rows) throws Exception {
        List<DepotHeadVo4List> resList = new ArrayList<>();
        try {
            HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
            Long userId = userService.getUserId(request);
            String priceLimit = userService.getRoleTypeByUserId(userId).getPriceLimit();
            String billCategory = getBillCategory(subType);
            String[] depotArray = getDepotArray(subType);
            String[] creatorArray = getCreatorArray(roleType);
            String[] statusArray = StringUtil.isNotEmpty(status) ? status.split(",") : null;
            String[] purchaseStatusArray = StringUtil.isNotEmpty(purchaseStatus) ? purchaseStatus.split(",") : null;
            String[] organArray = getOrganArray(subType, purchaseStatus);
            Map<Long, String> personMap = personService.getPersonMap();
            Map<Long, String> accountMap = accountService.getAccountMap();
            beginTime = Tools.parseDayToTime(beginTime, BusinessConstants.DAY_FIRST_TIME);
            endTime = Tools.parseDayToTime(endTime, BusinessConstants.DAY_LAST_TIME);
            List<DepotHeadVo4List> list = depotHeadMapperEx.selectByConditionDepotHead(type, subType, creatorArray, hasDebt, statusArray, purchaseStatusArray, number, linkNumber, beginTime, endTime,
                    materialParam, organId, organArray, creator, depotId, depotArray, accountId, remark, offset, rows);
            if (null != list) {
                List<Long> idList = new ArrayList<>();
                List<String> numberList = new ArrayList<>();
                for (DepotHeadVo4List dh : list) {
                    idList.add(dh.getId());
                    numberList.add(dh.getNumber());
                }
                //通过批量查询去构造map
                Map<String, BigDecimal> finishDepositMap = getFinishDepositMapByNumberList(numberList);
                Map<Long, Integer> financialBillNoMap = getFinancialBillNoMapByBillIdList(idList);
                Map<String, Integer> billSizeMap = getBillSizeMapByLinkNumberList(numberList);
                Map<Long, String> materialsListMap = findMaterialsListMapByHeaderIdList(idList);
                Map<Long, BigDecimal> materialCountListMap = getMaterialCountListMapByHeaderIdList(idList);
                for (DepotHeadVo4List dh : list) {
                    if (accountMap != null && StringUtil.isNotEmpty(dh.getAccountIdList()) && StringUtil.isNotEmpty(dh.getAccountMoneyList())) {
                        String accountStr = accountService.getAccountStrByIdAndMoney(accountMap, dh.getAccountIdList(), dh.getAccountMoneyList());
                        dh.setAccountName(accountStr);
                    }
                    if (dh.getAccountIdList() != null) {
                        String accountidlistStr = dh.getAccountIdList().replace("[", "").replace("]", "").replaceAll("\"", "");
                        dh.setAccountIdList(accountidlistStr);
                    }
                    if (dh.getAccountMoneyList() != null) {
                        String accountmoneylistStr = dh.getAccountMoneyList().replace("[", "").replace("]", "").replaceAll("\"", "");
                        dh.setAccountMoneyList(accountmoneylistStr);
                    }
                    if (dh.getChangeAmount() != null) {
                        dh.setChangeAmount(roleService.parseBillPriceByLimit(dh.getChangeAmount().abs(), billCategory, priceLimit, request));
                    } else {
                        dh.setChangeAmount(BigDecimal.ZERO);
                    }
                    if (dh.getTotalPrice() != null) {
                        dh.setTotalPrice(roleService.parseBillPriceByLimit(dh.getTotalPrice().abs(), billCategory, priceLimit, request));
                    }
                    BigDecimal discountLastMoney = dh.getDiscountLastMoney() != null ? dh.getDiscountLastMoney() : BigDecimal.ZERO;
                    dh.setDiscountLastMoney(roleService.parseBillPriceByLimit(discountLastMoney, billCategory, priceLimit, request));
                    BigDecimal backAmount = dh.getBackAmount() != null ? dh.getBackAmount() : BigDecimal.ZERO;
                    dh.setBackAmount(roleService.parseBillPriceByLimit(backAmount, billCategory, priceLimit, request));
                    if (dh.getDeposit() == null) {
                        dh.setDeposit(BigDecimal.ZERO);
                    } else {
                        dh.setDeposit(roleService.parseBillPriceByLimit(dh.getDeposit(), billCategory, priceLimit, request));
                    }
                    //已经完成的欠款
                    if (finishDepositMap != null) {
                        BigDecimal finishDeposit = finishDepositMap.get(dh.getNumber()) != null ? finishDepositMap.get(dh.getNumber()) : BigDecimal.ZERO;
                        dh.setFinishDeposit(roleService.parseBillPriceByLimit(finishDeposit, billCategory, priceLimit, request));
                    }
                    //欠款计算
                    BigDecimal otherMoney = dh.getOtherMoney() != null ? dh.getOtherMoney() : BigDecimal.ZERO;
                    BigDecimal deposit = dh.getDeposit() != null ? dh.getDeposit() : BigDecimal.ZERO;
                    BigDecimal changeAmount = dh.getChangeAmount() != null ? dh.getChangeAmount() : BigDecimal.ZERO;
                    BigDecimal debt = discountLastMoney.add(otherMoney).subtract((deposit.add(changeAmount)));
                    dh.setDebt(roleService.parseBillPriceByLimit(debt, billCategory, priceLimit, request));
                    //是否有付款单或收款单
                    if (financialBillNoMap != null) {
                        Integer financialBillNoSize = financialBillNoMap.get(dh.getId());
                        dh.setHasFinancialFlag(financialBillNoSize != null && financialBillNoSize > 0);
                    }
                    //是否有退款单
                    if (billSizeMap != null) {
                        Integer billListSize = billSizeMap.get(dh.getNumber());
                        dh.setHasBackFlag(billListSize != null && billListSize > 0);
                    }
                    if (StringUtil.isNotEmpty(dh.getSalesMan())) {
                        dh.setSalesManStr(personService.getPersonByMapAndIds(personMap, dh.getSalesMan()));
                    }
                    if (dh.getOperTime() != null) {
                        dh.setOperTimeStr(getCenternTime(dh.getOperTime()));
                    }
                    //商品信息简述
                    if (materialsListMap != null) {
                        dh.setMaterialsList(materialsListMap.get(dh.getId()));
                    }
                    //商品总数量
                    if (materialCountListMap != null) {
                        dh.setMaterialCount(materialCountListMap.get(dh.getId()));
                    }
                    //以销定购的情况（不能显示销售单据的金额和客户名称）
                    if (StringUtil.isNotEmpty(purchaseStatus)) {
                        dh.setOrganName("****");
                        dh.setTotalPrice(null);
                        dh.setDiscountLastMoney(null);
                    }
                    resList.add(dh);
                }
            }
        } catch (Exception e) {
            JshException.readFail(logger, e);
        }
        return resList;
    }

    public Long countDepotHead(String type, String subType, String roleType, String hasDebt, String status, String purchaseStatus, String number, String linkNumber,
                               String beginTime, String endTime, String materialParam, Long organId, Long creator, Long depotId, Long accountId, String remark) throws Exception {
        Long result = null;
        try {
            String[] depotArray = getDepotArray(subType);
            String[] creatorArray = getCreatorArray(roleType);
            String[] statusArray = StringUtil.isNotEmpty(status) ? status.split(",") : null;
            String[] purchaseStatusArray = StringUtil.isNotEmpty(purchaseStatus) ? purchaseStatus.split(",") : null;
            String[] organArray = getOrganArray(subType, purchaseStatus);
            beginTime = Tools.parseDayToTime(beginTime, BusinessConstants.DAY_FIRST_TIME);
            endTime = Tools.parseDayToTime(endTime, BusinessConstants.DAY_LAST_TIME);
            result = depotHeadMapperEx.countsByDepotHead(type, subType, creatorArray, hasDebt, statusArray, purchaseStatusArray, number, linkNumber, beginTime, endTime,
                    materialParam, organId, organArray, creator, depotId, depotArray, accountId, remark);
        } catch (Exception e) {
            JshException.readFail(logger, e);
        }
        return result;
    }

    /**
     * 根据单据类型获取仓库数组
     *
     * @param subType
     * @return
     * @throws Exception
     */
    public String[] getDepotArray(String subType) throws Exception {
        String[] depotArray = null;
        if (!BusinessConstants.SUB_TYPE_PURCHASE_ORDER.equals(subType) && !BusinessConstants.SUB_TYPE_SALES_ORDER.equals(subType)) {
            String depotIds = depotService.findDepotStrByCurrentUser();
            depotArray = StringUtil.isNotEmpty(depotIds) ? depotIds.split(",") : null;
        }
        return depotArray;
    }

    /**
     * 根据角色类型获取操作员数组
     *
     * @param roleType
     * @return
     * @throws Exception
     */
    public String[] getCreatorArray(String roleType) throws Exception {
        String creator = getCreatorByRoleType(roleType);
        String[] creatorArray = null;
        if (StringUtil.isNotEmpty(creator)) {
            creatorArray = creator.split(",");
        }
        return creatorArray;
    }

    /**
     * 获取机构数组
     *
     * @return
     */
    public String[] getOrganArray(String subType, String purchaseStatus) throws Exception {
        String[] organArray = null;
        String type = "UserCustomer";
        Long userId = userService.getCurrentUser().getId();
        //获取权限信息
        String ubValue = userBusinessService.getUBValueByTypeAndKeyId(type, userId.toString());
        List<Supplier> supplierList = supplierService.findBySelectCus();
        if (BusinessConstants.SUB_TYPE_SALES_ORDER.equals(subType) || BusinessConstants.SUB_TYPE_SALES.equals(subType)
                || BusinessConstants.SUB_TYPE_SALES_RETURN.equals(subType)) {
            //采购订单里面选择销售订单的时候不要过滤
            if (StringUtil.isEmpty(purchaseStatus)) {
                if (null != supplierList && supplierList.size() > 0) {
                    boolean customerFlag = systemConfigService.getCustomerFlag();
                    List<String> organList = new ArrayList<>();
                    for (Supplier supplier : supplierList) {
                        boolean flag = ubValue.contains("[" + supplier.getId().toString() + "]");
                        if (!customerFlag || flag) {
                            organList.add(supplier.getId().toString());
                        }
                    }
                    if (organList.size() > 0) {
                        organArray = StringUtil.listToStringArray(organList);
                    }
                }
            }
        }
        return organArray;
    }

    /**
     * 根据角色类型获取操作员
     *
     * @param roleType
     * @return
     * @throws Exception
     */
    public String getCreatorByRoleType(String roleType) throws Exception {
        String creator = "";
        User user = userService.getCurrentUser();
        //再从后端获取一次角色类型，防止前端关闭了缓存功能
        if (StringUtil.isEmpty(roleType)) {
            roleType = userService.getRoleTypeByUserId(user.getId()).getType(); //角色类型
        }
        if (BusinessConstants.ROLE_TYPE_PRIVATE.equals(roleType)) {
            creator = user.getId().toString();
        } else if (BusinessConstants.ROLE_TYPE_THIS_ORG.equals(roleType)) {
            creator = orgaUserRelService.getUserIdListByUserId(user.getId());
        }
        return creator;
    }

    public Map<String, BigDecimal> getFinishDepositMapByNumberList(List<String> numberList) {
        List<FinishDepositVo> list = depotHeadMapperEx.getFinishDepositByNumberList(numberList);
        Map<String, BigDecimal> finishDepositMap = new HashMap<>();
        if (list != null && list.size() > 0) {
            for (FinishDepositVo finishDepositVo : list) {
                if (finishDepositVo != null) {
                    finishDepositMap.put(finishDepositVo.getNumber(), finishDepositVo.getFinishDeposit());
                }
            }
        }
        return finishDepositMap;
    }

    public Map<String, Integer> getBillSizeMapByLinkNumberList(List<String> numberList) throws Exception {
        List<DepotHead> list = getBillListByLinkNumberList(numberList);
        Map<String, Integer> billListMap = new HashMap<>();
        if (list != null && list.size() > 0) {
            for (DepotHead depotHead : list) {
                if (depotHead != null) {
                    billListMap.put(depotHead.getLinkNumber(), list.size());
                }
            }
        }
        return billListMap;
    }

    public Map<Long, Integer> getFinancialBillNoMapByBillIdList(List<Long> idList) {
        List<AccountItem> list = accountHeadService.getFinancialBillNoByBillIdList(idList);
        Map<Long, Integer> billListMap = new HashMap<>();
        if (list != null && list.size() > 0) {
            for (AccountItem accountItem : list) {
                if (accountItem != null) {
                    billListMap.put(accountItem.getBillId(), list.size());
                }
            }
        }
        return billListMap;
    }

    @Transactional(value = "transactionManager", rollbackFor = Exception.class)
    public int insertDepotHead(JSONObject obj, HttpServletRequest request) throws Exception {
        DepotHead depotHead = JSONObject.parseObject(obj.toJSONString(), DepotHead.class);
        depotHead.setCreateTime(new Timestamp(System.currentTimeMillis()));
        depotHead.setStatus(BusinessConstants.BILLS_STATUS_UN_AUDIT);
        int result = 0;
        try {
            result = depotHeadMapper.insert(depotHead);
            logService.insertLog("单据", BusinessConstants.LOG_OPERATION_TYPE_ADD, request);
        } catch (Exception e) {
            JshException.writeFail(logger, e);
        }
        return result;
    }

    @Transactional(value = "transactionManager", rollbackFor = Exception.class)
    public int updateDepotHead(JSONObject obj, HttpServletRequest request) throws Exception {
        DepotHead depotHead = JSONObject.parseObject(obj.toJSONString(), DepotHead.class);
        DepotHead dh = null;
        try {
            dh = depotHeadMapper.selectByPrimaryKey(depotHead.getId());
        } catch (Exception e) {
            JshException.readFail(logger, e);
        }
        depotHead.setStatus(dh.getStatus());
        depotHead.setCreateTime(dh.getCreateTime());
        int result = 0;
        try {
            result = depotHeadMapper.updateByPrimaryKey(depotHead);
            logService.insertLog("单据",
                    new StringBuffer(BusinessConstants.LOG_OPERATION_TYPE_EDIT).append(depotHead.getId()).toString(), request);
        } catch (Exception e) {
            JshException.writeFail(logger, e);
        }
        return result;
    }

    @Transactional(value = "transactionManager", rollbackFor = Exception.class)
    public int deleteDepotHead(Long id, HttpServletRequest request) throws Exception {
        return batchDeleteBillByIds(id.toString());
    }

    @Transactional(value = "transactionManager", rollbackFor = Exception.class)
    public int batchDeleteDepotHead(String ids, HttpServletRequest request) throws Exception {
        return batchDeleteBillByIds(ids);
    }

    @Transactional(value = "transactionManager", rollbackFor = Exception.class)
    public int batchDeleteBillByIds(String ids) throws Exception {
        StringBuffer sb = new StringBuffer();
        sb.append(BusinessConstants.LOG_OPERATION_TYPE_DELETE);
        List<DepotHead> dhList = getDepotHeadListByIds(ids);
        for (DepotHead depotHead : dhList) {
            sb.append("[").append(depotHead.getNumber())
                    .append(" ").append(billStatusName(depotHead.getStatus())).append("]");
            //只有未审核的单据才能被删除
            if ("0".equals(depotHead.getStatus())) {
                User userInfo = userService.getCurrentUser();
                //删除入库单据，先校验序列号是否出库，如果未出库则同时删除序列号，如果已出库则不能删除单据
                if (BusinessConstants.DEPOTHEAD_TYPE_IN.equals(depotHead.getType())) {
                    List<DepotItem> depotItemList = depotItemMapperEx.findDepotItemListBydepotheadId(depotHead.getId(), BusinessConstants.ENABLE_SERIAL_NUMBER_ENABLED);
                    if (depotItemList != null && depotItemList.size() > 0) {
                        //单据明细里面存在序列号商品
                        int serialNumberSellCount = depotHeadMapperEx.getSerialNumberBySell(depotHead.getNumber());
                        if (serialNumberSellCount > 0) {
                            //已出库则不能删除单据
                            throw new BusinessRunTimeException(ExceptionConstants.DEPOT_HEAD_SERIAL_IS_SELL_CODE,
                                    String.format(ExceptionConstants.DEPOT_HEAD_SERIAL_IS_SELL_MSG, depotHead.getNumber()));
                        } else {
                            //删除序列号
                            SerialNumberExample example = new SerialNumberExample();
                            example.createCriteria().andInBillNoEqualTo(depotHead.getNumber());
                            serialNumberService.deleteByExample(example);
                        }
                    }
                }
                //删除出库数据回收序列号
                if (BusinessConstants.DEPOTHEAD_TYPE_OUT.equals(depotHead.getType())
                        && !BusinessConstants.SUB_TYPE_TRANSFER.equals(depotHead.getSubType())) {
                    //查询单据子表列表
                    List<DepotItem> depotItemList = depotItemMapperEx.findDepotItemListBydepotheadId(depotHead.getId(), BusinessConstants.ENABLE_SERIAL_NUMBER_ENABLED);
                    /**回收序列号*/
                    if (depotItemList != null && depotItemList.size() > 0) {
                        for (DepotItem depotItem : depotItemList) {
                            //BasicNumber=OperNumber*ratio
                            serialNumberService.cancelSerialNumber(depotItem.getMaterialId(), depotHead.getNumber(), (depotItem.getBasicNumber() == null ? 0 : depotItem.getBasicNumber()).intValue(), userInfo);
                        }
                    }
                }
                //对于零售出库单据，更新会员的预收款信息
                if (BusinessConstants.DEPOTHEAD_TYPE_OUT.equals(depotHead.getType())
                        && BusinessConstants.SUB_TYPE_RETAIL.equals(depotHead.getSubType())) {
                    if (BusinessConstants.PAY_TYPE_PREPAID.equals(depotHead.getPayType())) {
                        if (depotHead.getOrganId() != null) {
                            supplierService.updateAdvanceIn(depotHead.getOrganId(), depotHead.getTotalPrice().abs());
                        }
                    }
                }
                List<DepotItem> list = depotItemService.getListByHeaderId(depotHead.getId());
                //删除单据子表数据
                depotItemMapperEx.batchDeleteDepotItemByDepotHeadIds(new Long[]{depotHead.getId()});
                //删除单据主表信息
                batchDeleteDepotHeadByIds(depotHead.getId().toString());
                //将关联的单据置为审核状态-针对采购入库、销售出库和盘点复盘
                if (StringUtil.isNotEmpty(depotHead.getLinkNumber())) {
                    if ((BusinessConstants.DEPOTHEAD_TYPE_IN.equals(depotHead.getType()) &&
                            BusinessConstants.SUB_TYPE_PURCHASE.equals(depotHead.getSubType()))
                            || (BusinessConstants.DEPOTHEAD_TYPE_OUT.equals(depotHead.getType()) &&
                            BusinessConstants.SUB_TYPE_SALES.equals(depotHead.getSubType()))
                            || (BusinessConstants.DEPOTHEAD_TYPE_OTHER.equals(depotHead.getType()) &&
                            BusinessConstants.SUB_TYPE_REPLAY.equals(depotHead.getSubType()))) {
                        String status = BusinessConstants.BILLS_STATUS_AUDIT;
                        //查询除当前单据之外的关联单据列表
                        List<DepotHead> exceptCurrentList = getListByLinkNumberExceptCurrent(depotHead.getLinkNumber(), depotHead.getNumber(), depotHead.getType());
                        if (exceptCurrentList != null && exceptCurrentList.size() > 0) {
                            status = BusinessConstants.BILLS_STATUS_SKIPING;
                        }
                        DepotHead dh = new DepotHead();
                        dh.setStatus(status);
                        DepotHeadExample example = new DepotHeadExample();
                        example.createCriteria().andNumberEqualTo(depotHead.getLinkNumber());
                        depotHeadMapper.updateByExampleSelective(dh, example);
                    }
                }
                //将关联的销售订单单据置为未采购状态-针对销售订单转采购订单的情况
                if (StringUtil.isNotEmpty(depotHead.getLinkNumber())) {
                    if (BusinessConstants.DEPOTHEAD_TYPE_OTHER.equals(depotHead.getType()) &&
                            BusinessConstants.SUB_TYPE_PURCHASE_ORDER.equals(depotHead.getSubType())) {
                        DepotHead dh = new DepotHead();
                        //获取分批操作后单据的商品和商品数量（汇总）
                        List<DepotItemVo4MaterialAndSum> batchList = depotItemMapperEx.getBatchBillDetailMaterialSum(depotHead.getLinkNumber(), depotHead.getType());
                        if (batchList.size() > 0) {
                            dh.setPurchaseStatus(BusinessConstants.PURCHASE_STATUS_SKIPING);
                        } else {
                            dh.setPurchaseStatus(BusinessConstants.PURCHASE_STATUS_UN_AUDIT);
                        }
                        DepotHeadExample example = new DepotHeadExample();
                        example.createCriteria().andNumberEqualTo(depotHead.getLinkNumber());
                        depotHeadMapper.updateByExampleSelective(dh, example);
                    }
                }
                //更新当前库存
                for (DepotItem depotItem : list) {
                    depotItemService.updateCurrentStock(depotItem);
                }
            } else {
                throw new BusinessRunTimeException(ExceptionConstants.DEPOT_HEAD_UN_AUDIT_DELETE_FAILED_CODE,
                        String.format(ExceptionConstants.DEPOT_HEAD_UN_AUDIT_DELETE_FAILED_MSG));
            }
        }
        String module = "单据";
        if (dhList != null && !dhList.isEmpty()) {
            boolean allSaleOrder = true;
            for (DepotHead head : dhList) {
                if (!BusinessConstants.SUB_TYPE_SALES_ORDER.equals(head.getSubType())) {
                    allSaleOrder = false;
                    break;
                }
            }
            if (allSaleOrder) {
                module = "销售订单";
            }
        }
        logService.insertLog(module, sb.toString(), currentRequest());
        return 1;
    }

    /**
     * 删除单据主表信息
     *
     * @param ids
     * @return
     * @throws Exception
     */
    @Transactional(value = "transactionManager", rollbackFor = Exception.class)
    public int batchDeleteDepotHeadByIds(String ids) throws Exception {
        User userInfo = userService.getCurrentUser();
        String[] idArray = ids.split(",");
        int result = 0;
        try {
            result = depotHeadMapperEx.batchDeleteDepotHeadByIds(new Date(), userInfo == null ? null : userInfo.getId(), idArray);
        } catch (Exception e) {
            JshException.writeFail(logger, e);
        }
        return result;
    }

    public List<DepotHead> getDepotHeadListByIds(String ids) throws Exception {
        List<Long> idList = StringUtil.strToLongList(ids);
        List<DepotHead> list = new ArrayList<>();
        try {
            DepotHeadExample example = new DepotHeadExample();
            example.createCriteria().andIdIn(idList);
            list = depotHeadMapper.selectByExample(example);
        } catch (Exception e) {
            JshException.readFail(logger, e);
        }
        return list;
    }

    /**
     * 校验单据编号是否存在
     *
     * @param id
     * @param number
     * @return
     * @throws Exception
     */
    public int checkIsBillNumberExist(Long id, String number) throws Exception {
        DepotHeadExample example = new DepotHeadExample();
        example.createCriteria().andIdNotEqualTo(id).andNumberEqualTo(number).andDeleteFlagNotEqualTo(BusinessConstants.DELETE_FLAG_DELETED);
        List<DepotHead> list = null;
        try {
            list = depotHeadMapper.selectByExample(example);
        } catch (Exception e) {
            JshException.readFail(logger, e);
        }
        return list == null ? 0 : list.size();
    }

    @Transactional(value = "transactionManager", rollbackFor = Exception.class)
    public int batchSetStatus(String status, String depotHeadIDs) throws Exception {
        int result = 0;
        List<Long> ids = StringUtil.strToLongList(depotHeadIDs);
        List<DepotHead> beforeList = ids.isEmpty() ? Collections.emptyList() : getDepotHeadListByIds(depotHeadIDs);
        if (ids.size() > 0) {
            DepotHead depotHead = new DepotHead();
            depotHead.setStatus(status);
            DepotHeadExample example = new DepotHeadExample();
            example.createCriteria().andIdIn(ids);
            result = depotHeadMapper.updateByExampleSelective(depotHead, example);
            if (result > 0 && beforeList != null && !beforeList.isEmpty()) {
                StringBuilder sb = new StringBuilder("状态变更");
                boolean allSaleOrder = true;
                for (DepotHead head : beforeList) {
                    if (!BusinessConstants.SUB_TYPE_SALES_ORDER.equals(head.getSubType())) {
                        allSaleOrder = false;
                    }
                    sb.append("[").append(head.getNumber()).append(" ")
                            .append(billStatusName(head.getStatus())).append("→")
                            .append(billStatusName(status)).append("]");
                }
                String module = allSaleOrder ? "销售订单" : "单据";
                logService.insertLog(module, sb.toString(), currentRequest());
            }
        }
        return result;
    }

    public Map<Long, String> findMaterialsListMapByHeaderIdList(List<Long> idList) throws Exception {
        List<MaterialsListVo> list = depotHeadMapperEx.findMaterialsListMapByHeaderIdList(idList);
        Map<Long, String> materialsListMap = new HashMap<>();
        for (MaterialsListVo materialsListVo : list) {
            materialsListMap.put(materialsListVo.getHeaderId(), materialsListVo.getMaterialsList());
        }
        return materialsListMap;
    }

    public Map<Long, BigDecimal> getMaterialCountListMapByHeaderIdList(List<Long> idList) throws Exception {
        List<MaterialCountVo> list = depotHeadMapperEx.getMaterialCountListByHeaderIdList(idList);
        Map<Long, BigDecimal> materialCountListMap = new HashMap<>();
        for (MaterialCountVo materialCountVo : list) {
            materialCountListMap.put(materialCountVo.getHeaderId(), materialCountVo.getMaterialCount());
        }
        return materialCountListMap;
    }

    public List<DepotHeadVo4InDetail> findInOutDetail(String beginTime, String endTime, String type, String[] creatorArray,
                                                      String[] organArray, Boolean forceFlag, String materialParam, List<Long> depotList, Integer oId, String number,
                                                      Long creator, String remark, Integer offset, Integer rows) throws Exception {
        List<DepotHeadVo4InDetail> list = null;
        try {
            list = depotHeadMapperEx.findInOutDetail(beginTime, endTime, type, creatorArray, organArray, forceFlag,
                    materialParam, depotList, oId, number, creator, remark, offset, rows);
        } catch (Exception e) {
            JshException.readFail(logger, e);
        }
        return list;
    }

    public int findInOutDetailCount(String beginTime, String endTime, String type, String[] creatorArray,
                                    String[] organArray, Boolean forceFlag, String materialParam, List<Long> depotList, Integer oId, String number,
                                    Long creator, String remark) throws Exception {
        int result = 0;
        try {
            result = depotHeadMapperEx.findInOutDetailCount(beginTime, endTime, type, creatorArray, organArray, forceFlag,
                    materialParam, depotList, oId, number, creator, remark);
        } catch (Exception e) {
            JshException.readFail(logger, e);
        }
        return result;
    }

    public List<DepotHeadVo4InOutMCount> findInOutMaterialCount(String beginTime, String endTime, String type, Boolean forceFlag, String materialParam,
                                                                List<Long> depotList, Integer oId, String roleType, Integer offset, Integer rows) throws Exception {
        List<DepotHeadVo4InOutMCount> list = null;
        try {
            String[] creatorArray = getCreatorArray(roleType);
            String subType = "出库".equals(type) ? "销售" : "";
            String[] organArray = getOrganArray(subType, "");
            list = depotHeadMapperEx.findInOutMaterialCount(beginTime, endTime, type, forceFlag, materialParam, depotList, oId,
                    creatorArray, organArray, offset, rows);
        } catch (Exception e) {
            JshException.readFail(logger, e);
        }
        return list;
    }

    public int findInOutMaterialCountTotal(String beginTime, String endTime, String type, Boolean forceFlag, String materialParam,
                                           List<Long> depotList, Integer oId, String roleType) throws Exception {
        int result = 0;
        try {
            String[] creatorArray = getCreatorArray(roleType);
            String subType = "出库".equals(type) ? "销售" : "";
            String[] organArray = getOrganArray(subType, "");
            result = depotHeadMapperEx.findInOutMaterialCountTotal(beginTime, endTime, type, forceFlag, materialParam, depotList, oId,
                    creatorArray, organArray);
        } catch (Exception e) {
            JshException.readFail(logger, e);
        }
        return result;
    }

    public List<DepotHeadVo4InDetail> findAllocationDetail(String beginTime, String endTime, String subType, String number,
                                                           String[] creatorArray, Boolean forceFlag, String materialParam, List<Long> depotList, List<Long> depotFList,
                                                           String remark, Integer offset, Integer rows) throws Exception {
        List<DepotHeadVo4InDetail> list = null;
        try {
            list = depotHeadMapperEx.findAllocationDetail(beginTime, endTime, subType, number, creatorArray, forceFlag,
                    materialParam, depotList, depotFList, remark, offset, rows);
        } catch (Exception e) {
            JshException.readFail(logger, e);
        }
        return list;
    }

    public int findAllocationDetailCount(String beginTime, String endTime, String subType, String number,
                                         String[] creatorArray, Boolean forceFlag, String materialParam, List<Long> depotList, List<Long> depotFList,
                                         String remark) throws Exception {
        int result = 0;
        try {
            result = depotHeadMapperEx.findAllocationDetailCount(beginTime, endTime, subType, number, creatorArray, forceFlag,
                    materialParam, depotList, depotFList, remark);
        } catch (Exception e) {
            JshException.readFail(logger, e);
        }
        return result;
    }

    public List<DepotHeadVo4StatementAccount> getStatementAccount(String beginTime, String endTime, Integer organId, String[] organArray,
                                                                  String supplierType, String type, String subType, String typeBack, String subTypeBack, String billType, Integer offset, Integer rows) {
        List<DepotHeadVo4StatementAccount> list = null;
        try {
            list = depotHeadMapperEx.getStatementAccount(beginTime, endTime, organId, organArray, supplierType, type, subType, typeBack, subTypeBack, billType, offset, rows);
        } catch (Exception e) {
            JshException.readFail(logger, e);
        }
        return list;
    }

    public int getStatementAccountCount(String beginTime, String endTime, Integer organId,
                                        String[] organArray, String supplierType, String type, String subType, String typeBack, String subTypeBack, String billType) {
        int result = 0;
        try {
            result = depotHeadMapperEx.getStatementAccountCount(beginTime, endTime, organId, organArray, supplierType, type, subType, typeBack, subTypeBack, billType);
        } catch (Exception e) {
            JshException.readFail(logger, e);
        }
        return result;
    }

    public List<DepotHeadVo4StatementAccount> getStatementAccountTotalPay(String beginTime, String endTime, Integer organId,
                                                                          String[] organArray, String supplierType,
                                                                          String type, String subType, String typeBack, String subTypeBack, String billType) {
        List<DepotHeadVo4StatementAccount> list = null;
        try {
            list = depotHeadMapperEx.getStatementAccountTotalPay(beginTime, endTime, organId, organArray, supplierType, type, subType, typeBack, subTypeBack, billType);
        } catch (Exception e) {
            JshException.readFail(logger, e);
        }
        return list;
    }

    public List<DepotHeadVo4List> getDetailByNumber(String number, HttpServletRequest request) throws Exception {
        List<DepotHeadVo4List> resList = new ArrayList<>();
        try {
            Long userId = userService.getUserId(request);
            String priceLimit = userService.getRoleTypeByUserId(userId).getPriceLimit();
            Map<Long, String> personMap = personService.getPersonMap();
            Map<Long, String> accountMap = accountService.getAccountMap();
            List<DepotHeadVo4List> list = depotHeadMapperEx.getDetailByNumber(number);
            if (null != list) {
                List<Long> idList = new ArrayList<>();
                List<String> numberList = new ArrayList<>();
                for (DepotHeadVo4List dh : list) {
                    idList.add(dh.getId());
                    numberList.add(dh.getNumber());
                }
                //通过批量查询去构造map
                Map<Long, Integer> financialBillNoMap = getFinancialBillNoMapByBillIdList(idList);
                Map<String, Integer> billSizeMap = getBillSizeMapByLinkNumberList(numberList);
                Map<Long, String> materialsListMap = findMaterialsListMapByHeaderIdList(idList);
                DepotHeadVo4List dh = list.get(0);
                String billCategory = getBillCategory(dh.getSubType());
                if (accountMap != null && StringUtil.isNotEmpty(dh.getAccountIdList()) && StringUtil.isNotEmpty(dh.getAccountMoneyList())) {
                    String accountStr = accountService.getAccountStrByIdAndMoney(accountMap, dh.getAccountIdList(), dh.getAccountMoneyList());
                    dh.setAccountName(accountStr);
                }
                if (dh.getAccountIdList() != null) {
                    String accountidlistStr = dh.getAccountIdList().replace("[", "").replace("]", "").replaceAll("\"", "");
                    dh.setAccountIdList(accountidlistStr);
                }
                if (dh.getAccountMoneyList() != null) {
                    String accountmoneylistStr = dh.getAccountMoneyList().replace("[", "").replace("]", "").replaceAll("\"", "");
                    dh.setAccountMoneyList(accountmoneylistStr);
                }
                if (dh.getChangeAmount() != null) {
                    dh.setChangeAmount(roleService.parseBillPriceByLimit(dh.getChangeAmount().abs(), billCategory, priceLimit, request));
                } else {
                    dh.setChangeAmount(BigDecimal.ZERO);
                }
                if (dh.getTotalPrice() != null) {
                    dh.setTotalPrice(roleService.parseBillPriceByLimit(dh.getTotalPrice().abs(), billCategory, priceLimit, request));
                }
                BigDecimal discountLastMoney = dh.getDiscountLastMoney() != null ? dh.getDiscountLastMoney() : BigDecimal.ZERO;
                dh.setDiscountLastMoney(roleService.parseBillPriceByLimit(discountLastMoney, billCategory, priceLimit, request));
                BigDecimal backAmount = dh.getBackAmount() != null ? dh.getBackAmount() : BigDecimal.ZERO;
                dh.setBackAmount(roleService.parseBillPriceByLimit(backAmount, billCategory, priceLimit, request));
                if (dh.getDeposit() == null) {
                    dh.setDeposit(BigDecimal.ZERO);
                } else {
                    dh.setDeposit(roleService.parseBillPriceByLimit(dh.getDeposit(), billCategory, priceLimit, request));
                }
                //欠款计算
                BigDecimal otherMoney = dh.getOtherMoney() != null ? dh.getOtherMoney() : BigDecimal.ZERO;
                BigDecimal deposit = dh.getDeposit() != null ? dh.getDeposit() : BigDecimal.ZERO;
                BigDecimal changeAmount = dh.getChangeAmount() != null ? dh.getChangeAmount() : BigDecimal.ZERO;
                BigDecimal debt = discountLastMoney.add(otherMoney).subtract((deposit.add(changeAmount)));
                dh.setDebt(roleService.parseBillPriceByLimit(debt, billCategory, priceLimit, request));
                //是否有付款单或收款单
                if (financialBillNoMap != null) {
                    Integer financialBillNoSize = financialBillNoMap.get(dh.getId());
                    dh.setHasFinancialFlag(financialBillNoSize != null && financialBillNoSize > 0);
                }
                //是否有退款单
                if (billSizeMap != null) {
                    Integer billListSize = billSizeMap.get(dh.getNumber());
                    dh.setHasBackFlag(billListSize != null && billListSize > 0);
                }
                if (StringUtil.isNotEmpty(dh.getSalesMan())) {
                    dh.setSalesManStr(personService.getPersonByMapAndIds(personMap, dh.getSalesMan()));
                }
                if (dh.getOperTime() != null) {
                    dh.setOperTimeStr(getCenternTime(dh.getOperTime()));
                }
                //商品信息简述
                if (materialsListMap != null) {
                    dh.setMaterialsList(materialsListMap.get(dh.getId()));
                }
                dh.setCreatorName(userService.getUser(dh.getCreator()).getUsername());
                resList.add(dh);
            }
        } catch (Exception e) {
            JshException.readFail(logger, e);
        }
        return resList;
    }

    /**
     * 查询除当前单据之外的关联单据列表
     *
     * @param linkNumber
     * @param number
     * @return
     * @throws Exception
     */
    public List<DepotHead> getListByLinkNumberExceptCurrent(String linkNumber, String number, String type) throws Exception {
        DepotHeadExample example = new DepotHeadExample();
        example.createCriteria().andLinkNumberEqualTo(linkNumber).andNumberNotEqualTo(number).andTypeEqualTo(type)
                .andDeleteFlagNotEqualTo(BusinessConstants.DELETE_FLAG_DELETED);
        return depotHeadMapper.selectByExample(example);
    }

    /**
     * 根据原单号查询关联的单据列表(批量)
     *
     * @param linkNumberList
     * @return
     * @throws Exception
     */
    public List<DepotHead> getBillListByLinkNumberList(List<String> linkNumberList) throws Exception {
        if (linkNumberList != null && linkNumberList.size() > 0) {
            DepotHeadExample example = new DepotHeadExample();
            example.createCriteria().andLinkNumberIn(linkNumberList).andDeleteFlagNotEqualTo(BusinessConstants.DELETE_FLAG_DELETED);
            return depotHeadMapper.selectByExample(example);
        } else {
            return new ArrayList<>();
        }
    }

    /**
     * 根据原单号查询关联的单据列表
     *
     * @param linkNumber
     * @return
     * @throws Exception
     */
    public List<DepotHead> getBillListByLinkNumber(String linkNumber) throws Exception {
        DepotHeadExample example = new DepotHeadExample();
        example.createCriteria().andLinkNumberEqualTo(linkNumber).andDeleteFlagNotEqualTo(BusinessConstants.DELETE_FLAG_DELETED);
        return depotHeadMapper.selectByExample(example);
    }

    /**
     * 根据原单号查询关联的单据列表(排除当前的单据编号)
     *
     * @param linkNumber
     * @return
     * @throws Exception
     */
    public List<DepotHead> getBillListByLinkNumberExceptNumber(String linkNumber, String number) throws Exception {
        DepotHeadExample example = new DepotHeadExample();
        example.createCriteria().andLinkNumberEqualTo(linkNumber).andNumberNotEqualTo(number).andDeleteFlagNotEqualTo(BusinessConstants.DELETE_FLAG_DELETED);
        return depotHeadMapper.selectByExample(example);
    }

    /**
     * 新增单据主表及单据子表信息
     *
     * @param beanJson
     * @param rows
     * @param request
     * @throws Exception
     */
    @Transactional(value = "transactionManager", rollbackFor = Exception.class)
    public void addDepotHeadAndDetail(String beanJson, String rows,
                                      HttpServletRequest request) throws Exception {
        /**处理单据主表数据*/
        DepotHead depotHead = JSONObject.parseObject(beanJson, DepotHead.class);
        //校验单号是否重复
        if (checkIsBillNumberExist(0L, depotHead.getNumber()) > 0) {
            throw new BusinessRunTimeException(ExceptionConstants.DEPOT_HEAD_BILL_NUMBER_EXIST_CODE,
                    String.format(ExceptionConstants.DEPOT_HEAD_BILL_NUMBER_EXIST_MSG));
        }
        String subType = depotHead.getSubType();
        //结算账户校验
        if ("采购".equals(subType) || "采购退货".equals(subType) || "销售".equals(subType) || "销售退货".equals(subType)) {
            if (StringUtil.isEmpty(depotHead.getAccountIdList()) && depotHead.getAccountId() == null) {
                throw new BusinessRunTimeException(ExceptionConstants.DEPOT_HEAD_ACCOUNT_FAILED_CODE,
                        String.format(ExceptionConstants.DEPOT_HEAD_ACCOUNT_FAILED_MSG));
            }
        }
        //判断用户是否已经登录过，登录过不再处理
        User userInfo = userService.getCurrentUser();
        depotHead.setCreator(userInfo == null ? null : userInfo.getId());
        depotHead.setSalesMan(userInfo.getUsername());
        depotHead.setCreateTime(new Timestamp(System.currentTimeMillis()));
        if (StringUtil.isEmpty(depotHead.getStatus())) {
            depotHead.setStatus(BusinessConstants.BILLS_STATUS_UN_AUDIT);
        }
        depotHead.setPurchaseStatus(BusinessConstants.BILLS_STATUS_UN_AUDIT);
        depotHead.setPayType(depotHead.getPayType() == null ? "现付" : depotHead.getPayType());
        if (StringUtil.isNotEmpty(depotHead.getAccountIdList())) {
            depotHead.setAccountIdList(depotHead.getAccountIdList().replace("[", "").replace("]", "").replaceAll("\"", ""));
        }
        if (StringUtil.isNotEmpty(depotHead.getAccountMoneyList())) {
            //校验多账户的结算金额
            String accountMoneyList = depotHead.getAccountMoneyList().replace("[", "").replace("]", "").replaceAll("\"", "");
            BigDecimal sum = StringUtil.getArrSum(accountMoneyList.split(","));
            BigDecimal manyAccountSum = sum.abs();
            if (manyAccountSum.compareTo(depotHead.getChangeAmount().abs()) != 0) {
                throw new BusinessRunTimeException(ExceptionConstants.DEPOT_HEAD_MANY_ACCOUNT_FAILED_CODE,
                        String.format(ExceptionConstants.DEPOT_HEAD_MANY_ACCOUNT_FAILED_MSG));
            }
            depotHead.setAccountMoneyList(accountMoneyList);
        }
        //校验累计扣除订金是否超出订单中的金额
        if (depotHead.getDeposit() != null && StringUtil.isNotEmpty(depotHead.getLinkNumber())) {
            BigDecimal finishDeposit = depotHeadMapperEx.getFinishDepositByNumberExceptCurrent(depotHead.getLinkNumber(), depotHead.getNumber());
            //订单中的订金金额
            BigDecimal changeAmount = getDepotHead(depotHead.getLinkNumber()).getChangeAmount();
            if (changeAmount != null) {
                BigDecimal preDeposit = changeAmount.abs();
                if (depotHead.getDeposit().add(finishDeposit).compareTo(preDeposit) > 0) {
                    throw new BusinessRunTimeException(ExceptionConstants.DEPOT_HEAD_DEPOSIT_OVER_PRE_CODE,
                            String.format(ExceptionConstants.DEPOT_HEAD_DEPOSIT_OVER_PRE_MSG));
                }
            }
        }
        //校验附件的数量
        if (StringUtil.isNotEmpty(depotHead.getFileName())) {
            String[] fileArr = depotHead.getFileName().split(",");
            if (fileArr.length > 4) {
                throw new BusinessRunTimeException(ExceptionConstants.DEPOT_HEAD_FILE_NUM_LIMIT_CODE,
                        String.format(ExceptionConstants.DEPOT_HEAD_FILE_NUM_LIMIT_MSG, 4));
            }
        }
        try {
            depotHeadNewService.saveOrUpdate(depotHead);
        } catch (Exception e) {
            JshException.writeFail(logger, e);
        }
        /**入库和出库处理预付款信息*/
        if (BusinessConstants.PAY_TYPE_PREPAID.equals(depotHead.getPayType())) {
            if (depotHead.getOrganId() != null) {
                BigDecimal currentAdvanceIn = supplierService.getSupplier(depotHead.getOrganId()).getAdvanceIn();
                if (currentAdvanceIn.compareTo(depotHead.getTotalPrice()) >= 0) {
                    supplierService.updateAdvanceIn(depotHead.getOrganId(), BigDecimal.ZERO.subtract(depotHead.getTotalPrice()));
                } else {
                    throw new BusinessRunTimeException(ExceptionConstants.DEPOT_HEAD_MEMBER_PAY_LACK_CODE,
                            String.format(ExceptionConstants.DEPOT_HEAD_MEMBER_PAY_LACK_MSG));
                }
            }
        }
        //根据单据编号查询单据id
        DepotHeadExample dhExample = new DepotHeadExample();
        dhExample.createCriteria().andNumberEqualTo(depotHead.getNumber()).andDeleteFlagNotEqualTo(BusinessConstants.DELETE_FLAG_DELETED);
        List<DepotHead> list = depotHeadMapper.selectByExample(dhExample);
        if (list != null) {
            Long headId = list.get(0).getId();
            /**入库和出库处理单据子表信息*/
            depotItemService.saveDetials(rows, headId, "add", request);
        }
        logService.insertLog(billLogModule(depotHead), buildAddBillLogContent(depotHead, rows), request);
    }

    /**
     * 更新单据主表及单据子表信息
     *
     * @param beanJson
     * @param rows
     * @param request
     * @throws Exception
     */
    @Transactional(value = "transactionManager", rollbackFor = Exception.class)
    public void updateDepotHeadAndDetail(String beanJson, String rows, HttpServletRequest request) throws Exception {
        /**更新单据主表信息*/
        DepotHead depotHead = JSONObject.parseObject(beanJson, DepotHead.class);
        //校验单号是否重复
        if (checkIsBillNumberExist(depotHead.getId(), depotHead.getNumber()) > 0) {
            throw new BusinessRunTimeException(ExceptionConstants.DEPOT_HEAD_BILL_NUMBER_EXIST_CODE,
                    String.format(ExceptionConstants.DEPOT_HEAD_BILL_NUMBER_EXIST_MSG));
        }
        DepotHead oldHead = getDepotHead(depotHead.getId());
        //校验单据状态，如何不是未审核则提示
        if (!"0".equals(oldHead.getStatus())) {
            throw new BusinessRunTimeException(ExceptionConstants.DEPOT_HEAD_BILL_CANNOT_EDIT_CODE,
                    String.format(ExceptionConstants.DEPOT_HEAD_BILL_CANNOT_EDIT_MSG));
        }
        List<DepotItemVo4WithInfoEx> oldDetails = null;
        if (BusinessConstants.SUB_TYPE_SALES_ORDER.equals(oldHead.getSubType())
                || BusinessConstants.SUB_TYPE_SALES_ORDER.equals(depotHead.getSubType())) {
            oldDetails = depotItemService.getDetailList(depotHead.getId());
        }
        //获取之前的金额数据
        BigDecimal preTotalPrice = oldHead.getTotalPrice() == null ? BigDecimal.ZERO : oldHead.getTotalPrice().abs();
        String subType = depotHead.getSubType();
        //结算账户校验
        if ("采购".equals(subType) || "采购退货".equals(subType) || "销售".equals(subType) || "销售退货".equals(subType)) {
            if (StringUtil.isEmpty(depotHead.getAccountIdList()) && depotHead.getAccountId() == null) {
                throw new BusinessRunTimeException(ExceptionConstants.DEPOT_HEAD_ACCOUNT_FAILED_CODE,
                        String.format(ExceptionConstants.DEPOT_HEAD_ACCOUNT_FAILED_MSG));
            }
        }
        if (StringUtil.isNotEmpty(depotHead.getAccountIdList())) {
            depotHead.setAccountIdList(depotHead.getAccountIdList().replace("[", "").replace("]", "").replaceAll("\"", ""));
        }
        if (StringUtil.isNotEmpty(depotHead.getAccountMoneyList())) {
            //校验多账户的结算金额
            String accountMoneyList = depotHead.getAccountMoneyList().replace("[", "").replace("]", "").replaceAll("\"", "");
            BigDecimal sum = StringUtil.getArrSum(accountMoneyList.split(","));
            BigDecimal manyAccountSum = sum.abs();
            if (manyAccountSum.compareTo(depotHead.getChangeAmount().abs()) != 0) {
                throw new BusinessRunTimeException(ExceptionConstants.DEPOT_HEAD_MANY_ACCOUNT_FAILED_CODE,
                        String.format(ExceptionConstants.DEPOT_HEAD_MANY_ACCOUNT_FAILED_MSG));
            }
            depotHead.setAccountMoneyList(accountMoneyList);
        }
        //校验累计扣除订金是否超出订单中的金额
        if (depotHead.getDeposit() != null && StringUtil.isNotEmpty(depotHead.getLinkNumber())) {
            BigDecimal finishDeposit = depotHeadMapperEx.getFinishDepositByNumberExceptCurrent(depotHead.getLinkNumber(), depotHead.getNumber());
            //订单中的订金金额
            BigDecimal changeAmount = getDepotHead(depotHead.getLinkNumber()).getChangeAmount();
            if (changeAmount != null) {
                BigDecimal preDeposit = changeAmount.abs();
                if (depotHead.getDeposit().add(finishDeposit).compareTo(preDeposit) > 0) {
                    throw new BusinessRunTimeException(ExceptionConstants.DEPOT_HEAD_DEPOSIT_OVER_PRE_CODE,
                            String.format(ExceptionConstants.DEPOT_HEAD_DEPOSIT_OVER_PRE_MSG));
                }
            }
        }
        //校验附件的数量
        if (StringUtil.isNotEmpty(depotHead.getFileName())) {
            String[] fileArr = depotHead.getFileName().split(",");
            if (fileArr.length > 4) {
                throw new BusinessRunTimeException(ExceptionConstants.DEPOT_HEAD_FILE_NUM_LIMIT_CODE,
                        String.format(ExceptionConstants.DEPOT_HEAD_FILE_NUM_LIMIT_MSG, 4));
            }
        }
        try {
            depotHeadMapper.updateByPrimaryKeySelective(depotHead);
        } catch (Exception e) {
            JshException.writeFail(logger, e);
        }
        //如果存在多账户结算需要将原账户的id置空
        if (StringUtil.isNotEmpty(depotHead.getAccountIdList())) {
            depotHeadMapperEx.setAccountIdToNull(depotHead.getId());
        }
        /**入库和出库处理预付款信息*/
        if (BusinessConstants.PAY_TYPE_PREPAID.equals(depotHead.getPayType())) {
            if (depotHead.getOrganId() != null) {
                BigDecimal currentAdvanceIn = supplierService.getSupplier(depotHead.getOrganId()).getAdvanceIn();
                if (currentAdvanceIn.compareTo(depotHead.getTotalPrice()) >= 0) {
                    supplierService.updateAdvanceIn(depotHead.getOrganId(), BigDecimal.ZERO.subtract(depotHead.getTotalPrice().subtract(preTotalPrice)));
                } else {
                    throw new BusinessRunTimeException(ExceptionConstants.DEPOT_HEAD_MEMBER_PAY_LACK_CODE,
                            String.format(ExceptionConstants.DEPOT_HEAD_MEMBER_PAY_LACK_MSG));
                }
            }
        }
        /**入库和出库处理单据子表信息*/
        depotItemService.saveDetials(rows, depotHead.getId(), "update", request);
        logService.insertLog(billLogModule(depotHead), buildEditBillLogContent(oldHead, depotHead, oldDetails, rows), request);
    }

    private static final int LOG_CONTENT_MAX = 4800;

    private HttpServletRequest currentRequest() {
        return ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
    }

    private String billLogModule(DepotHead head) {
        if (head != null && BusinessConstants.SUB_TYPE_SALES_ORDER.equals(head.getSubType())) {
            return "销售订单";
        }
        return "单据";
    }

    private String billStatusName(String status) {
        if ("0".equals(status)) {
            return "暂存";
        }
        if ("1".equals(status)) {
            return "财务已归档";
        }
        if ("9".equals(status)) {
            return "业务员已提交";
        }
        if ("4".equals(status)) {
            return "仓库已提交";
        }
        if ("2".equals(status)) {
            return "完成";
        }
        if ("3".equals(status)) {
            return "部分完成";
        }
        return status == null ? "" : status;
    }

    private int billFileCount(String fileName) {
        if (StringUtil.isEmpty(fileName)) {
            return 0;
        }
        return fileName.split(",").length;
    }

    private String moneyText(BigDecimal money) {
        return money == null ? "0" : money.stripTrailingZeros().toPlainString();
    }

    private boolean moneyChanged(BigDecimal left, BigDecimal right) {
        BigDecimal a = left == null ? BigDecimal.ZERO : left;
        BigDecimal b = right == null ? BigDecimal.ZERO : right;
        return a.compareTo(b) != 0;
    }

    private String textOrEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private String truncateLogContent(String content) {
        if (content == null) {
            return "";
        }
        if (content.length() <= LOG_CONTENT_MAX) {
            return content;
        }
        String suffix = "…(已截断)";
        int keep = LOG_CONTENT_MAX - suffix.length();
        if (keep < 0) {
            keep = 0;
        }
        return content.substring(0, keep) + suffix;
    }

    private Map<String, JSONObject> parseSaleOrderRowMap(String rows) {
        Map<String, JSONObject> map = new LinkedHashMap<>();
        if (StringUtil.isEmpty(rows)) {
            return map;
        }
        try {
            JSONArray arr = JSONArray.parseArray(rows);
            if (arr == null) {
                return map;
            }
            for (int i = 0; i < arr.size(); i++) {
                JSONObject row = JSONObject.parseObject(arr.getString(i));
                if (row == null) {
                    continue;
                }
                String barCode = row.getString("barCode");
                if (StringUtil.isEmpty(barCode)) {
                    continue;
                }
                map.put(barCode, row);
            }
        } catch (Exception e) {
            logger.warn("解析销售订单明细失败，跳过明细日志", e);
        }
        return map;
    }

    private Map<String, JSONObject> toOldSaleOrderRowMap(List<DepotItemVo4WithInfoEx> oldList) {
        Map<String, JSONObject> map = new LinkedHashMap<>();
        if (oldList == null) {
            return map;
        }
        for (DepotItemVo4WithInfoEx item : oldList) {
            if (item == null || StringUtil.isEmpty(item.getBarCode())) {
                continue;
            }
            JSONObject row = new JSONObject();
            row.put("barCode", item.getBarCode());
            row.put("operNumber", item.getOperNumber());
            row.put("unitPrice", item.getUnitPrice());
            row.put("allPrice", item.getAllPrice());
            row.put("taxLastMoney", item.getTaxLastMoney());
            row.put("remark", item.getRemark());
            map.put(item.getBarCode(), row);
        }
        return map;
    }

    private String buildSaleOrderDetailSummary(String rows) {
        Map<String, JSONObject> newMap = parseSaleOrderRowMap(rows);
        if (newMap.isEmpty()) {
            return " 明细:0行";
        }
        StringBuilder sb = new StringBuilder(" 明细:").append(newMap.size()).append("行");
        int i = 0;
        for (Map.Entry<String, JSONObject> entry : newMap.entrySet()) {
            if (i >= 5) {
                sb.append(" …");
                break;
            }
            JSONObject row = entry.getValue();
            sb.append(" [").append(entry.getKey())
                    .append(" 数量").append(moneyText(row.getBigDecimal("operNumber")));
            BigDecimal lineMoney = row.getBigDecimal("taxLastMoney");
            if (lineMoney == null) {
                lineMoney = row.getBigDecimal("allPrice");
            }
            if (lineMoney != null) {
                sb.append(" 金额").append(moneyText(lineMoney));
            }
            sb.append("]");
            i++;
        }
        return sb.toString();
    }

    private String buildSaleOrderDetailDiff(List<DepotItemVo4WithInfoEx> oldList, String rows) {
        Map<String, JSONObject> oldMap = toOldSaleOrderRowMap(oldList);
        Map<String, JSONObject> newMap = parseSaleOrderRowMap(rows);
        if (oldMap.isEmpty() && newMap.isEmpty()) {
            return "";
        }
        List<String> changes = new ArrayList<>();
        for (Map.Entry<String, JSONObject> entry : newMap.entrySet()) {
            String barCode = entry.getKey();
            JSONObject neu = entry.getValue();
            JSONObject old = oldMap.get(barCode);
            if (old == null) {
                StringBuilder add = new StringBuilder("增[").append(barCode)
                        .append(" 数量").append(moneyText(neu.getBigDecimal("operNumber")));
                BigDecimal lineMoney = neu.getBigDecimal("taxLastMoney");
                if (lineMoney == null) {
                    lineMoney = neu.getBigDecimal("allPrice");
                }
                if (lineMoney != null) {
                    add.append(" 金额").append(moneyText(lineMoney));
                }
                add.append("]");
                changes.add(add.toString());
                continue;
            }
            StringBuilder edit = new StringBuilder();
            if (moneyChanged(old.getBigDecimal("operNumber"), neu.getBigDecimal("operNumber"))) {
                edit.append(" 数量").append(moneyText(old.getBigDecimal("operNumber")))
                        .append("→").append(moneyText(neu.getBigDecimal("operNumber")));
            }
            if (moneyChanged(old.getBigDecimal("unitPrice"), neu.getBigDecimal("unitPrice"))) {
                edit.append(" 单价").append(moneyText(old.getBigDecimal("unitPrice")))
                        .append("→").append(moneyText(neu.getBigDecimal("unitPrice")));
            }
            BigDecimal oldMoney = old.getBigDecimal("taxLastMoney");
            if (oldMoney == null) {
                oldMoney = old.getBigDecimal("allPrice");
            }
            BigDecimal newMoney = neu.getBigDecimal("taxLastMoney");
            if (newMoney == null) {
                newMoney = neu.getBigDecimal("allPrice");
            }
            if (moneyChanged(oldMoney, newMoney)) {
                edit.append(" 金额").append(moneyText(oldMoney)).append("→").append(moneyText(newMoney));
            }
            String oldRemark = textOrEmpty(old.getString("remark"));
            String newRemark = textOrEmpty(neu.getString("remark"));
            if (!oldRemark.equals(newRemark)) {
                edit.append(" 备注变更");
            }
            if (edit.length() > 0) {
                changes.add("改[" + barCode + edit + "]");
            }
        }
        for (Map.Entry<String, JSONObject> entry : oldMap.entrySet()) {
            if (newMap.containsKey(entry.getKey())) {
                continue;
            }
            JSONObject old = entry.getValue();
            changes.add("删[" + entry.getKey()
                    + " 数量" + moneyText(old.getBigDecimal("operNumber")) + "]");
        }
        if (changes.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(" |");
        for (String change : changes) {
            sb.append(" ").append(change);
        }
        return sb.toString();
    }

    private String buildAddBillLogContent(DepotHead head, String rows) {
        StringBuilder sb = new StringBuilder(BusinessConstants.LOG_OPERATION_TYPE_ADD)
                .append(head.getNumber());
        if (BusinessConstants.SUB_TYPE_SALES_ORDER.equals(head.getSubType())) {
            sb.append(" 金额:").append(moneyText(head.getDiscountLastMoney()))
                    .append(" 附件:").append(billFileCount(head.getFileName()));
            sb.append(buildSaleOrderDetailSummary(rows));
        }
        return truncateLogContent(sb.toString());
    }

    private String buildEditBillLogContent(DepotHead oldHead, DepotHead newHead,
                                           List<DepotItemVo4WithInfoEx> oldDetails, String rows) {
        StringBuilder sb = new StringBuilder(BusinessConstants.LOG_OPERATION_TYPE_EDIT)
                .append(newHead.getNumber());
        boolean saleOrder = BusinessConstants.SUB_TYPE_SALES_ORDER.equals(newHead.getSubType())
                || (oldHead != null && BusinessConstants.SUB_TYPE_SALES_ORDER.equals(oldHead.getSubType()));
        if (saleOrder) {
            if (moneyChanged(oldHead.getDiscountLastMoney(), newHead.getDiscountLastMoney())) {
                sb.append(" 金额:").append(moneyText(oldHead.getDiscountLastMoney()))
                        .append("→").append(moneyText(newHead.getDiscountLastMoney()));
            }
            if (moneyChanged(oldHead.getTotalPrice(), newHead.getTotalPrice())) {
                sb.append(" 合计:").append(moneyText(oldHead.getTotalPrice()))
                        .append("→").append(moneyText(newHead.getTotalPrice()));
            }
            String oldFile = oldHead.getFileName() == null ? "" : oldHead.getFileName();
            String newFile = newHead.getFileName() == null ? "" : newHead.getFileName();
            if (!oldFile.equals(newFile)) {
                sb.append(" 附件:").append(billFileCount(oldFile)).append("→").append(billFileCount(newFile));
            }
            String detailDiff = buildSaleOrderDetailDiff(oldDetails, rows);
            if (StringUtil.isNotEmpty(detailDiff)) {
                sb.append(detailDiff);
            }
        }
        return truncateLogContent(sb.toString());
    }

    /**
     * 退货单对应的原单实际欠款（这里面要除去收付款的金额）
     *
     * @param linkNumber 原单单号
     * @param number     当前单号
     * @return
     */
    public BigDecimal getOriginalRealDebt(String linkNumber, String number) throws Exception {
        DepotHead depotHead = getDepotHead(linkNumber);
        BigDecimal discountLastMoney = depotHead.getDiscountLastMoney() != null ? depotHead.getDiscountLastMoney() : BigDecimal.ZERO;
        BigDecimal otherMoney = depotHead.getOtherMoney() != null ? depotHead.getOtherMoney() : BigDecimal.ZERO;
        BigDecimal deposit = depotHead.getDeposit() != null ? depotHead.getDeposit() : BigDecimal.ZERO;
        BigDecimal changeAmount = depotHead.getChangeAmount() != null ? depotHead.getChangeAmount().abs() : BigDecimal.ZERO;
        //原单欠款
        BigDecimal debt = discountLastMoney.add(otherMoney).subtract((deposit.add(changeAmount)));
        //完成欠款
        BigDecimal finishDebt = accountItemService.getEachAmountByBillId(depotHead.getId());
        finishDebt = finishDebt != null ? finishDebt : BigDecimal.ZERO;
        //原单对应的退货单欠款(总数)
        List<DepotHead> billList = getBillListByLinkNumberExceptNumber(linkNumber, number);
        BigDecimal allBillDebt = BigDecimal.ZERO;
        for (DepotHead dh : billList) {
            BigDecimal billDiscountLastMoney = dh.getDiscountLastMoney() != null ? dh.getDiscountLastMoney() : BigDecimal.ZERO;
            BigDecimal billOtherMoney = dh.getOtherMoney() != null ? dh.getOtherMoney() : BigDecimal.ZERO;
            BigDecimal billDeposit = dh.getDeposit() != null ? dh.getDeposit() : BigDecimal.ZERO;
            BigDecimal billChangeAmount = dh.getChangeAmount() != null ? dh.getChangeAmount().abs() : BigDecimal.ZERO;
            BigDecimal billDebt = billDiscountLastMoney.add(billOtherMoney).subtract((billDeposit.add(billChangeAmount)));
            allBillDebt = allBillDebt.add(billDebt);
        }
        //原单实际欠款
        return debt.subtract(finishDebt).subtract(allBillDebt);
    }
// old
//    public Map<String, Object> getBuyAndSaleStatistics(String today, String monthFirstDay, String yesterdayBegin, String yesterdayEnd,
//                                                       String yearBegin, String yearEnd, String roleType, HttpServletRequest request) throws Exception {
//        Long userId = userService.getUserId(request);
//        String priceLimit = userService.getRoleTypeByUserId(userId).getPriceLimit();
//        String[] creatorArray = getCreatorArray(roleType);
//        Map<String, Object> map = new HashMap<>();
//
//
//        //今日
//        BigDecimal todayBuy = getBuyAndSaleBasicStatistics("入库", "采购",
//                1, today, getNow3(), creatorArray); //今日采购入库
//        BigDecimal todayBuyBack = getBuyAndSaleBasicStatistics("出库", "采购退货",
//                1, today, getNow3(), creatorArray); //今日采购退货
//        BigDecimal todaySale = getBuyAndSaleBasicStatistics("出库", "销售",
//                1, today, getNow3(), creatorArray); //今日销售出库
//        BigDecimal todaySaleBack = getBuyAndSaleBasicStatistics("入库", "销售退货",
//                1, today, getNow3(), creatorArray); //今日销售退货
//        BigDecimal todayRetailSale = getBuyAndSaleRetailStatistics("出库", "零售",
//                today, getNow3(), creatorArray); //今日零售出库
//        BigDecimal todayRetailSaleBack = getBuyAndSaleRetailStatistics("入库", "零售退货",
//                today, getNow3(), creatorArray); //今日零售退货
//        //本月
//        BigDecimal monthBuy = getBuyAndSaleBasicStatistics("入库", "采购",
//                1, monthFirstDay, getNow3(), creatorArray); //本月采购入库
//        BigDecimal monthBuyBack = getBuyAndSaleBasicStatistics("出库", "采购退货",
//                1, monthFirstDay, getNow3(), creatorArray); //本月采购退货
//        BigDecimal monthSale = getBuyAndSaleBasicStatistics("出库", "销售",
//                1, monthFirstDay, getNow3(), creatorArray); //本月销售出库
//        BigDecimal monthSaleBack = getBuyAndSaleBasicStatistics("入库", "销售退货",
//                1, monthFirstDay, getNow3(), creatorArray); //本月销售退货
//        BigDecimal monthRetailSale = getBuyAndSaleRetailStatistics("出库", "零售",
//                monthFirstDay, getNow3(), creatorArray); //本月零售出库
//        BigDecimal monthRetailSaleBack = getBuyAndSaleRetailStatistics("入库", "零售退货",
//                monthFirstDay, getNow3(), creatorArray); //本月零售退货
//        //昨日
//        BigDecimal yesterdayBuy = getBuyAndSaleBasicStatistics("入库", "采购",
//                1, yesterdayBegin, yesterdayEnd, creatorArray); //昨日采购入库
//        BigDecimal yesterdayBuyBack = getBuyAndSaleBasicStatistics("出库", "采购退货",
//                1, yesterdayBegin, yesterdayEnd, creatorArray); //昨日采购退货
//        BigDecimal yesterdaySale = getBuyAndSaleBasicStatistics("出库", "销售",
//                1, yesterdayBegin, yesterdayEnd, creatorArray); //昨日销售出库
//        BigDecimal yesterdaySaleBack = getBuyAndSaleBasicStatistics("入库", "销售退货",
//                1, yesterdayBegin, yesterdayEnd, creatorArray); //昨日销售退货
//        BigDecimal yesterdayRetailSale = getBuyAndSaleRetailStatistics("出库", "零售",
//                yesterdayBegin, yesterdayEnd, creatorArray); //昨日零售出库
//        BigDecimal yesterdayRetailSaleBack = getBuyAndSaleRetailStatistics("入库", "零售退货",
//                yesterdayBegin, yesterdayEnd, creatorArray); //昨日零售退货
//        //今年
//        BigDecimal yearBuy = getBuyAndSaleBasicStatistics("入库", "采购",
//                1, yearBegin, yearEnd, creatorArray); //今年采购入库
//        BigDecimal yearBuyBack = getBuyAndSaleBasicStatistics("出库", "采购退货",
//                1, yearBegin, yearEnd, creatorArray); //今年采购退货
//        BigDecimal yearSale = getBuyAndSaleBasicStatistics("出库", "销售",
//                1, yearBegin, yearEnd, creatorArray); //今年销售出库
//        BigDecimal yearSaleBack = getBuyAndSaleBasicStatistics("入库", "销售退货",
//                1, yearBegin, yearEnd, creatorArray); //今年销售退货
//        BigDecimal yearRetailSale = getBuyAndSaleRetailStatistics("出库", "零售",
//                yearBegin, yearEnd, creatorArray); //今年零售出库
//        BigDecimal yearRetailSaleBack = getBuyAndSaleRetailStatistics("入库", "零售退货",
//                yearBegin, yearEnd, creatorArray); //今年零售退货
//        map.put("todayBuy", roleService.parseHomePriceByLimit(todayBuy.subtract(todayBuyBack), "buy", priceLimit, "***", request));
//        map.put("todaySale", roleService.parseHomePriceByLimit(todaySale.subtract(todaySaleBack), "sale", priceLimit, "***", request));
//        map.put("todayRetailSale", roleService.parseHomePriceByLimit(todayRetailSale.subtract(todayRetailSaleBack), "retail", priceLimit, "***", request));
//        map.put("monthBuy", roleService.parseHomePriceByLimit(monthBuy.subtract(monthBuyBack), "buy", priceLimit, "***", request));
//        map.put("monthSale", roleService.parseHomePriceByLimit(monthSale.subtract(monthSaleBack), "sale", priceLimit, "***", request));
//        map.put("monthRetailSale", roleService.parseHomePriceByLimit(monthRetailSale.subtract(monthRetailSaleBack), "retail", priceLimit, "***", request));
//        map.put("yesterdayBuy", roleService.parseHomePriceByLimit(yesterdayBuy.subtract(yesterdayBuyBack), "buy", priceLimit, "***", request));
//        map.put("yesterdaySale", roleService.parseHomePriceByLimit(yesterdaySale.subtract(yesterdaySaleBack), "sale", priceLimit, "***", request));
//        map.put("yesterdayRetailSale", roleService.parseHomePriceByLimit(yesterdayRetailSale.subtract(yesterdayRetailSaleBack), "retail", priceLimit, "***", request));
//        map.put("yearBuy", roleService.parseHomePriceByLimit(yearBuy.subtract(yearBuyBack), "buy", priceLimit, "***", request));
//        map.put("yearSale", roleService.parseHomePriceByLimit(yearSale.subtract(yearSaleBack), "sale", priceLimit, "***", request));
//        map.put("yearRetailSale", roleService.parseHomePriceByLimit(yearRetailSale.subtract(yearRetailSaleBack), "retail", priceLimit, "***", request));
//
//
////        印刷总价
//
//        return map;
//    }


    public Map<String, Object> getBuyAndSaleStatistics(String today, String monthFirstDay, String yesterdayBegin, String yesterdayEnd,
                                                       String yearBegin, String yearEnd, String roleType, HttpServletRequest request, String deptName) throws Exception {
        User userInfo = userService.getCurrentUser();
        List<Map<String, String>> users = Lists.newArrayList();
        Map<String, Object> map = new HashMap<>();
        QueryWrapper<DepotHead> queryYear = new QueryWrapper<>();
//        Stopwatch watch = Stopwatch.createStarted();
        if (StrUtil.equals(deptName, "全部") || StrUtil.isBlank(deptName)) {
            users = userMapperEx.selectConditionUserList(null);
        } else if (StrUtil.contains(deptName, "销售")) {
            users = userMapperEx.selectConditionUserList(deptName);
        } else if (StrUtil.equals(deptName, "财务仓储")) {
            List<String> deptNames = Lists.newArrayList();
            deptNames.add("仓库管理员");
            deptNames.add("财务部");
            users = userMapperEx.selectUserList(deptNames);
        }
//        log.info("111:{}秒", watch.elapsed(TimeUnit.SECONDS));
//        watch.reset().start();

        if (CollUtil.isEmpty(users)) {
            // 销售总价
            map.put("yearFinancialPrice", 0);
            // 印刷总价
            map.put("yearPrintingPrice", 0);
            // 烫画总价
            map.put("yearHotStampingPaintingPrice", 0);
            // 叠总价
            map.put("yearStackPrice", 0);
            // 刺绣总价
            map.put("yearEmbroideryPrice", 0);
            // 财务扣款、费用
            map.put("yearFinancialDeductionsFee", 0);
            // 回扣
            map.put("yearFinancialRebate", 0);
            // 成本金额
            map.put("yearFinancialCostAmount", 0);
            // 其他支出费用
            map.put("yearOtherExpensesInFinance", 0);
            // 财务税额
            map.put("yearFinancialTaxAmount", 0);
            // 订单物流费
            map.put("yearLogisticsFreight", 0);
            // 样品物流费
            map.put("yearExpressPrice", 0);
            return map;
        }
        List<String> userIds = users.stream().map(o -> StrUtil.toString(o.get("id"))).collect(Collectors.toList());
        List<String> userNames = users.stream().map(o -> o.get("username")).collect(Collectors.toList());
        queryYear.isNotNull("number");
        queryYear.eq("delete_flag", 0);
        queryYear.eq("date_format(oper_time,'%Y')", DateUtil.year(DateUtil.date()));
        if (StrUtil.contains(userInfo.getRoleName(), "业务员") || StrUtil.contains(userInfo.getRoleName(), "仓库")) {
            queryYear.eq("creator", userInfo.getId());
        } else {
            queryYear.in("creator", userIds);
        }
//        QueryWrapper<WarehouseManagement> queryWrapper = new QueryWrapper<>();
        queryYear.select("IFNULL(sum(total_printing_price),0) as totalPrintingPrice," +
                "IFNULL(sum(hot_stamping_painting_total_price),0) as hotStampingPaintingTotalPrice," +
                "IFNULL(sum(total_stack_price),0) as totalStackPrice," +
                "IFNULL(sum(embroidery_total_price),0) as embroideryTotalPrice," +
                "IFNULL(sum(total_financial_price),0) as totalFinancialPrice," +
                "IFNULL(sum(financial_deposit),0) as financialDeposit," +
                "IFNULL(sum(financial_staff),0) as financialStaff," +
                "IFNULL(sum(financial_deductions_fee),0) as financialDeductionsFee," +
                "IFNULL(sum(financial_rebate),0) as financialRebate," +
                "IFNULL(sum(other_expenses_in_finance),0) as otherExpensesInFinance," +
                "IFNULL(sum(financial_tax_amount),0) as financialTaxAmount," +
                "IFNULL(sum(financial_cost_amount),0) as financialCostAmount"
        );
//        queryWrapper.eq("depot_id", depotId);
        Map<String, Object> commoditys = depotHeadNewService.getMap(queryYear);

        // 销售总价
        BigDecimal totalFinancialPrice = (BigDecimal) commoditys.get("totalFinancialPrice");
        // 印刷总价
        BigDecimal totalPrintingPrice = (BigDecimal) commoditys.get("totalPrintingPrice");
        // 烫画总价
        BigDecimal hotStampingPaintingTotalPrice = (BigDecimal) commoditys.get("hotStampingPaintingTotalPrice");
        // 叠总价
        BigDecimal totalStackPrice = (BigDecimal) commoditys.get("totalStackPrice");
        // 刺绣总价
        BigDecimal embroideryTotalPrice = (BigDecimal) commoditys.get("embroideryTotalPrice");
        // 财务扣款、费用
        BigDecimal financialDeductionsFee = (BigDecimal) commoditys.get("financialDeductionsFee");
        // 回扣
        BigDecimal financialRebate = (BigDecimal) commoditys.get("financialRebate");
        // 成本金额
        BigDecimal financialCostAmount = (BigDecimal) commoditys.get("financialCostAmount");
        // 其他支出费用
        BigDecimal otherExpensesInFinance = (BigDecimal) commoditys.get("otherExpensesInFinance");
        // 财务税额
        BigDecimal financialTaxAmount = (BigDecimal) commoditys.get("financialTaxAmount");
//        log.info("222:{}秒", watch.elapsed(TimeUnit.SECONDS));
//        watch.reset().start();
        // 订单物流费
        QueryWrapper<WarehouseManagement> queryWarehouseWrapper = new QueryWrapper<>();
        queryWarehouseWrapper.select("IFNULL(sum(logistics_freight),0) as logisticsFreight");
        if (StrUtil.contains(userInfo.getRoleName(), "业务员") || StrUtil.contains(userInfo.getRoleName(), "仓库")) {
            queryWarehouseWrapper.eq("sales_man", userInfo.getUsername());
        } else {
            queryWarehouseWrapper.in("sales_man", userNames);
        }
        queryWarehouseWrapper.eq("date_format(create_time,'%Y')", DateUtil.year(DateUtil.date()));
        queryWarehouseWrapper.eq("delete_flag", 0);
        queryWarehouseWrapper.like("type", "发货");
        Map<String, Object> orderExpressFee = warehouseManagementService.getMap(queryWarehouseWrapper);
        BigDecimal logisticsFreight = (BigDecimal) orderExpressFee.get("logisticsFreight");
//        log.info("333:{}秒", watch.elapsed(TimeUnit.SECONDS));
//        watch.reset().start();
        // 样品物流费
        QueryWrapper<SampleManagementLog> querySampleYear = new QueryWrapper<>();
        querySampleYear.eq("delete_flag", 0);
        querySampleYear.eq("date_format(create_time,'%Y')", DateUtil.year(DateUtil.date()));
        querySampleYear.select("IFNULL(sum(express_price),0) as expressPrice");
        if (StrUtil.contains(userInfo.getRoleName(), "业务员") || StrUtil.contains(userInfo.getRoleName(), "仓库")) {
            querySampleYear.eq("member", userInfo.getUsername());
        } else {
            querySampleYear.in("member", userNames);
        }
        Map<String, Object> samples = sampleManagementLogService.getMap(querySampleYear);
        BigDecimal expressPrice = (BigDecimal) samples.get("expressPrice");
//        log.info("444:{}秒", watch.elapsed(TimeUnit.SECONDS));
//        watch.reset().start();
        // 销售总价
        map.put("yearFinancialPrice", totalFinancialPrice.setScale(2, BigDecimal.ROUND_HALF_UP));
        if (StrUtil.contains(userInfo.getRoleName(), "业务员") || StrUtil.contains(userInfo.getRoleName(), "仓库")) {
            // 印刷总价
            map.put("yearPrintingPrice", totalPrintingPrice.setScale(2, BigDecimal.ROUND_HALF_UP));
            // 烫画总价
            map.put("yearHotStampingPaintingPrice", hotStampingPaintingTotalPrice.setScale(2, BigDecimal.ROUND_HALF_UP));
            // 叠总价
            map.put("yearStackPrice", totalStackPrice.setScale(2, BigDecimal.ROUND_HALF_UP));
            // 刺绣总价
            map.put("yearEmbroideryPrice", embroideryTotalPrice.setScale(2, BigDecimal.ROUND_HALF_UP));
            // 财务扣款、费用
            map.put("yearFinancialDeductionsFee", "-");
            // 回扣
            map.put("yearFinancialRebate", "-");
            // 成本金额
            map.put("yearFinancialCostAmount", "-");
            // 其他支出费用
            map.put("yearOtherExpensesInFinance", "-");
            // 财务税额
            map.put("yearFinancialTaxAmount", financialTaxAmount.setScale(2, BigDecimal.ROUND_HALF_UP));
            // 订单物流费
            map.put("yearLogisticsFreight", logisticsFreight.setScale(2, BigDecimal.ROUND_HALF_UP));
            // 样品物流费
            map.put("yearExpressPrice", expressPrice.setScale(2, BigDecimal.ROUND_HALF_UP));
        } else {
            // 印刷总价
            map.put("yearPrintingPrice", totalPrintingPrice.setScale(2, BigDecimal.ROUND_HALF_UP));
            // 烫画总价
            map.put("yearHotStampingPaintingPrice", hotStampingPaintingTotalPrice.setScale(2, BigDecimal.ROUND_HALF_UP));
            // 叠总价
            map.put("yearStackPrice", totalStackPrice.setScale(2, BigDecimal.ROUND_HALF_UP));
            // 刺绣总价
            map.put("yearEmbroideryPrice", embroideryTotalPrice.setScale(2, BigDecimal.ROUND_HALF_UP));
            // 财务扣款、费用
            map.put("yearFinancialDeductionsFee", financialDeductionsFee.setScale(2, BigDecimal.ROUND_HALF_UP));
            // 回扣
            map.put("yearFinancialRebate", financialRebate.setScale(2, BigDecimal.ROUND_HALF_UP));
            // 成本金额
            map.put("yearFinancialCostAmount", financialCostAmount.setScale(2, BigDecimal.ROUND_HALF_UP));
            // 其他支出费用
            map.put("yearOtherExpensesInFinance", otherExpensesInFinance.setScale(2, BigDecimal.ROUND_HALF_UP));
            // 财务税额
            map.put("yearFinancialTaxAmount", financialTaxAmount.setScale(2, BigDecimal.ROUND_HALF_UP));
            // 订单物流费
            map.put("yearExpressPrice", expressPrice.setScale(2, BigDecimal.ROUND_HALF_UP));
            // 样品物流费
            map.put("yearLogisticsFreight", logisticsFreight.setScale(2, BigDecimal.ROUND_HALF_UP));
        }
//        log.info("555:{}秒", watch.elapsed(TimeUnit.SECONDS));
//        watch.stop();
        return map;
    }

    public BigDecimal getBuyAndSaleBasicStatistics(String type, String subType, Integer hasSupplier,
                                                   String beginTime, String endTime, String[] creatorArray) throws Exception {
        Boolean forceFlag = systemConfigService.getForceApprovalFlag();
        return depotHeadMapperEx.getBuyAndSaleBasicStatistics(type, subType, hasSupplier, beginTime, endTime, creatorArray, forceFlag);
    }

    public BigDecimal getBuyAndSaleRetailStatistics(String type, String subType,
                                                    String beginTime, String endTime, String[] creatorArray) throws Exception {
        Boolean forceFlag = systemConfigService.getForceApprovalFlag();
        return depotHeadMapperEx.getBuyAndSaleRetailStatistics(type, subType, beginTime, endTime, creatorArray, forceFlag).abs();
    }

    public DepotHead getDepotHead(String number) throws Exception {
        DepotHead depotHead = new DepotHead();
        try {
            DepotHeadExample example = new DepotHeadExample();
            example.createCriteria().andNumberEqualTo(number).andDeleteFlagNotEqualTo(BusinessConstants.DELETE_FLAG_DELETED);
            List<DepotHead> list = depotHeadMapper.selectByExample(example);
            if (null != list && list.size() > 0) {
                depotHead = list.get(0);
            }
        } catch (Exception e) {
            JshException.readFail(logger, e);
        }
        return depotHead;
    }

    public List<DepotHeadVo4List> debtList(Long organId, String materialParam, String number, String beginTime, String endTime,
                                           String roleType, String status, Integer offset, Integer rows) {
        List<DepotHeadVo4List> resList = new ArrayList<>();
        try {
            String depotIds = depotService.findDepotStrByCurrentUser();
            String[] depotArray = depotIds.split(",");
            String[] creatorArray = getCreatorArray(roleType);
            beginTime = Tools.parseDayToTime(beginTime, BusinessConstants.DAY_FIRST_TIME);
            endTime = Tools.parseDayToTime(endTime, BusinessConstants.DAY_LAST_TIME);
            List<DepotHeadVo4List> list = depotHeadMapperEx.debtList(organId, creatorArray, status, number,
                    beginTime, endTime, materialParam, depotArray, offset, rows);
            if (null != list) {
                List<Long> idList = new ArrayList<>();
                for (DepotHeadVo4List dh : list) {
                    idList.add(dh.getId());
                }
                //通过批量查询去构造map
                Map<Long, String> materialsListMap = findMaterialsListMapByHeaderIdList(idList);
                for (DepotHeadVo4List dh : list) {
                    if (dh.getChangeAmount() != null) {
                        dh.setChangeAmount(dh.getChangeAmount().abs());
                    }
                    if (dh.getTotalPrice() != null) {
                        dh.setTotalPrice(dh.getTotalPrice().abs());
                    }
                    if (dh.getDeposit() == null) {
                        dh.setDeposit(BigDecimal.ZERO);
                    }
                    if (dh.getOperTime() != null) {
                        dh.setOperTimeStr(getCenternTime(dh.getOperTime()));
                    }
                    BigDecimal discountLastMoney = dh.getDiscountLastMoney() != null ? dh.getDiscountLastMoney() : BigDecimal.ZERO;
                    BigDecimal otherMoney = dh.getOtherMoney() != null ? dh.getOtherMoney() : BigDecimal.ZERO;
                    BigDecimal deposit = dh.getDeposit() != null ? dh.getDeposit() : BigDecimal.ZERO;
                    BigDecimal changeAmount = dh.getChangeAmount() != null ? dh.getChangeAmount().abs() : BigDecimal.ZERO;
                    //本单欠款(如果退货则为负数)
                    dh.setNeedDebt(discountLastMoney.add(otherMoney).subtract(deposit.add(changeAmount)));
                    if (BusinessConstants.SUB_TYPE_PURCHASE_RETURN.equals(dh.getSubType()) || BusinessConstants.SUB_TYPE_SALES_RETURN.equals(dh.getSubType())) {
                        dh.setNeedDebt(BigDecimal.ZERO.subtract(dh.getNeedDebt()));
                    }
                    BigDecimal needDebt = dh.getNeedDebt() != null ? dh.getNeedDebt() : BigDecimal.ZERO;
                    BigDecimal finishDebt = accountItemService.getEachAmountByBillId(dh.getId());
                    finishDebt = finishDebt != null ? finishDebt : BigDecimal.ZERO;
                    //已收欠款
                    dh.setFinishDebt(finishDebt);
                    //待收欠款
                    dh.setDebt(needDebt.subtract(finishDebt));
                    //商品信息简述
                    if (materialsListMap != null) {
                        dh.setMaterialsList(materialsListMap.get(dh.getId()));
                    }
                    resList.add(dh);
                }
            }
        } catch (Exception e) {
            JshException.readFail(logger, e);
        }
        return resList;
    }

    public int debtListCount(Long organId, String materialParam, String number, String beginTime, String endTime,
                             String roleType, String status) {
        int total = 0;
        try {
            String depotIds = depotService.findDepotStrByCurrentUser();
            String[] depotArray = depotIds.split(",");
            String[] creatorArray = getCreatorArray(roleType);
            beginTime = Tools.parseDayToTime(beginTime, BusinessConstants.DAY_FIRST_TIME);
            endTime = Tools.parseDayToTime(endTime, BusinessConstants.DAY_LAST_TIME);
            total = depotHeadMapperEx.debtListCount(organId, creatorArray, status, number,
                    beginTime, endTime, materialParam, depotArray);
        } catch (Exception e) {
            JshException.readFail(logger, e);
        }
        return total;
    }

    public String getBillCategory(String subType) {
        if (subType.equals("零售") || subType.equals("零售退货")) {
            return "retail";
        } else if (subType.equals("销售订单") || subType.equals("销售") || subType.equals("销售退货")) {
            return "sale";
        } else {
            return "buy";
        }
    }
}
