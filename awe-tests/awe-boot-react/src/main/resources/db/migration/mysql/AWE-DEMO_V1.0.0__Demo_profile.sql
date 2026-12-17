-- ------------------------------------------------------
--  Demo profile (DMO) for the public demo environments (react-staging / react-demo)
--  Module AWE-DEMO: it runs only where awe.database.migration-modules lists AWE-DEMO (the config maps of those
--  environments). By default (local, tests) the module is not listed and test keeps the ADM profile.
--  The demo user test (credentials on the login page) gets DMO: everything but the scheduler management and the
--  administration. The second seeded administrator, pei, is disabled.
--  The script can be applied again: it succeeds on a database where the same change was applied by hand. The profile
--  and each permission are inserted only when they do not exist, DMO is looked up by its acronym, and the sequences
--  (ProKey, ProPerKey) are only moved forward, past the identifiers in use.
-- ------------------------------------------------------

--  Profile DMO, with the theme, initial screen and restriction of ADM. The identifier follows the highest profile
--  identifier and ProKey (as the predefined profiles do), so it never collides with a profile created by the screens
INSERT INTO AwePro (IdePro, Acr, Nam, IdeThm, ScrIni, Res, Act)
SELECT GREATEST((SELECT COALESCE(MAX(p.IdePro), 0) FROM AwePro p),
                (SELECT COALESCE(MAX(k.KeyVal), 0) FROM AweKey k WHERE k.KeyNam = 'ProKey')) + 1,
       'DMO', 'Demo', adm.IdeThm, adm.ScrIni, adm.Res, 1
FROM AwePro adm
WHERE adm.Acr = 'ADM'
  AND NOT EXISTS(SELECT * FROM AwePro d WHERE d.Acr = 'DMO');

UPDATE AweKey
SET KeyVal = (SELECT MAX(IdePro) FROM AwePro)
WHERE KeyNam = 'ProKey'
  AND KeyVal < (SELECT COALESCE(MAX(IdePro), 0) FROM AwePro);

--  Permissions of DMO: everything but scheduler.update, scheduler.execute, any write on users, profiles, permissions,
--  system and access, sql-extractor.* and developer.*. Only the missing ones are inserted, numbered after the highest
--  identifier in use and ProPerKey
INSERT INTO AweProPer (IdeAweProPer, IdePro, Per)
SELECT base.LastId + ROW_NUMBER() OVER (ORDER BY req.Ord), dmo.IdePro, req.Per
FROM (SELECT 1 AS Ord, 'users.read' AS Per
      UNION ALL SELECT 2, 'profiles.read'
      UNION ALL SELECT 3, 'permissions.read'
      UNION ALL SELECT 4, 'system.read'
      UNION ALL SELECT 5, 'access.read'
      UNION ALL SELECT 6, 'audit.read'
      UNION ALL SELECT 7, 'scheduler.read'
      UNION ALL SELECT 8, 'self.read'
      UNION ALL SELECT 9, 'self.update'
      UNION ALL SELECT 10, 'default.read'
      UNION ALL SELECT 11, 'default.write'
      UNION ALL SELECT 12, 'themes.read'
      UNION ALL SELECT 13, 'themes.create'
      UNION ALL SELECT 14, 'themes.update'
      UNION ALL SELECT 15, 'themes.delete'
      UNION ALL SELECT 16, 'themes.export'
      UNION ALL SELECT 17, 'subscriptions.read'
      UNION ALL SELECT 18, 'subscriptions.create'
      UNION ALL SELECT 19, 'subscriptions.update'
      UNION ALL SELECT 20, 'subscriptions.delete'
      UNION ALL SELECT 21, 'invoices.read'
      UNION ALL SELECT 22, 'invoices.create'
      UNION ALL SELECT 23, 'invoices.update'
      UNION ALL SELECT 24, 'invoices.delete'
      UNION ALL SELECT 25, 'invoices.export'
      UNION ALL SELECT 26, 'invoices.approve') req
JOIN AwePro dmo ON dmo.Acr = 'DMO'
CROSS JOIN (SELECT GREATEST((SELECT COALESCE(MAX(pp.IdeAweProPer), 0) FROM AweProPer pp),
                            (SELECT COALESCE(MAX(k.KeyVal), 0) FROM AweKey k WHERE k.KeyNam = 'ProPerKey')) AS LastId) base
WHERE NOT EXISTS(SELECT * FROM AweProPer a WHERE a.IdePro = dmo.IdePro AND a.Per = req.Per);

UPDATE AweKey
SET KeyVal = (SELECT MAX(IdeAweProPer) FROM AweProPer)
WHERE KeyNam = 'ProPerKey'
  AND KeyVal < (SELECT COALESCE(MAX(IdeAweProPer), 0) FROM AweProPer);

--  test keeps only DMO: its additional profiles are removed and DMO becomes its main profile. Both steps run only
--  when exactly one DMO exists, so test never loses its profiles without getting DMO
DELETE FROM AweOpeRol
WHERE IdeOpe IN (SELECT o.IdeOpe FROM ope o WHERE o.l1_nom = 'test')
  AND (SELECT COUNT(*) FROM AwePro d WHERE d.Acr = 'DMO') = 1;

UPDATE ope
SET IdePro = (SELECT d.IdePro FROM AwePro d WHERE d.Acr = 'DMO'), dat_mod = NOW()
WHERE l1_nom = 'test'
  AND (SELECT COUNT(*) FROM AwePro d WHERE d.Acr = 'DMO') = 1
  AND NOT (IdePro <=> (SELECT d.IdePro FROM AwePro d WHERE d.Acr = 'DMO'));

--  pei is disabled and locked
UPDATE ope
SET l1_act = 0, PwdLck = 1, dat_mod = NOW()
WHERE l1_nom = 'pei'
  AND NOT (l1_act <=> 0 AND PwdLck <=> 1);
