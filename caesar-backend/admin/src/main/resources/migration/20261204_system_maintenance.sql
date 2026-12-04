-- 为已有数据库注册系统管理菜单；重复执行安全。

INSERT INTO caesar_menu (parent_id, menu_index, menu_name, location, node_type, menu_type, extend_properties)
SELECT root.id, entries.menu_index, entries.menu_name, 2, 2, 1, NULL
FROM caesar_menu root
JOIN (
  SELECT 'datasource' menu_index, '数据源管理' menu_name
  UNION ALL SELECT 'directory-mapping', '目录与数据库映射'
  UNION ALL SELECT 'dqc-library', 'DQC 规则库'
  UNION ALL SELECT 'review-config', '审核配置'
) entries
WHERE root.menu_index = 'system'
AND NOT EXISTS (SELECT 1 FROM caesar_menu existing WHERE existing.menu_index = entries.menu_index);
