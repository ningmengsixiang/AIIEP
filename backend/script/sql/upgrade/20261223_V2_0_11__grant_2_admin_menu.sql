-- 为各机构租户管理员补齐 2.0 业务菜单与按钮授权（20110–20164，幂等）
insert into sys_role_menu (role_id, menu_id)
select r.role_id, m.menu_id
from sys_role r
join sys_menu m on m.menu_id between 20110 and 20278
left join sys_role_menu rm on rm.role_id = r.role_id and rm.menu_id = m.menu_id
where r.role_key = 'admin' and r.del_flag = '0' and rm.role_id is null;
