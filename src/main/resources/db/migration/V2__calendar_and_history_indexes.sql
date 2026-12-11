CREATE INDEX IF NOT EXISTS idx_hearings_starts_at ON hearings(starts_at);
CREATE INDEX IF NOT EXISTS idx_hearings_case ON hearings(court_case_id);
CREATE INDEX IF NOT EXISTS idx_events_case_date ON case_events(court_case_id, occurred_at, id);
CREATE INDEX IF NOT EXISTS idx_photos_case ON case_photos(court_case_id);
CREATE INDEX IF NOT EXISTS idx_roles_user ON user_roles(user_id);
