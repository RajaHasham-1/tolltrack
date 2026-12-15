-- Optional development data: categories and sample rates only; no user credentials.
USE tolltrack;
INSERT INTO vehicle_categories (name) VALUES ('Car'), ('Motorcycle'), ('Bus'), ('Truck')
  ON DUPLICATE KEY UPDATE name = VALUES(name);
INSERT INTO toll_rates (category_id, amount)
SELECT category_id, CASE name WHEN 'Car' THEN 100.00 WHEN 'Motorcycle' THEN 50.00 WHEN 'Bus' THEN 250.00 WHEN 'Truck' THEN 300.00 END
FROM vehicle_categories WHERE name IN ('Car','Motorcycle','Bus','Truck')
ON DUPLICATE KEY UPDATE amount = VALUES(amount);
