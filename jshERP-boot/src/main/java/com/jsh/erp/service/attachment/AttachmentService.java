package com.jsh.erp.service.attachment;

import com.jsh.erp.constants.BusinessConstants;
import com.jsh.erp.datasource.entities.AttachmentRow;
import com.jsh.erp.datasource.entities.DepotHead;
import com.jsh.erp.datasource.entities.DepotHeadExample;
import com.jsh.erp.datasource.mappers.DepotHeadMapper;
import com.jsh.erp.exception.BusinessRunTimeException;
import com.jsh.erp.utils.StringUtil;
import com.jsh.erp.utils.Tools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 附件管控：以磁盘文件为源，对照单据引用，揪出未引用孤岛并支持清理。
 */
@Service
public class AttachmentService {

    private static final Logger logger = LoggerFactory.getLogger(AttachmentService.class);

    public static final String SALE_ORDER_PREFIX = "saleOrder/";
    public static final String ARCHIVE_PREFIX = "archive/saleOrder/";
    public static final String ORPHAN_PREFIX = "orphan/saleOrder/";
    /** 刚上传尚未保存单据的保护窗口（小时） */
    public static final int DEFAULT_PROTECT_HOURS = 24;

    @Value("${file.path}")
    private String filePath;

    @Resource
    private DepotHeadMapper depotHeadMapper;

