-- ------------------------------------------------------
--  Audit tables: indexes on (HISope, HISdat, HISact) that are not unique
--  The script can be applied again: it only rebuilds the indexes that are still unique
-- ------------------------------------------------------
DECLARE @sql nvarchar(max) = N'';

SELECT @sql = @sql
    + N'DROP INDEX ' + QUOTENAME(i.name) + N' ON ' + QUOTENAME(SCHEMA_NAME(t.schema_id)) + N'.' + QUOTENAME(t.name) + N'; '
    + N'CREATE INDEX ' + QUOTENAME(i.name) + N' ON ' + QUOTENAME(SCHEMA_NAME(t.schema_id)) + N'.' + QUOTENAME(t.name)
    + N' (HISope, HISdat, HISact); '
FROM sys.indexes i
JOIN sys.tables t ON t.object_id = i.object_id
WHERE t.schema_id = SCHEMA_ID()
  AND i.name = t.name + N'I1'
  AND i.is_unique = 1
  AND i.is_primary_key = 0
  AND i.is_unique_constraint = 0
  AND t.name IN (N'HISope', N'HISAweAppPar', N'HISAweThm', N'HISAwePro', N'HISAweDbs', N'HISAweSit', N'HISAweMod',
                 N'HISAweSitModDbs', N'HISAweModOpe', N'HISAweModPro', N'HISAweEmlSrv', N'HISAweScrRes', N'HISAweQue');

EXEC sp_executesql @sql;
