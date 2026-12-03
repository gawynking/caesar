-- One reviewer action now completes the publish review. Run once against an existing database.
-- Preserve the former schema rows before collapsing multi-level records.
CREATE TABLE IF NOT EXISTS caesar_task_review_record_reviewer (
    record_id INT NOT NULL COMMENT '审核记录ID',
    user_id INT NOT NULL COMMENT '被分配审核人ID',
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '分配时间',
    PRIMARY KEY (record_id, user_id),
    KEY idx_review_record_reviewer_user (user_id, record_id),
    CONSTRAINT fk_review_assignment_record FOREIGN KEY (record_id) REFERENCES caesar_task_review_record (id) ON DELETE CASCADE,
    CONSTRAINT fk_review_assignment_user FOREIGN KEY (user_id) REFERENCES caesar_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务审核记录审核人关联表';

CREATE TABLE IF NOT EXISTS caesar_task_review_record_legacy LIKE caesar_task_review_record;
INSERT IGNORE INTO caesar_task_review_record_legacy
SELECT * FROM caesar_task_review_record;

INSERT IGNORE INTO caesar_task_review_record_reviewer (record_id, user_id)
SELECT r.id, u.id
FROM caesar_task_review_record r
JOIN caesar_user u ON FIND_IN_SET(u.id, r.review_users) > 0;

DROP TEMPORARY TABLE IF EXISTS tmp_caesar_review_merge;
CREATE TEMPORARY TABLE tmp_caesar_review_merge AS
SELECT task_id,
       task_version,
       MIN(id) AS canonical_id,
       MAX(CASE WHEN review_result = -1 OR review_status IN (3, 4) THEN 1 ELSE 0 END) AS has_rejection,
       MAX(CASE WHEN review_status = 1 AND review_result = 0 THEN 1 ELSE 0 END) AS has_pending,
       MAX(review_user) AS last_reviewer,
       MAX(audit_message) AS audit_message
FROM caesar_task_review_record
GROUP BY task_id, task_version;

INSERT IGNORE INTO caesar_task_review_record_reviewer (record_id, user_id)
SELECT m.canonical_id, assigned.user_id
FROM tmp_caesar_review_merge m
JOIN caesar_task_review_record r ON r.task_id = m.task_id AND r.task_version = m.task_version
JOIN caesar_task_review_record_reviewer assigned ON assigned.record_id = r.id;

DELETE assigned
FROM caesar_task_review_record_reviewer assigned
JOIN caesar_task_review_record r ON r.id = assigned.record_id
JOIN tmp_caesar_review_merge m ON m.task_id = r.task_id AND m.task_version = r.task_version
WHERE r.id <> m.canonical_id;

UPDATE caesar_task_review_record canonical
JOIN tmp_caesar_review_merge m ON m.canonical_id = canonical.id
SET canonical.review_status = CASE
        WHEN m.has_rejection = 1 THEN 3
        WHEN m.has_pending = 1 THEN 1
        ELSE 5
    END,
    canonical.review_result = CASE
        WHEN m.has_rejection = 1 THEN -1
        WHEN m.has_pending = 1 THEN 0
        ELSE 1
    END,
    canonical.review_user = CASE WHEN m.has_pending = 1 THEN NULL ELSE m.last_reviewer END,
    canonical.audit_message = m.audit_message;

DELETE r
FROM caesar_task_review_record r
JOIN tmp_caesar_review_merge m ON m.task_id = r.task_id AND m.task_version = r.task_version
WHERE r.id <> m.canonical_id;

DELETE c1
FROM caesar_task_review_config c1
JOIN caesar_task_review_config c2
  ON c1.group_id = c2.group_id
 AND c1.task_type = c2.task_type
 AND c1.review_user = c2.review_user
 AND c1.id > c2.id;

ALTER TABLE caesar_task_review_config
    DROP COLUMN review_level,
    ADD UNIQUE INDEX uk_task_review_config_reviewer (group_id, task_type, review_user);
ALTER TABLE caesar_task_review_record DROP COLUMN review_level, DROP COLUMN review_users;
ALTER TABLE caesar_task_review_record
    ADD INDEX idx_review_task_stage (task_id, review_status, review_result),
    ADD INDEX idx_review_task_version (task_id, task_version);

DROP TEMPORARY TABLE IF EXISTS tmp_caesar_review_merge;
