-- 仓库与库位管理（新建/编辑仓库、分仓调拨）使用 inventory:manage，
-- 该权限此前只在代码中使用、未落库，导致除超管外无人可操作。

INSERT INTO sys_permissions (id, tenant_id, code, name, module, created_at, updated_at, built_in, version)
VALUES
    ('00000000-0000-4000-8000-000000008201','default','inventory:manage','仓库与库位管理','inventory',now(),now(),true,0)
ON CONFLICT (tenant_id, code) DO NOTHING;

INSERT INTO sys_role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM sys_roles role
JOIN sys_permissions permission ON permission.tenant_id = role.tenant_id
WHERE role.code IN ('ADMIN')
  AND permission.code = 'inventory:manage'
ON CONFLICT DO NOTHING;
