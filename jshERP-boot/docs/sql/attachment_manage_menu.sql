-- 附件管理菜单（系统管理下）+ 自动授权
-- 用法：在业务库执行本脚本后，重新登录即可。
-- 说明：
-- 1) 租户账号在「角色管理 → 分配功能」里会隐藏整棵「系统管理」，界面勾选不到本菜单是正常的。
-- 2) 本脚本会把权限追加到「已拥有日志管理」的角色上（与侧栏已有系统菜单的管理员角色对齐）。

INSERT INTO jsh_function
  (number, name, parent_number, url, component, state, sort, enabled, type, push_btn, icon, delete_flag)
SELECT
  '000113',
  '附件管理',
  '0001',
  '/system/attachment',
  '/system/AttachmentList',
  b'0',
  '0176',
  b'1',
  '电脑版',
  '1',
  'profile',
  '0'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM jsh_function WHERE url = '/system/attachment' AND delete_flag = '0'
);

-- 给已有「日志管理」权限的角色追加「附件管理」
UPDATE jsh_user_business ub
JOIN (
  SELECT f_att.id AS att_id, f_log.id AS log_id
  FROM jsh_function f_att
  JOIN jsh_function f_log
    ON f_log.url = '/system/log' AND f_log.delete_flag = '0'
  WHERE f_att.url = '/system/attachment' AND f_att.delete_flag = '0'
) x
SET ub.value = CONCAT(IFNULL(ub.value, ''), '[', x.att_id, ']')
WHERE ub.type = 'RoleFunctions'
  AND ub.delete_flag = '0'
  AND ub.value LIKE CONCAT('%[', x.log_id, ']%')
  AND ub.value NOT LIKE CONCAT('%[', x.att_id, ']%');
