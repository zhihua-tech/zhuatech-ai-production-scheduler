-- 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
CREATE TABLE IF NOT EXISTS aips_plan_run (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  previous_id BIGINT NOT NULL,
  label VARCHAR(80) NOT NULL,
  issuer VARCHAR(80) NOT NULL,
  issued_at DATETIME(6) NOT NULL,
  rationale VARCHAR(300) NOT NULL,
  payload MEDIUMTEXT NOT NULL,
  CONSTRAINT uk_plan_previous UNIQUE(previous_id),
  INDEX idx_plan_actor(issuer, issued_at)
);
