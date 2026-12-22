-- T33 居家干预指导库（20133 / 按钮 20243-20247）与家庭观察记录（20134 / 按钮 20248）角色授权
-- 仅租户管理员（role_key=admin）拥有指导库编辑 / 提交 / 审核 / 下架与家庭观察复核权限。
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
  FROM sys_role r
  JOIN sys_menu m ON m.menu_id IN (20133, 20134, 20243, 20244, 20245, 20246, 20247, 20248)
 WHERE r.role_key = 'admin'
   AND NOT EXISTS (
       SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
   );
