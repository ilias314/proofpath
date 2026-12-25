CREATE TABLE app_setting (
    key   text PRIMARY KEY,
    value text NOT NULL
);

INSERT INTO app_setting (key, value) VALUES ('ai.monthly_cap_usd', '15');
