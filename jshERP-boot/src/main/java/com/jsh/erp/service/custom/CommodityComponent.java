package com.jsh.erp.service.custom;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.google.common.collect.Lists;
import com.jsh.erp.constants.ExceptionConstants;
import com.jsh.erp.datasource.entities.Commodity;
import com.jsh.erp.datasource.entities.DepotHead;
import com.jsh.erp.datasource.entities.User;
import com.jsh.erp.exception.BusinessRunTimeException;
import com.jsh.erp.service.ICommonQuery;
import com.jsh.erp.service.user.UserService;
import com.jsh.erp.utils.Constants;
import com.jsh.erp.utils.QueryUtils;
import com.jsh.erp.utils.StringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Service(value = "commodity_component")
@CommodityResource
public class CommodityComponent implements ICommonQuery {

    @Resource
    private CommodityService commodityService;

    @Autowired
    private DepotHeadNewService depotHeadService;

    @Resource
    private UserService userService;

    @Override
    public Object selectOne(Long id) throws Exception {
        return commodityService.getById(id);
    }

    @Override
    public List<?> select(Map<String, String> map) throws Exception {
        return getMaterialList(map);
    }

    private List<?> getMaterialList(Map<String, String> map) throws Exception {
        String search = map.get(Constants.SEARCH);
        String name = StringUtil.getInfo(search, "name");
        String commodityNo = StringUtil.getInfo(search, "commodityNo");
        String remark = StringUtil.getInfo(search, "remark");
        LambdaQueryWrapper<Commodity> query = new LambdaQueryWrapper<>();
        query.like(StrUtil.isNotBlank(name), Commodity::getName, name);
        query.eq(StrUtil.isNotBlank(commodityNo), Commodity::getCommodityNo, commodityNo);
        query.like(StrUtil.isNotBlank(remark), Commodity::getRemark, remark);
        query.orderByAsc(Commodity::getId);
        query.last("limit ".concat(StrUtil.toString(QueryUtils.offset(map))).concat(",").concat(StrUtil.toString(QueryUtils.rows(map))));
        return commodityService.list(query);
    }

    @Override
    public Long counts(Map<String, String> map) throws Exception {
        String search = map.get(Constants.SEARCH);
        String name = StringUtil.getInfo(search, "name");
        String commodityNo = StringUtil.getInfo(search, "commodityNo");
        String remark = StringUtil.getInfo(search, "remark");
        LambdaQueryWrapper<Commodity> query = new LambdaQueryWrapper<>();
        query.like(StrUtil.isNotBlank(name), Commodity::getName, name);
        query.eq(StrUtil.isNotBlank(commodityNo), Commodity::getCommodityNo, commodityNo);
        query.like(StrUtil.isNotBlank(remark), Commodity::getRemark, remark);
        return commodityService.count(query);
    }

    @Override
    public int insert(JSONObject obj, HttpServletRequest request) throws Exception {
        validateAndNormalizeCommodity(obj);
        Commodity commodity = JSONObject.parseObject(obj.toJSONString(), Commodity.class);
        User userInfo = userService.getCurrentUser();
        if (commodity.getId() == null) {
            commodity.setUpdateBy(userInfo.getUsername());
            commodity.setUpdateTime(DateUtil.date());
            commodity.setCreateTime(DateUtil.date());
            commodity.setCreateBy(userInfo.getUsername());
        } else {
            commodity.setUpdateBy(userInfo.getUsername());
            commodity.setUpdateTime(DateUtil.date());
        }
        commodityService.saveOrUpdate(commodity);
        return 1;
    }

    @Override
    public int update(JSONObject obj, HttpServletRequest request) throws Exception {
        validateAndNormalizeCommodity(obj);
        Commodity commodity = JSONObject.parseObject(obj.toJSONString(), Commodity.class);
        User userInfo = userService.getCurrentUser();
        if (commodity.getId() == null) {
            commodity.setUpdateBy(userInfo.getUsername());
            commodity.setUpdateTime(DateUtil.date());
            commodity.setCreateTime(DateUtil.date());
            commodity.setCreateBy(userInfo.getUsername());
        } else {
            commodity.setUpdateBy(userInfo.getUsername());
            commodity.setUpdateTime(DateUtil.date());
        }
        commodityService.saveOrUpdate(commodity);
        List<DepotHead> dhs = depotHeadService.list(new LambdaQueryWrapper<DepotHead>().eq(DepotHead::getCommodityNo, commodity.getCommodityNo()));
        for (DepotHead dh : dhs) {
            dh.setCommodityName(commodity.getName());
        }
        List<List<DepotHead>> dhPartitionList = Lists.partition(dhs, 100);
        dhPartitionList.parallelStream().forEach(partitionList -> {
            depotHeadService.saveOrUpdateBatch(partitionList);
        });
        return 1;
    }

