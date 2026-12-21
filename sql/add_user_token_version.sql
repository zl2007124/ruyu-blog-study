-- Execute once against the existing user table; do not rebuild the table.
ALTER TABLE blog.sys_user
ADD COLUMN token_version INT NOT NULL DEFAULT 0
COMMENT '凭证版本，修改密码时递增';
