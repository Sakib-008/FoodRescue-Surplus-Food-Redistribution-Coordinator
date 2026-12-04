-- =====================================================================
-- FoodRescue DEVELOPMENT / DEMO seed data  (PostgreSQL)
--   * NOT a Flyway migration - it is never run automatically and must not be used in production.
--   * Run AFTER the app has started once (Flyway has created the schema and the food categories).
--   * Idempotent: does nothing if the seed users already exist. Remove with db/seed/dev_unseed.sql.
--   * All times are relative to NOW(), so the data is "fresh" whenever you load it.
--   * Every account below has the password  Password123   (BCrypt hash stored, cost 10).
-- =====================================================================
DO $$
DECLARE
  pw CONSTANT text := '$2b$10$EUlebpwBPfLRje0L.sszU.VS2eh4hFi/PthW4HzlB832i62XBGaLO';
  c_meals bigint; c_bakery bigint; c_veg bigint; c_dairy bigint; c_pack bigint;
  g_fork bigint; g_bakery bigint; g_super bigint; g_rahim bigint;
  r_hope bigint; r_shelter bigint; r_karim bigint;
  v_anika bigint; v_tanvir bigint; v_mitu bigint;
  d1 bigint; d2 bigint; d3 bigint; d4 bigint; d5 bigint; d6 bigint; d7 bigint; d8 bigint; d9 bigint; d10 bigint;
  q bigint; p bigint;