    /**
     * 磁盘扫描 + 单据引用对照列表。
     * search.refStatus: all|referenced|orphan
     * search.location: active|archive|orphan
     * search.beginTime/endTime: 按文件修改时间
     * search.protectHours: 孤岛保护小时，默认 24
     */
    public Map<String, Object> list(String search, Integer currentPage, Integer pageSize, HttpServletRequest request) throws Exception {
        Long tenantId = resolveTenantId(request);
        String beginTime = StringUtil.getInfo(search, "beginTime");
        String endTime = StringUtil.getInfo(search, "endTime");
        String status = StringUtil.getInfo(search, "status");
        String number = StringUtil.getInfo(search, "number");
        String fileNameKw = StringUtil.getInfo(search, "fileName");
        String location = StringUtil.getInfo(search, "location");
        String refStatus = StringUtil.getInfo(search, "refStatus");
        int protectHours = parseProtectHours(StringUtil.getInfo(search, "protectHours"));

        Date begin = StringUtil.isNotEmpty(beginTime) ? parseDayStart(beginTime) : null;
        Date end = StringUtil.isNotEmpty(endTime) ? parseDayEnd(endTime) : null;
        long protectMs = protectHours * 3600L * 1000L;
        long now = System.currentTimeMillis();

        RefIndex refIndex = buildReferenceIndex(tenantId);
        List<Path> scanRoots = buildScanRoots(tenantId);
        List<AttachmentRow> allRows = new ArrayList<>();
        Set<String> diskMatchKeys = new HashSet<>();
        long totalSize = 0L;
        long orphanSize = 0L;
        int orphanCount = 0;
        int referencedCount = 0;

        Path root = Paths.get(filePath).toAbsolutePath().normalize();
        for (Path scanRoot : scanRoots) {
            if (!Files.isDirectory(scanRoot)) {
                continue;
            }
            Files.walkFileTree(scanRoot, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    try {
                        if (!attrs.isRegularFile()) {
                            return FileVisitResult.CONTINUE;
                        }
                        Path abs = file.toAbsolutePath().normalize();
                        if (!abs.startsWith(root)) {
                            return FileVisitResult.CONTINUE;
                        }
                        String rel = normalizeRelPath(root.relativize(abs).toString());
                        String loc = resolveLocation(rel, tenantId);
                        if (loc == null) {
                            return FileVisitResult.CONTINUE;
                        }
                        DepotHead head = refIndex.find(rel);
                        boolean referenced = head != null;
                        diskMatchKeys.add(matchKey(rel));
                        Date fileTime = new Date(attrs.lastModifiedTime().toMillis());
                        boolean inProtect = (now - attrs.lastModifiedTime().toMillis()) < protectMs;

                        if (StringUtil.isNotEmpty(location) && !location.equals(loc)) {
                            return FileVisitResult.CONTINUE;
                        }
                        if ("referenced".equals(refStatus) && !referenced) {
                            return FileVisitResult.CONTINUE;
                        }
                        if ("orphan".equals(refStatus) && referenced) {
                            return FileVisitResult.CONTINUE;
                        }
                        if (begin != null && fileTime.before(begin)) {
                            return FileVisitResult.CONTINUE;
                        }
                        if (end != null && fileTime.after(end)) {
                            return FileVisitResult.CONTINUE;
                        }
                        if (StringUtil.isNotEmpty(fileNameKw)) {
                            String shortName = abs.getFileName().toString();
                            if (!shortName.contains(fileNameKw) && !rel.contains(fileNameKw)) {
                                return FileVisitResult.CONTINUE;
                            }
                        }
                        if (referenced) {
                            if (StringUtil.isNotEmpty(status) && !status.equals(head.getStatus())) {
                                return FileVisitResult.CONTINUE;
                            }
                            if (StringUtil.isNotEmpty(number) && (head.getNumber() == null || !head.getNumber().contains(number))) {
                                return FileVisitResult.CONTINUE;
                            }
                        } else if (StringUtil.isNotEmpty(status) || StringUtil.isNotEmpty(number)) {
                            // 按单据条件筛时，孤岛天然不匹配
                            return FileVisitResult.CONTINUE;
                        }

                        AttachmentRow row = buildDiskRow(rel, loc, attrs.size(), fileTime, referenced, inProtect, head);
                        allRows.add(row);
                    } catch (Exception e) {
                        logger.warn("skip file {}: {}", file, e.getMessage());
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        }

        // 补上「库有路径但磁盘缺失」的已引用记录，便于发现坏链
        if (!"orphan".equals(refStatus)) {
            for (Map.Entry<String, DepotHead> e : refIndex.exact.entrySet()) {
                String rel = e.getKey();
                if (diskMatchKeys.contains(matchKey(rel))) {
                    continue;
                }
                boolean exists = false;
                for (AttachmentRow r : allRows) {
                    if (rel.equals(r.getFilePath())) {
                        exists = true;
                        break;
                    }
                }
                if (exists) {
                    continue;
                }
                String loc = resolveLocation(rel, tenantId);
                if (loc == null) {
                    continue;
                }
                if (StringUtil.isNotEmpty(location) && !location.equals(loc)) {
                    continue;
                }
                DepotHead head = e.getValue();
                if (StringUtil.isNotEmpty(status) && !status.equals(head.getStatus())) {
                    continue;
                }
                if (StringUtil.isNotEmpty(number) && (head.getNumber() == null || !head.getNumber().contains(number))) {
                    continue;
                }
                if (StringUtil.isNotEmpty(fileNameKw)) {
                    String shortName = rel.substring(rel.lastIndexOf('/') + 1);
                    if (!shortName.contains(fileNameKw) && !rel.contains(fileNameKw)) {
                        continue;
                    }
                }
                AttachmentRow missing = buildDiskRow(rel, loc, 0L, head.getCreateTime(), true, false, head);
                missing.setFileExists(false);
                allRows.add(missing);
            }
        }

        for (AttachmentRow row : allRows) {
            long sz = row.getFileSize() == null ? 0L : row.getFileSize();
            totalSize += sz;
            if (Boolean.TRUE.equals(row.getReferenced())) {
                referencedCount++;
            } else {
                orphanCount++;
                orphanSize += sz;
            }
        }

        Collections.sort(allRows, new Comparator<AttachmentRow>() {
            @Override
            public int compare(AttachmentRow a, AttachmentRow b) {
                Date ta = a.getFileTime() != null ? a.getFileTime() : a.getBillCreateTime();
                Date tb = b.getFileTime() != null ? b.getFileTime() : b.getBillCreateTime();
                long va = ta == null ? 0L : ta.getTime();
                long vb = tb == null ? 0L : tb.getTime();
                return Long.compare(vb, va);
            }
        });

        int page = currentPage == null || currentPage < 1 ? 1 : currentPage;
        int size = pageSize == null || pageSize < 1 ? 10 : pageSize;
        int total = allRows.size();
        int from = Math.min((page - 1) * size, total);
        int to = Math.min(from + size, total);

        Map<String, Object> data = new HashMap<>();
        data.put("rows", allRows.subList(from, to));
        data.put("total", total);
        data.put("summary", buildSummary(total, referencedCount, orphanCount, totalSize, orphanSize, protectHours));
        return data;
    }

    @Transactional(rollbackFor = Exception.class)
    public void moveToArchiveDir(List<Map<String, Object>> items, HttpServletRequest request) throws Exception {
        Long tenantId = resolveTenantId(request);
        List<String> movedOld = new ArrayList<>();
        List<String> movedNew = new ArrayList<>();
        try {
            for (ItemRef item : parseItems(items)) {
                validateTenantManagedPath(item.filePath, tenantId);
                if (!item.filePath.startsWith(SALE_ORDER_PREFIX) || item.filePath.startsWith(ARCHIVE_PREFIX)
                        || item.filePath.startsWith(ORPHAN_PREFIX)) {
                    throw new BusinessRunTimeException(500, "仅支持从在用目录移到归档目录: " + item.filePath);
                }
                // 仅允许 saleOrder/{tenantId|0}/...
                String after = item.filePath.substring(SALE_ORDER_PREFIX.length());
                if (!(after.startsWith(tenantId + "/") || after.startsWith("0/"))) {
                    throw new BusinessRunTimeException(500, "无权移动该附件路径");
                }
                String newRel = toArchivePath(item.filePath);
                moveFile(item.filePath, newRel);
                movedOld.add(item.filePath);
                movedNew.add(newRel);
                // 同步所有单据引用（含跨单据异常重复引用）
                rewriteAllReferences(tenantId, item.filePath, newRel);
                if (after.startsWith("0/")) {
                    rewriteAllReferencesForLegacyZero(item.filePath, newRel);
                }
            }
        } catch (Exception ex) {
            rollbackMoves(movedOld, movedNew);
            throw ex;
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(List<Map<String, Object>> items, HttpServletRequest request) throws Exception {
        Long tenantId = resolveTenantId(request);
        for (ItemRef item : parseItems(items)) {
            validateTenantManagedPath(item.filePath, tenantId);
            Path disk = resolveUnderRoot(item.filePath);
            if (Files.exists(disk)) {
                Files.delete(disk);
            }
            // 清理所有引用该路径的单据
            rewriteAllReferences(tenantId, item.filePath, null);
            if (item.filePath.startsWith(SALE_ORDER_PREFIX + "0/")
                    || item.filePath.startsWith(ARCHIVE_PREFIX + "0/")
                    || item.filePath.startsWith(ORPHAN_PREFIX + "0/")) {
                rewriteAllReferencesForLegacyZero(item.filePath, null);
            }
        }
    }

    private Map<String, Object> buildSummary(int total, int referencedCount, int orphanCount,
                                             long totalSize, long orphanSize, int protectHours) {
        Map<String, Object> summary = new HashMap<>();
        summary.put("totalCount", total);
        summary.put("referencedCount", referencedCount);
        summary.put("orphanCount", orphanCount);
        summary.put("totalSize", totalSize);
        summary.put("orphanSize", orphanSize);
        summary.put("protectHours", protectHours);
        return summary;
    }

    private RefIndex buildReferenceIndex(Long tenantId) {
        RefIndex index = new RefIndex();
        // 按租户字段（现网部分单据 tenant_id 正常）
        DepotHeadExample byTenant = new DepotHeadExample();
        byTenant.createCriteria()
                .andTenantIdEqualTo(tenantId)
                .andFileNameIsNotNull()
                .andFileNameNotEqualTo("");
        putReferences(index, depotHeadMapper.selectByExample(byTenant));

        // 现网大量单据 tenant_id 为 NULL，但 file_name 落在 saleOrder/{tenantId}/
        // 仅按路径归属补齐引用，避免误标「未引用」
        // delete_flag=1 是手工归档（客户不可见），附件仍算被单据引用
        for (String pathLike : tenantPathLikes(tenantId)) {
            DepotHeadExample byPath = new DepotHeadExample();
            byPath.createCriteria()
                    .andFileNameLike(pathLike);
            putReferences(index, depotHeadMapper.selectByExample(byPath));
        }

        // 历史遗留 saleOrder/0
        DepotHeadExample legacy = new DepotHeadExample();
        legacy.createCriteria()
                .andFileNameLike("%saleOrder/0/%");
        putReferences(index, depotHeadMapper.selectByExample(legacy));
        return index;
    }

    private List<String> tenantPathLikes(Long tenantId) {
        List<String> likes = new ArrayList<>();
        likes.add("%" + SALE_ORDER_PREFIX + tenantId + "/%");
        likes.add("%" + ARCHIVE_PREFIX + tenantId + "/%");
        likes.add("%" + ORPHAN_PREFIX + tenantId + "/%");
        likes.add("%material/" + tenantId + "/%");
        likes.add("%financial/" + tenantId + "/%");
        likes.add("%temp/" + tenantId + "/%");
        likes.add("%bill/" + tenantId + "/%");
        return likes;
    }

    private void putReferences(RefIndex index, List<DepotHead> heads) {
        if (heads == null) {
            return;
        }
        for (DepotHead head : heads) {
            for (String path : splitPaths(head.getFileName())) {
                putPreferred(index.exact, path, head);
                putPreferred(index.fuzzy, matchKey(path), head);
            }
        }
    }

    private List<Path> buildScanRoots(Long tenantId) throws Exception {
        Path root = Paths.get(filePath).toAbsolutePath().normalize();
        List<Path> roots = new ArrayList<>();
        // 当前租户
        roots.add(root.resolve(SALE_ORDER_PREFIX + tenantId).normalize());
        roots.add(root.resolve(ARCHIVE_PREFIX + tenantId).normalize());
        roots.add(root.resolve(ORPHAN_PREFIX + tenantId).normalize());
        roots.add(root.resolve("material/" + tenantId).normalize());
        roots.add(root.resolve("financial/" + tenantId).normalize());
        roots.add(root.resolve("temp/" + tenantId).normalize());
        roots.add(root.resolve("bill/" + tenantId).normalize());
        // 历史遗留目录 saleOrder/0（现网大头常在这里）
        if (tenantId != null && tenantId != 0L) {
            roots.add(root.resolve(SALE_ORDER_PREFIX + "0").normalize());
            roots.add(root.resolve(ARCHIVE_PREFIX + "0").normalize());
            roots.add(root.resolve(ORPHAN_PREFIX + "0").normalize());
        }
        return roots;
    }

    private String resolveLocation(String rel, Long tenantId) {
        if (rel.startsWith(ARCHIVE_PREFIX + tenantId + "/") || rel.startsWith(ARCHIVE_PREFIX + "0/")) {
            return "archive";
        }
        if (rel.startsWith(ORPHAN_PREFIX + tenantId + "/") || rel.startsWith(ORPHAN_PREFIX + "0/")) {
            return "orphan";
        }
        if (rel.startsWith(SALE_ORDER_PREFIX + tenantId + "/") || rel.startsWith(SALE_ORDER_PREFIX + "0/")) {
            return "active";
        }
        if (rel.startsWith("material/" + tenantId + "/")
                || rel.startsWith("financial/" + tenantId + "/")
                || rel.startsWith("temp/" + tenantId + "/")
                || rel.startsWith("bill/" + tenantId + "/")) {
            return "other";
        }
        return null;
    }

    private void rollbackMoves(List<String> movedOld, List<String> movedNew) {
        for (int i = movedNew.size() - 1; i >= 0; i--) {
            try {
                Path dest = resolveUnderRoot(movedNew.get(i));
                Path src = resolveUnderRoot(movedOld.get(i));
                if (Files.exists(dest) && !Files.exists(src)) {
                    Files.createDirectories(src.getParent());
                    Files.move(dest, src, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (Exception rollbackEx) {
                logger.error("move rollback failed old={}, new={}", movedOld.get(i), movedNew.get(i), rollbackEx);
            }
        }
    }

    private AttachmentRow buildDiskRow(String rel, String loc, long size, Date fileTime,
                                       boolean referenced, boolean inProtect, DepotHead head) {
        AttachmentRow row = new AttachmentRow();
        row.setFilePath(rel);
        row.setFileName(rel.substring(rel.lastIndexOf('/') + 1));
        row.setLocation(loc);
        row.setFileSize(size);
        row.setFileExists(true);
        row.setFileTime(fileTime);
        row.setReferenced(referenced);
        row.setInProtectWindow(inProtect);
        if (head != null) {
            row.setHeadId(head.getId());
            row.setNumber(head.getNumber());
            row.setBillCreateTime(head.getCreateTime());
            row.setStatus(head.getStatus());
            row.setStatusName(billStatusName(head));
            row.setType(head.getType());
            row.setSubType(head.getSubType());
            row.setRowKey(head.getId() + "|" + rel);
        } else {
            row.setRowKey("orphan|" + rel);
            row.setStatusName("未引用");
        }
        return row;
    }

    private void rewriteAllReferences(Long tenantId, String oldPath, String newPathOrNull) {
        // 租户字段匹配
        DepotHeadExample byTenant = new DepotHeadExample();
        byTenant.createCriteria()
                .andTenantIdEqualTo(tenantId)
                .andFileNameIsNotNull()
                .andFileNameNotEqualTo("");
        applyPathRewrite(depotHeadMapper.selectByExample(byTenant), oldPath, newPathOrNull);

        // tenant_id 为空、但路径属于本租户目录的单据也要同步改写（含 delete_flag=1 归档单）
        DepotHeadExample byPath = new DepotHeadExample();
        byPath.createCriteria()
                .andFileNameLike("%" + oldPath + "%");
        applyPathRewrite(depotHeadMapper.selectByExample(byPath), oldPath, newPathOrNull);
    }

    /** 历史 saleOrder/0 路径可能挂在 tenant_id=0 / NULL 单据上 */
    private void rewriteAllReferencesForLegacyZero(String oldPath, String newPathOrNull) {
        DepotHeadExample example = new DepotHeadExample();
        example.createCriteria()
                .andFileNameLike("%saleOrder/0/%");
        applyPathRewrite(depotHeadMapper.selectByExample(example), oldPath, newPathOrNull);
    }

    private void applyPathRewrite(List<DepotHead> heads, String oldPath, String newPathOrNull) {
        if (heads == null) {
            return;
        }
        for (DepotHead head : heads) {
            if (!containsPath(head.getFileName(), oldPath)) {
                continue;
            }
            String next = newPathOrNull == null
                    ? removePath(head.getFileName(), oldPath)
                    : replacePath(head.getFileName(), oldPath, newPathOrNull);
            updateFileName(head.getId(), next);
        }
    }

    private void moveFile(String oldRel, String newRel) throws Exception {
        Path src = resolveUnderRoot(oldRel);
        Path dest = resolveUnderRoot(newRel);
        if (!Files.exists(src)) {
            throw new BusinessRunTimeException(500, "文件不存在: " + oldRel);
        }
        Files.createDirectories(dest.getParent());
        if (Files.exists(dest)) {
            throw new BusinessRunTimeException(500, "目标已存在: " + newRel);
        }
        Files.move(src, dest);
    }

    private void validateTenantManagedPath(String relPath, Long tenantId) {
        if (StringUtil.isEmpty(relPath) || relPath.contains("..")) {
            throw new BusinessRunTimeException(500, "非法附件路径");
        }
        if (resolveLocation(relPath, tenantId) == null) {
            throw new BusinessRunTimeException(500, "无权操作该附件路径");
        }
    }

    private String toArchivePath(String saleOrderPath) {
        if (!saleOrderPath.startsWith(SALE_ORDER_PREFIX)) {
            throw new BusinessRunTimeException(500, "仅支持 saleOrder 在用目录迁移");
        }
        return ARCHIVE_PREFIX + saleOrderPath.substring(SALE_ORDER_PREFIX.length());
    }

    private List<ItemRef> parseItems(List<Map<String, Object>> items) {
        if (items == null || items.isEmpty()) {
            throw new BusinessRunTimeException(500, "请选择附件");
        }
        List<ItemRef> list = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Map<String, Object> item : items) {
            String filePathRel = normalizeRelPath(String.valueOf(item.get("filePath")));
            if (StringUtil.isEmpty(filePathRel)) {
                throw new BusinessRunTimeException(500, "参数不完整");
            }
            if (!seen.add(filePathRel)) {
                continue;
            }
            ItemRef ref = new ItemRef();
            ref.headId = toLong(item.get("headId"));
            ref.filePath = filePathRel;
            list.add(ref);
        }
        return list;
    }

    private void updateFileName(Long headId, String fileNameField) {
        DepotHead update = new DepotHead();
        update.setId(headId);
        update.setFileName(fileNameField == null ? "" : fileNameField);
        int updated = depotHeadMapper.updateByPrimaryKeySelective(update);
        if (updated <= 0) {
            throw new BusinessRunTimeException(500, "更新单据附件失败");
        }
    }

    private Long resolveTenantId(HttpServletRequest request) {
        String token = request.getHeader("X-Access-Token");
        Long tenantId = Tools.getTenantIdByToken(token);
        if (tenantId == null || tenantId == 0L) {
            throw new BusinessRunTimeException(500, "无法识别租户，请重新登录");
        }
        return tenantId;
    }

    private Path resolveUnderRoot(String relPath) throws Exception {
        String normalized = normalizeRelPath(relPath);
        if (normalized.contains("..")) {
            throw new BusinessRunTimeException(500, "非法附件路径");
        }
        Path root = Paths.get(filePath).toAbsolutePath().normalize();
        Path target = root.resolve(normalized).normalize();
        if (!target.startsWith(root)) {
            throw new BusinessRunTimeException(500, "附件路径越界");
        }
        return target;
    }

    private static String normalizeRelPath(String path) {
        if (path == null) {
            return "";
        }
        String p = path.trim().replace('\\', '/');
        while (p.startsWith("/")) {
            p = p.substring(1);
        }
        return p;
    }

    private static List<String> splitPaths(String fileName) {
        if (StringUtil.isEmpty(fileName)) {
            return Collections.emptyList();
        }
        String[] arr = fileName.split(",");
        List<String> list = new ArrayList<>();
        for (String a : arr) {
            String p = normalizeRelPath(a);
            if (StringUtil.isNotEmpty(p)) {
                list.add(p);
            }
        }
        return list;
    }

    /**
     * 对照用：去掉空白并做 Unicode NFC。现网存在库路径带空格、磁盘文件名没空格的情况。
     */
    private static String matchKey(String path) {
        String p = normalizeRelPath(path);
        p = p.replaceAll("[\\s\\u00A0\\u3000]+", "");
        return Normalizer.normalize(p, Normalizer.Form.NFC);
    }

    private static boolean pathEquals(String left, String right) {
        return matchKey(left).equals(matchKey(right));
    }

    private static boolean containsPath(String fileNameField, String path) {
        for (String p : splitPaths(fileNameField)) {
            if (pathEquals(p, path)) {
                return true;
            }
        }
        return false;
    }

    private static String replacePath(String fileNameField, String oldPath, String newPath) {
        List<String> paths = splitPaths(fileNameField);
        List<String> next = new ArrayList<>();
        for (String p : paths) {
            next.add(pathEquals(p, oldPath) ? newPath : p);
        }
        return String.join(",", next);
    }

    private static String removePath(String fileNameField, String path) {
        List<String> paths = splitPaths(fileNameField);
        List<String> next = new ArrayList<>();
        for (String p : paths) {
            if (!pathEquals(p, path)) {
                next.add(p);
            }
        }
        return String.join(",", next);
    }

    private static boolean isSoftDeleted(DepotHead head) {
        return head != null && BusinessConstants.DELETE_FLAG_DELETED.equals(head.getDeleteFlag());
    }

    private static void putPreferred(Map<String, DepotHead> map, String key, DepotHead head) {
        DepotHead old = map.get(key);
        if (old == null || (isSoftDeleted(old) && !isSoftDeleted(head))) {
            map.put(key, head);
        }
    }

    private static String billStatusName(DepotHead head) {
        if (isSoftDeleted(head)) {
            return "客户不可见";
        }
        return statusName(head.getStatus());
    }

    private static String statusName(String status) {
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
        return status == null ? "" : status;
    }

    private static int parseProtectHours(String raw) {
        if (StringUtil.isEmpty(raw)) {
            return DEFAULT_PROTECT_HOURS;
        }
        try {
            int v = Integer.parseInt(raw);
            return v < 0 ? DEFAULT_PROTECT_HOURS : v;
        } catch (Exception e) {
            return DEFAULT_PROTECT_HOURS;
        }
    }

    private static Date parseDayStart(String day) throws Exception {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(day.length() <= 10 ? day + " 00:00:00" : day);
    }

    private static Date parseDayEnd(String day) throws Exception {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(day.length() <= 10 ? day + " 23:59:59" : day);
    }

    private static Long toLong(Object val) {
        if (val == null) {
            return null;
        }
        if (val instanceof Number) {
            return ((Number) val).longValue();
        }
        String s = String.valueOf(val).trim();
        if (StringUtil.isEmpty(s) || "null".equalsIgnoreCase(s)) {
            return null;
        }
        return Long.parseLong(s);
    }

    private static class ItemRef {
        private Long headId;
        private String filePath;
    }

    private static class RefIndex {
        private final Map<String, DepotHead> exact = new HashMap<>();
        private final Map<String, DepotHead> fuzzy = new HashMap<>();

        private DepotHead find(String relPath) {
            DepotHead head = exact.get(relPath);
            if (head != null) {
                return head;
            }
            return fuzzy.get(matchKey(relPath));
        }
    }
}
