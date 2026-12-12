--liquibase formatted sql

--changeset java-app:006-user-credentials
ALTER TABLE app_user
    ADD COLUMN password_hash varchar(255),
    ADD COLUMN auth_version uuid;

CREATE INDEX ix_app_user_school ON app_user (school_id, id);
CREATE INDEX ix_subject_teacher ON subject (teacher_id, id);
CREATE INDEX ix_subject_membership_student ON subject_students (students_id, subject_id);
CREATE INDEX ix_grade_student ON grade (student_id, id);
CREATE INDEX ix_grade_subject ON grade (subject_id, id);

--changeset java-app:007-refresh-sessions
CREATE TABLE auth_session (
    id uuid PRIMARY KEY,
    user_id uuid NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    auth_version uuid NOT NULL,
    expires_at timestamptz NOT NULL,
    revoked_at timestamptz
);

CREATE INDEX ix_auth_session_user ON auth_session (user_id);
CREATE INDEX ix_auth_session_expiry ON auth_session (expires_at);

CREATE TABLE auth_refresh_token (
    token_hash varchar(64) PRIMARY KEY,
    session_id uuid NOT NULL REFERENCES auth_session(id) ON DELETE CASCADE,
    used_at timestamptz
);

CREATE INDEX ix_auth_refresh_session ON auth_refresh_token (session_id);