BEGIN
  IF EXISTS (SELECT 1 FROM users WHERE email = 'greenfork@seed.local') THEN
    RAISE NOTICE 'Seed data already present - nothing to do.'; RETURN;
  END IF;
  IF (SELECT count(*) FROM food_categories) = 0 OR (SELECT count(*) FROM allergens) = 0 THEN
    RAISE EXCEPTION 'food_categories is empty - start the application once (Flyway) before seeding';
  END IF;

  SELECT id INTO c_meals  FROM food_categories WHERE name = 'Cooked Meals';
  SELECT id INTO c_bakery FROM food_categories WHERE name = 'Bakery & Bread';
  SELECT id INTO c_veg    FROM food_categories WHERE name = 'Fruits & Vegetables';
  SELECT id INTO c_dairy  FROM food_categories WHERE name = 'Dairy & Eggs';
  SELECT id INTO c_pack   FROM food_categories WHERE name = 'Packaged Food';

  -- ---------------------------------------------------------------- users
  INSERT INTO users (email, password_hash, full_name, phone, role, address, lat, lng) VALUES
    ('greenfork@seed.local',  pw, 'Green Fork Restaurant',   '+880 1700-000001', 'DONOR',     'KDA Avenue, Khulna',          22.8456, 89.5403) RETURNING id INTO g_fork;
  INSERT INTO users (email, password_hash, full_name, phone, role, address, lat, lng) VALUES
    ('dailybread@seed.local', pw, 'Daily Bread Bakery',      '+880 1700-000002', 'DONOR',     'Sonadanga, Khulna',           22.8190, 89.5520) RETURNING id INTO g_bakery;
  INSERT INTO users (email, password_hash, full_name, phone, role, address, lat, lng) VALUES
    ('sunrise@seed.local',    pw, 'Sunrise Supermarket',     '+880 1700-000003', 'DONOR',     'Boyra Bazar, Khulna',         22.8300, 89.5600) RETURNING id INTO g_super;
  INSERT INTO users (email, password_hash, full_name, phone, role, address, lat, lng) VALUES
    ('rahim@seed.local',      pw, 'Rahim Uddin (event host)','+880 1700-000004', 'DONOR',     'Daulatpur, Khulna',           22.8650, 89.5100) RETURNING id INTO g_rahim;
  INSERT INTO users (email, password_hash, full_name, phone, role, address, lat, lng) VALUES
    ('hope@seed.local',       pw, 'Hope Foundation',         '+880 1800-000001', 'RECIPIENT', 'Khalishpur, Khulna',          22.8700, 89.5300) RETURNING id INTO r_hope;
  INSERT INTO users (email, password_hash, full_name, phone, role, address, lat, lng) VALUES
    ('shelter@seed.local',    pw, 'Khulna Shelter Home',     '+880 1800-000002', 'RECIPIENT', 'Sher-e-Bangla Road, Khulna',  22.8480, 89.5450) RETURNING id INTO r_shelter;
  INSERT INTO users (email, password_hash, full_name, phone, role, address, lat, lng) VALUES
    ('karim@seed.local',      pw, 'Karim Hossain',           '+880 1800-000003', 'RECIPIENT', 'Rupsha, Khulna',              22.8000, 89.5600) RETURNING id INTO r_karim;
  INSERT INTO users (email, password_hash, full_name, phone, role, address, lat, lng) VALUES
    ('anika@seed.local',      pw, 'Anika Rahman',            '+880 1900-000001', 'VOLUNTEER', 'Khulna',                      22.8400, 89.5500) RETURNING id INTO v_anika;
  INSERT INTO users (email, password_hash, full_name, phone, role, address, lat, lng) VALUES
    ('tanvir@seed.local',     pw, 'Tanvir Ahmed',            '+880 1900-000002', 'VOLUNTEER', 'Khulna',                      22.8350, 89.5350) RETURNING id INTO v_tanvir;
  INSERT INTO users (email, password_hash, full_name, phone, role, address, lat, lng) VALUES
    ('mitu@seed.local',       pw, 'Mitu Akter',              '+880 1900-000003', 'VOLUNTEER', 'Khulna',                      22.8250, 89.5550) RETURNING id INTO v_mitu;

  -- ---------------------------------------------------------------- donations
  -- D1: AVAILABLE, 10 portions already accepted (picked up, in transit)
  INSERT INTO donations (donor_id, category_id, food_name, description, quantity_total, quantity_available, unit, expiry_at,
      pickup_address, lat, lng, pickup_from, pickup_to, storage_conditions, allergen_notes, status, created_at, updated_at)
  VALUES (g_fork, c_meals, 'Vegetable biryani', 'Cooked this evening, still warm. Packed in foil trays.', 40, 30, 'portions',
      now() + interval '6 hours', 'KDA Avenue, Khulna', 22.8456, 89.5403, now() - interval '30 minutes', now() + interval '4 hours',
      'Keep hot or refrigerate within 2 hours', 'Contains nuts (cashew)', 'AVAILABLE', now() - interval '2 hours', now() - interval '1 hour')
  RETURNING id INTO d1;
  -- D2: AVAILABLE, untouched
  INSERT INTO donations (donor_id, category_id, food_name, description, quantity_total, quantity_available, unit, expiry_at,
      pickup_address, lat, lng, pickup_from, pickup_to, storage_conditions, allergen_notes, status, created_at, updated_at)
  VALUES (g_bakery, c_bakery, 'Assorted bread loaves', 'End-of-day sandwich loaves and buns.', 30, 30, 'pieces',
      now() + interval '20 hours', 'Sonadanga, Khulna', 22.8190, 89.5520, now() + interval '1 hour', now() + interval '12 hours',
      'Store in a cool, dry place', 'Contains gluten, milk, eggs', 'AVAILABLE', now() - interval '3 hours', now() - interval '3 hours')
  RETURNING id INTO d2;
  -- D3: AVAILABLE, 10 kg accepted (pickup still OPEN)
  INSERT INTO donations (donor_id, category_id, food_name, description, quantity_total, quantity_available, unit, expiry_at,
      pickup_address, lat, lng, pickup_from, pickup_to, storage_conditions, allergen_notes, status, created_at, updated_at)
  VALUES (g_super, c_veg, 'Mixed fresh vegetables', 'Slightly blemished but fresh: tomatoes, gourd, spinach.', 25, 15, 'kg',
      now() + interval '30 hours', 'Boyra Bazar, Khulna', 22.8300, 89.5600, now() + interval '1 hour', now() + interval '10 hours',
      'Keep cool and dry', NULL, 'AVAILABLE', now() - interval '5 hours', now() - interval '1 hour')
  RETURNING id INTO d3;
  -- D4: RESERVED (everything accepted), pickup ASSIGNED
  INSERT INTO donations (donor_id, category_id, food_name, description, quantity_total, quantity_available, unit, expiry_at,
      pickup_address, lat, lng, pickup_from, pickup_to, storage_conditions, allergen_notes, status, created_at, updated_at)
  VALUES (g_fork, c_meals, 'Dal and rice', 'Lentil curry with steamed rice.', 20, 0, 'portions',
      now() + interval '5 hours', 'KDA Avenue, Khulna', 22.8456, 89.5403, now() - interval '15 minutes', now() + interval '3 hours',
      'Keep hot', 'None known', 'RESERVED', now() - interval '4 hours', now() - interval '2 hours')
  RETURNING id INTO d4;
  -- D5: COMPLETED (delivered yesterday)
  INSERT INTO donations (donor_id, category_id, food_name, description, quantity_total, quantity_available, unit, expiry_at,
      pickup_address, lat, lng, pickup_from, pickup_to, storage_conditions, allergen_notes, status, created_at, updated_at)
  VALUES (g_bakery, c_bakery, 'Butter croissants', 'Baked this morning.', 24, 0, 'pieces',
      now() - interval '10 hours', 'Sonadanga, Khulna', 22.8190, 89.5520, now() - interval '30 hours', now() - interval '20 hours',
      'Room temperature', 'Contains gluten, milk, eggs', 'COMPLETED', now() - interval '34 hours', now() - interval '22 hours')
  RETURNING id INTO d5;
  -- D6: EXPIRED, nobody claimed it
  INSERT INTO donations (donor_id, category_id, food_name, description, quantity_total, quantity_available, unit, expiry_at,
      pickup_address, lat, lng, pickup_from, pickup_to, storage_conditions, allergen_notes, status, created_at, updated_at)
  VALUES (g_super, c_dairy, 'Yogurt cups (best before today)', NULL, 50, 50, 'packs',
      now() - interval '2 hours', 'Boyra Bazar, Khulna', 22.8300, 89.5600, now() - interval '12 hours', now() - interval '4 hours',
      'Refrigerate at 4C or below', 'Contains milk', 'EXPIRED', now() - interval '14 hours', now() - interval '2 hours')
  RETURNING id INTO d6;
  -- D7: CANCELLED by the donor
  INSERT INTO donations (donor_id, category_id, food_name, description, quantity_total, quantity_available, unit, expiry_at,
      pickup_address, lat, lng, pickup_from, pickup_to, storage_conditions, allergen_notes, status, created_at, updated_at)
  VALUES (g_rahim, c_meals, 'Wedding leftovers - beef curry', 'Event was smaller than planned.', 60, 60, 'portions',
      now() + interval '4 hours', 'Daulatpur, Khulna', 22.8650, 89.5100, now() + interval '1 hour', now() + interval '3 hours',
      'Keep hot', NULL, 'CANCELLED', now() - interval '6 hours', now() - interval '5 hours')
  RETURNING id INTO d7;
  -- D8: AVAILABLE but expiring in 90 minutes -> the expiry job sends a warning on its first run
  INSERT INTO donations (donor_id, category_id, food_name, description, quantity_total, quantity_available, unit, expiry_at,
      pickup_address, lat, lng, pickup_from, pickup_to, storage_conditions, allergen_notes, status, created_at, updated_at)
  VALUES (g_super, c_dairy, 'Fresh milk (1 L packs)', 'Date today - needs to go quickly.', 30, 30, 'l',
      now() + interval '90 minutes', 'Boyra Bazar, Khulna', 22.8300, 89.5600, now(), now() + interval '60 minutes',
      'Refrigerate', 'Contains milk', 'AVAILABLE', now() - interval '1 hour', now() - interval '1 hour')
  RETURNING id INTO d8;
  -- D9: AVAILABLE with two PENDING requests waiting for the donor
  INSERT INTO donations (donor_id, category_id, food_name, description, quantity_total, quantity_available, unit, expiry_at,
      pickup_address, lat, lng, pickup_from, pickup_to, storage_conditions, allergen_notes, status, created_at, updated_at)
  VALUES (g_rahim, c_veg, 'Seasonal fruit baskets', 'Bananas, guava and papaya.', 12, 12, 'kg',
      now() + interval '26 hours', 'Daulatpur, Khulna', 22.8650, 89.5100, now() + interval '2 hours', now() + interval '14 hours',
      'Keep cool', NULL, 'AVAILABLE', now() - interval '2 hours', now() - interval '2 hours')
  RETURNING id INTO d9;
  -- D10: long shelf life
  INSERT INTO donations (donor_id, category_id, food_name, description, quantity_total, quantity_available, unit, expiry_at,
      pickup_address, lat, lng, pickup_from, pickup_to, storage_conditions, allergen_notes, status, created_at, updated_at)
  VALUES (g_super, c_pack, 'Canned chickpeas and lentils', 'Dented cans, contents fine.', 100, 100, 'packs',
      now() + interval '72 hours', 'Boyra Bazar, Khulna', 22.8300, 89.5600, now() + interval '3 hours', now() + interval '48 hours',
      'Store in a cool, dry place', 'None', 'AVAILABLE', now() - interval '1 hour', now() - interval '1 hour')
  RETURNING id INTO d10;

  -- ---------------------------------------------------------------- requests, pickups, notifications
  -- D1: Hope accepted 10 portions, volunteer Mitu has already collected them (PICKED_UP)
  INSERT INTO donation_requests (donation_id, recipient_id, quantity_requested, status, note, created_at, updated_at)
  VALUES (d1, r_hope, 10, 'ACCEPTED', 'For tonight''s community dinner', now() - interval '90 minutes', now() - interval '60 minutes') RETURNING id INTO q;
  INSERT INTO pickup_tasks (request_id, volunteer_id, status, collected_at, created_at, updated_at)
  VALUES (q, v_mitu, 'PICKED_UP', now() - interval '10 minutes', now() - interval '60 minutes', now() - interval '10 minutes');
  INSERT INTO notifications (user_id, type, message, read_flag, ref_type, ref_id, created_at, updated_at) VALUES
    (g_fork, 'REQUEST_SUBMITTED', 'New request received for your donation "Vegetable biryani"', true,  'REQUEST', q, now() - interval '90 minutes', now() - interval '80 minutes'),
    (r_hope, 'REQUEST_ACCEPTED',  'Your request for "Vegetable biryani" was accepted',          true,  'REQUEST', q, now() - interval '60 minutes', now() - interval '50 minutes'),
    (v_mitu, 'PICKUP_ASSIGNED',   'You are assigned to collect "Vegetable biryani"',            false, 'PICKUP',  (SELECT id FROM pickup_tasks WHERE request_id = q), now() - interval '40 minutes', now() - interval '40 minutes');
  -- D1: Karim's request was rejected
  INSERT INTO donation_requests (donation_id, recipient_id, quantity_requested, status, note, created_at, updated_at)
  VALUES (d1, r_karim, 5, 'REJECTED', NULL, now() - interval '80 minutes', now() - interval '55 minutes') RETURNING id INTO q;
  INSERT INTO notifications (user_id, type, message, read_flag, ref_type, ref_id, created_at, updated_at)
  VALUES (r_karim, 'REQUEST_REJECTED', 'Your request for "Vegetable biryani" was rejected', false, 'REQUEST', q, now() - interval '55 minutes', now() - interval '55 minutes');

  -- D2: Shelter requested, then cancelled
  INSERT INTO donation_requests (donation_id, recipient_id, quantity_requested, status, note, created_at, updated_at)
  VALUES (d2, r_shelter, 10, 'CANCELLED', 'Plans changed', now() - interval '2 hours', now() - interval '1 hour') RETURNING id INTO q;
  INSERT INTO notifications (user_id, type, message, read_flag, ref_type, ref_id, created_at, updated_at)
  VALUES (g_bakery, 'REQUEST_CANCELLED', 'A request for your donation "Assorted bread loaves" was cancelled', false, 'REQUEST', q, now() - interval '1 hour', now() - interval '1 hour');

  -- D3: Hope accepted 10 kg, pickup OPEN (volunteers can take it)
  INSERT INTO donation_requests (donation_id, recipient_id, quantity_requested, status, note, created_at, updated_at)
  VALUES (d3, r_hope, 10, 'ACCEPTED', NULL, now() - interval '3 hours', now() - interval '1 hour') RETURNING id INTO q;
  INSERT INTO pickup_tasks (request_id, status, created_at, updated_at) VALUES (q, 'OPEN', now() - interval '1 hour', now() - interval '1 hour');
  INSERT INTO notifications (user_id, type, message, read_flag, ref_type, ref_id, created_at, updated_at)
  VALUES (r_hope, 'REQUEST_ACCEPTED', 'Your request for "Mixed fresh vegetables" was accepted', false, 'REQUEST', q, now() - interval '1 hour', now() - interval '1 hour');

  -- D4: Shelter accepted all 20 portions, volunteer Anika is assigned (ASSIGNED)
  INSERT INTO donation_requests (donation_id, recipient_id, quantity_requested, status, note, created_at, updated_at)
  VALUES (d4, r_shelter, 20, 'ACCEPTED', 'Dinner for 20 residents', now() - interval '3 hours', now() - interval '2 hours') RETURNING id INTO q;
  INSERT INTO pickup_tasks (request_id, volunteer_id, status, created_at, updated_at)
  VALUES (q, v_anika, 'ASSIGNED', now() - interval '2 hours', now() - interval '30 minutes') RETURNING id INTO p;
  INSERT INTO notifications (user_id, type, message, read_flag, ref_type, ref_id, created_at, updated_at) VALUES
    (r_shelter, 'REQUEST_ACCEPTED', 'Your request for "Dal and rice" was accepted',              true,  'REQUEST', q, now() - interval '2 hours',    now() - interval '90 minutes'),
    (v_anika,   'PICKUP_ASSIGNED',  'You are assigned to collect "Dal and rice"',                false, 'PICKUP',  p, now() - interval '30 minutes', now() - interval '30 minutes'),
    (g_fork,    'PICKUP_ASSIGNED',  'A volunteer is assigned to collect "Dal and rice"',         false, 'PICKUP',  p, now() - interval '30 minutes', now() - interval '30 minutes');

  -- D5: Hope's request COMPLETED yesterday by Tanvir
  INSERT INTO donation_requests (donation_id, recipient_id, quantity_requested, status, note, created_at, updated_at)
  VALUES (d5, r_hope, 24, 'COMPLETED', 'Breakfast for the children''s programme', now() - interval '33 hours', now() - interval '22 hours') RETURNING id INTO q;
  INSERT INTO pickup_tasks (request_id, volunteer_id, status, collected_at, delivered_at, created_at, updated_at)
  VALUES (q, v_tanvir, 'DELIVERED', now() - interval '23 hours', now() - interval '22 hours', now() - interval '32 hours', now() - interval '22 hours');
  INSERT INTO notifications (user_id, type, message, read_flag, ref_type, ref_id, created_at, updated_at) VALUES
    (r_hope,   'PICKUP_DELIVERED', '"Butter croissants" has been delivered.', true, 'REQUEST', q, now() - interval '22 hours', now() - interval '21 hours'),
    (g_bakery, 'PICKUP_DELIVERED', 'Your donation "Butter croissants" was delivered. Thank you!',           true, 'REQUEST', q, now() - interval '22 hours', now() - interval '20 hours');

  -- D9: two PENDING requests for the donor to decide on
  INSERT INTO donation_requests (donation_id, recipient_id, quantity_requested, status, note, created_at, updated_at)
  VALUES (d9, r_karim, 4, 'PENDING', 'For my family', now() - interval '40 minutes', now() - interval '40 minutes') RETURNING id INTO q;
  INSERT INTO notifications (user_id, type, message, read_flag, ref_type, ref_id, created_at, updated_at)
  VALUES (g_rahim, 'REQUEST_SUBMITTED', 'New request received for your donation "Seasonal fruit baskets"', false, 'REQUEST', q, now() - interval '40 minutes', now() - interval '40 minutes');
  INSERT INTO donation_requests (donation_id, recipient_id, quantity_requested, status, note, created_at, updated_at)
  VALUES (d9, r_hope, 5, 'PENDING', NULL, now() - interval '20 minutes', now() - interval '20 minutes') RETURNING id INTO q;
  INSERT INTO notifications (user_id, type, message, read_flag, ref_type, ref_id, created_at, updated_at)
  VALUES (g_rahim, 'REQUEST_SUBMITTED', 'New request received for your donation "Seasonal fruit baskets"', false, 'REQUEST', q, now() - interval '20 minutes', now() - interval '20 minutes');

  -- D6 expired notification for the donor
  INSERT INTO notifications (user_id, type, message, read_flag, ref_type, ref_id, created_at, updated_at)
  VALUES (g_super, 'DONATION_EXPIRING', 'Your donation "Yogurt cups (best before today)" expires soon', true, 'DONATION', d6, now() - interval '3 hours', now() - interval '2 hours');

  -- ---------------------------------------------------------------- standard allergens (many-to-many)
  INSERT INTO donation_allergens (donation_id, allergen_id)
  SELECT x.donation_id, a.id
  FROM (VALUES (d1, 'Tree nuts'), (d2, 'Gluten'), (d2, 'Milk'), (d2, 'Eggs'), (d5, 'Gluten'), (d5, 'Milk'),
               (d5, 'Eggs'), (d6, 'Milk'), (d8, 'Milk'), (d10, 'Soy')) AS x(donation_id, name)
  JOIN allergens a ON a.name = x.name;

  RAISE NOTICE 'Seed data loaded: 10 users, 10 donations, 8 requests, 4 pickups, 14 notifications, 10 donation-allergen links.';
END
$$;
