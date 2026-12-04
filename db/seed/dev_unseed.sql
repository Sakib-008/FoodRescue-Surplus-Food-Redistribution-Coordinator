-- Removes everything created by dev_seed.sql (all users with an @seed.local e-mail and their data).
-- Also removes data other users created that points at seed users (e.g. requests on seed donations).
BEGIN;
CREATE TEMP TABLE seed_users AS SELECT id FROM users WHERE email LIKE '%@seed.local';
CREATE TEMP TABLE seed_donations AS SELECT id FROM donations WHERE donor_id IN (SELECT id FROM seed_users);
CREATE TEMP TABLE seed_requests AS
  SELECT id FROM donation_requests WHERE donation_id IN (SELECT id FROM seed_donations) OR recipient_id IN (SELECT id FROM seed_users);
DELETE FROM notifications WHERE user_id IN (SELECT id FROM seed_users);
DELETE FROM pickup_tasks  WHERE request_id IN (SELECT id FROM seed_requests) OR volunteer_id IN (SELECT id FROM seed_users);
DELETE FROM donation_requests WHERE id IN (SELECT id FROM seed_requests);
DELETE FROM donation_allergens WHERE donation_id IN (SELECT id FROM seed_donations);
DELETE FROM donations     WHERE id IN (SELECT id FROM seed_donations);
DELETE FROM users         WHERE id IN (SELECT id FROM seed_users);
COMMIT;
