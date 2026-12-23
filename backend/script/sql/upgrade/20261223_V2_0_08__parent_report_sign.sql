-- T34 家长版报告在线签字留痕（幂等）
SET @t34_sql = (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE focus_report ADD COLUMN parent_sign_json JSON NULL COMMENT ''家长在线签字记录（监护人/方式/时间/签字件）'' AFTER section_meta_json',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'focus_report' AND column_name = 'parent_sign_json'
);
PREPARE t34_stmt FROM @t34_sql;
EXECUTE t34_stmt;
DEALLOCATE PREPARE t34_stmt;
