package com.jsh.erp.datasource.entities;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

/**
 * 附件管理列表行（磁盘文件一行；可关联单据）
 */
@Data
public class AttachmentRow {
    private String rowKey;
    /** 是否被单据引用 */
    private Boolean referenced;
    /** active / archive / orphan / other */
    private String location;
    private Long headId;
    private String number;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date billCreateTime;
    private String status;
    private String statusName;
    private String type;
    private String subType;
    private String filePath;
    private String fileName;
    private Long fileSize;
    private Boolean fileExists;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date fileTime;
    /** 是否仍在上传保护期内（默认 24h），清理孤岛时提示 */
    private Boolean inProtectWindow;
}
