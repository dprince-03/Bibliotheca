-- The device name a client app gives a session, for the person's list of sessions (ACC-06).
-- Chosen by the app, such as "Firefox on Linux". No IP address or raw user agent is kept.
alter table sessions add column device_name text check (char_length(device_name) <= 60);
