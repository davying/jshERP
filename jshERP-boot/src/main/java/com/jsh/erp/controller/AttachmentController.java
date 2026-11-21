package com.jsh.erp.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.jsh.erp.exception.BusinessRunTimeException;
import com.jsh.erp.service.attachment.AttachmentService;
import com.jsh.erp.utils.BaseResponseInfo;
import com.jsh.erp.utils.Constants;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/attachment")
@Api(tags = {"附件管理"})
public class AttachmentController {

    private static final Logger logger = LoggerFactory.getLogger(AttachmentController.class);

    @Resource
    private AttachmentService attachmentService;

    @GetMapping("/list")
    @ApiOperation(value = "附件管控列表（磁盘扫描 + 单据引用对照，含未引用孤岛）")
    public BaseResponseInfo list(@RequestParam(value = Constants.SEARCH, required = false) String search,
                                 @RequestParam(value = Constants.CURRENT_PAGE, required = false) Integer currentPage,
                                 @RequestParam(value = Constants.PAGE_SIZE, required = false) Integer pageSize,
                                 HttpServletRequest request) {
        BaseResponseInfo res = new BaseResponseInfo();
        try {
            res.code = 200;
            res.data = attachmentService.list(search, currentPage, pageSize, request);
        } catch (BusinessRunTimeException e) {
            logger.warn("attachment list business error: {}", e.getMessage());
            res.code = 500;
            res.data = e.getMessage();
        } catch (Exception e) {
            logger.error("attachment list failed", e);
            res.code = 500;
            res.data = "查询附件失败";
        }
        return res;
    }

    @PostMapping("/moveToArchiveDir")
    @ApiOperation(value = "将在用目录附件移到归档目录")
    public BaseResponseInfo moveToArchiveDir(@RequestBody JSONObject body, HttpServletRequest request) {
        return runAction(body, request, true);
    }

    @PostMapping("/delete")
    @ApiOperation(value = "删除附件（含未引用孤岛）；已引用则同步清理单据路径")
    public BaseResponseInfo delete(@RequestBody JSONObject body, HttpServletRequest request) {
        return runAction(body, request, false);
    }

    private BaseResponseInfo runAction(JSONObject body, HttpServletRequest request, boolean move) {
        BaseResponseInfo res = new BaseResponseInfo();
        try {
            List<Map<String, Object>> items = null;
            if (body != null && body.get("items") != null) {
                items = JSON.parseObject(JSON.toJSONString(body.get("items")),
                        new com.alibaba.fastjson.TypeReference<List<Map<String, Object>>>() {});
            }
            if (move) {
                attachmentService.moveToArchiveDir(items, request);
                res.data = "已移到归档目录";
            } else {
                attachmentService.delete(items, request);
                res.data = "删除成功";
            }
            res.code = 200;
        } catch (BusinessRunTimeException e) {
            logger.warn("attachment action business error: {}", e.getMessage());
            res.code = 500;
            res.data = e.getMessage();
        } catch (Exception e) {
            logger.error("attachment action failed", e);
            res.code = 500;
            res.data = move ? "移动失败" : "删除失败";
        }
        return res;
    }
}