    /**
     * 在 FastJSON 反序列化前做字段校验，避免非法 price 等直接抛 parseDouble。
     */
    private void validateAndNormalizeCommodity(JSONObject obj) throws Exception {
        if (obj == null) {
            throw new BusinessRunTimeException(ExceptionConstants.SERVICE_SYSTEM_ERROR_CODE, "请求参数不能为空");
        }
        String name = StrUtil.trim(obj.getString("name"));
        if (StrUtil.isBlank(name)) {
            throw new BusinessRunTimeException(ExceptionConstants.SERVICE_SYSTEM_ERROR_CODE, "货品名称不能为空");
        }
        if (name.length() > 100) {
            throw new BusinessRunTimeException(ExceptionConstants.SERVICE_SYSTEM_ERROR_CODE, "货品名称长度不能超过100个字符");
        }
        obj.put("name", name);

        String commodityNo = StrUtil.trim(obj.getString("commodityNo"));
        if (StrUtil.isBlank(commodityNo)) {
            throw new BusinessRunTimeException(ExceptionConstants.SERVICE_SYSTEM_ERROR_CODE, "货品编号不能为空");
        }
        if (commodityNo.length() > 100) {
            throw new BusinessRunTimeException(ExceptionConstants.SERVICE_SYSTEM_ERROR_CODE, "货品编号长度不能超过100个字符");
        }
        obj.put("commodityNo", commodityNo);

        String remark = obj.getString("remark");
        if (remark != null) {
            remark = StrUtil.trim(remark);
            if (remark.length() > 500) {
                throw new BusinessRunTimeException(ExceptionConstants.SERVICE_SYSTEM_ERROR_CODE, "备注长度不能超过500个字符");
            }
            obj.put("remark", remark);
        }

        Object priceObj = obj.get("price");
        if (priceObj == null || (priceObj instanceof String && StrUtil.isBlank((String) priceObj))) {
            obj.put("price", null);
        } else {
            String priceStr = String.valueOf(priceObj).trim();
            try {
                double price = Double.parseDouble(priceStr);
                if (Double.isNaN(price) || Double.isInfinite(price)) {
                    throw new NumberFormatException(priceStr);
                }
                if (price < 0) {
                    throw new BusinessRunTimeException(ExceptionConstants.SERVICE_SYSTEM_ERROR_CODE, "单价(元)不能为负数");
                }
                if (price > 999999999D) {
                    throw new BusinessRunTimeException(ExceptionConstants.SERVICE_SYSTEM_ERROR_CODE, "单价(元)数值过大");
                }
                obj.put("price", price);
            } catch (NumberFormatException e) {
                throw new BusinessRunTimeException(ExceptionConstants.SERVICE_SYSTEM_ERROR_CODE,
                        "单价(元)必须为有效数字，当前值：" + priceStr);
            }
        }

        Long id = obj.getLong("id");
        LambdaQueryWrapper<Commodity> existQuery = new LambdaQueryWrapper<>();
        existQuery.eq(Commodity::getCommodityNo, commodityNo);
        if (id != null) {
            existQuery.ne(Commodity::getId, id);
        }
        if (commodityService.count(existQuery) > 0) {
            throw new BusinessRunTimeException(ExceptionConstants.SERVICE_SYSTEM_ERROR_CODE, "货品编号已存在，请更换");
        }
    }

    @Override
    public int delete(Long id, HttpServletRequest request) throws Exception {
        commodityService.removeById(id);
        return 1;
    }

    @Override
    public int deleteBatch(String ids, HttpServletRequest request) throws Exception {
        List<String> list = Arrays.asList(ids.split(","));
        commodityService.removeByIds(list);
        return 1;
    }

    @Override
    public int checkIsNameExist(Long id, String name) throws Exception {
        LambdaQueryWrapper<Commodity> query = new LambdaQueryWrapper<>();
        query.ne(Commodity::getId, id);
        query.eq(Commodity::getCommodityNo, name);
        Long co = commodityService.count(query);
        return co.intValue();
    }

//    public int checkIsExist(Long id, String name)throws Exception {
//        return commodityService.checkIsExist(id, name, model, color, standard, mfrs, otherField1,
//                otherField2, otherField3, unit, unitId);
//    }

}
