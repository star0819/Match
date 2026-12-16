-- SQL*Plus: connect as the owner of a new, dedicated application schema.
WHENEVER OSERROR EXIT FAILURE ROLLBACK
WHENEVER SQLERROR EXIT FAILURE ROLLBACK
SET DEFINE OFF
SET AUTOCOMMIT OFF

DECLARE
    object_count NUMBER;
BEGIN
    IF USER IN ('SYS', 'SYSTEM') OR USER <> SYS_CONTEXT('USERENV', 'CURRENT_SCHEMA') THEN
        RAISE_APPLICATION_ERROR(-20001, 'Connect as the application schema owner.');
    END IF;
    SELECT COUNT(*) INTO object_count FROM USER_OBJECTS;
    IF object_count <> 0 THEN
        RAISE_APPLICATION_ERROR(-20002, 'Installation requires an empty schema.');
    END IF;
END;
/

@@01_schema.sql
@@02_rbac.sql

-- Fail before committing RBAC if initialization was incomplete.
DECLARE
    n NUMBER;
BEGIN
    SELECT COUNT(*) INTO n FROM SYS_ROLE
    WHERE CODE IN ('ADMIN', 'RECRUITER', 'JOB_SEEKER');
    IF n <> 3 THEN
        RAISE_APPLICATION_ERROR(-20003, 'Missing built-in roles.');
    END IF;
    SELECT COUNT(*) INTO n
    FROM SYS_ROLE_PERMISSION rp
    JOIN SYS_ROLE r ON r.ID = rp.ROLE_ID
    JOIN SYS_PERMISSION p ON p.ID = rp.PERMISSION_ID
    WHERE r.CODE = 'ADMIN' AND p.CODE IN ('admin:rbac:read', 'admin:rbac:write');
    IF n <> 2 THEN
        RAISE_APPLICATION_ERROR(-20004, 'Missing ADMIN permissions.');
    END IF;
    SELECT COUNT(*) INTO n FROM SYS_ROLE_PERMISSION;
    IF n <> 2 THEN
        RAISE_APPLICATION_ERROR(-20005, 'Unexpected permission grants.');
    END IF;
    SELECT COUNT(*) INTO n FROM SYS_USER;
    IF n <> 0 THEN
        RAISE_APPLICATION_ERROR(-20006, 'Unexpected user accounts.');
    END IF;
END;
/
COMMIT;
SET DEFINE ON
PROMPT Match authentication schema initialized. No users created.
