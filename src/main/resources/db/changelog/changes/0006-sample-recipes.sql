--liquibase formatted sql

--changeset recipes-api:0006-sample-recipes context:demo
--comment: Sample Recipes for trying the API locally. Loaded only where the demo context is on: the local profile, the compose app, and the integration test that checks the sample data.
-- Each id comes from nextval(), so the ids Hibernate allocates from the same sequence later can't clash.
-- A sample whose name is already taken is skipped (ON CONFLICT DO NOTHING), and so are its Ingredients,
-- which are looked up by the sample's public id; sample data must never stop the application starting.
-- The fixed public ids are deliberately predictable, for demo data only; real Recipes get random ones.

INSERT INTO recipe (id, public_id, name, vegetarian, servings, instructions, created_at, updated_at, version)
VALUES (nextval('recipe_id_seq'), '8f1c2a10-0001-4c6e-9a01-000000000001', 'Potato leek soup', true, 4, 'Sweat the leek in butter, add the potatoes and stock, simmer on the hob for 20 minutes and blend.', now(), now(), 0)
ON CONFLICT DO NOTHING;
INSERT INTO ingredient (recipe_id, position, name, quantity)
SELECT r.id, v.position, v.name, v.quantity FROM recipe r, (VALUES (0, 'potatoes', '500 g'), (1, 'leek', '2'), (2, 'vegetable stock', '1 l'), (3, 'butter', '30 g')) AS v(position, name, quantity)
WHERE r.public_id = '8f1c2a10-0001-4c6e-9a01-000000000001';

INSERT INTO recipe (id, public_id, name, vegetarian, servings, instructions, created_at, updated_at, version)
VALUES (nextval('recipe_id_seq'), '8f1c2a10-0002-4c6e-9a01-000000000002', 'Cottage pie', false, 4, 'Brown the mince with the onion and carrots, top with mashed potatoes and bake in the oven at 200C for 25 minutes.', now(), now(), 0)
ON CONFLICT DO NOTHING;
INSERT INTO ingredient (recipe_id, position, name, quantity)
SELECT r.id, v.position, v.name, v.quantity FROM recipe r, (VALUES (0, 'beef mince', '500 g'), (1, 'potatoes', '800 g'), (2, 'onion', '1'), (3, 'carrots', '2')) AS v(position, name, quantity)
WHERE r.public_id = '8f1c2a10-0002-4c6e-9a01-000000000002';

INSERT INTO recipe (id, public_id, name, vegetarian, servings, instructions, created_at, updated_at, version)
VALUES (nextval('recipe_id_seq'), '8f1c2a10-0003-4c6e-9a01-000000000003', 'Salmon traybake', false, 2, 'Toss the new potatoes and asparagus in oil, add the salmon and roast in a hot oven for 15 minutes.', now(), now(), 0)
ON CONFLICT DO NOTHING;
INSERT INTO ingredient (recipe_id, position, name, quantity)
SELECT r.id, v.position, v.name, v.quantity FROM recipe r, (VALUES (0, 'salmon fillets', '2'), (1, 'new potatoes', '300 g'), (2, 'asparagus', '1 bunch'), (3, 'lemon', '1')) AS v(position, name, quantity)
WHERE r.public_id = '8f1c2a10-0003-4c6e-9a01-000000000003';

INSERT INTO recipe (id, public_id, name, vegetarian, servings, instructions, created_at, updated_at, version)
VALUES (nextval('recipe_id_seq'), '8f1c2a10-0004-4c6e-9a01-000000000004', 'Roasted vegetable lasagne', true, 6, 'Roast the vegetables, layer with sheets, passata and mozzarella, then bake in the oven for 40 minutes.', now(), now(), 0)
ON CONFLICT DO NOTHING;
INSERT INTO ingredient (recipe_id, position, name, quantity)
SELECT r.id, v.position, v.name, v.quantity FROM recipe r, (VALUES (0, 'courgette', '2'), (1, 'red pepper', '2'), (2, 'lasagne sheets', '12'), (3, 'tomato passata', '500 g'), (4, 'mozzarella', '250 g')) AS v(position, name, quantity)
WHERE r.public_id = '8f1c2a10-0004-4c6e-9a01-000000000004';

INSERT INTO recipe (id, public_id, name, vegetarian, servings, instructions, created_at, updated_at, version)
VALUES (nextval('recipe_id_seq'), '8f1c2a10-0005-4c6e-9a01-000000000005', 'Patatas bravas', true, 2, 'Fry the potatoes until crisp and serve with a garlic and smoked paprika tomato sauce.', now(), now(), 0)
ON CONFLICT DO NOTHING;
INSERT INTO ingredient (recipe_id, position, name, quantity)
SELECT r.id, v.position, v.name, v.quantity FROM recipe r, (VALUES (0, 'potatoes', '400 g'), (1, 'tomatoes', '400 g'), (2, 'smoked paprika', '1 tsp'), (3, 'garlic', '2 cloves')) AS v(position, name, quantity)
WHERE r.public_id = '8f1c2a10-0005-4c6e-9a01-000000000005';

INSERT INTO recipe (id, public_id, name, vegetarian, servings, instructions, created_at, updated_at, version)
VALUES (nextval('recipe_id_seq'), '8f1c2a10-0006-4c6e-9a01-000000000006', 'Greek salad', true, 2, 'Chop the tomatoes and cucumber, add the olives and feta, and dress with olive oil.', now(), now(), 0)
ON CONFLICT DO NOTHING;
INSERT INTO ingredient (recipe_id, position, name, quantity)
SELECT r.id, v.position, v.name, v.quantity FROM recipe r, (VALUES (0, 'tomatoes', '3'), (1, 'cucumber', '1'), (2, 'feta', '200 g'), (3, 'olives', 'a handful')) AS v(position, name, quantity)
WHERE r.public_id = '8f1c2a10-0006-4c6e-9a01-000000000006';

INSERT INTO recipe (id, public_id, name, vegetarian, servings, instructions, created_at, updated_at, version)
VALUES (nextval('recipe_id_seq'), '8f1c2a10-0007-4c6e-9a01-000000000007', 'Chicken tikka masala', false, 4, 'Marinate the chicken in yoghurt and spices, then simmer in the tomato and cream sauce for 20 minutes.', now(), now(), 0)
ON CONFLICT DO NOTHING;
INSERT INTO ingredient (recipe_id, position, name, quantity)
SELECT r.id, v.position, v.name, v.quantity FROM recipe r, (VALUES (0, 'chicken thighs', '600 g'), (1, 'yoghurt', '150 g'), (2, 'tomatoes', '400 g'), (3, 'cream', '100 ml')) AS v(position, name, quantity)
WHERE r.public_id = '8f1c2a10-0007-4c6e-9a01-000000000007';

INSERT INTO recipe (id, public_id, name, vegetarian, servings, instructions, created_at, updated_at, version)
VALUES (nextval('recipe_id_seq'), '8f1c2a10-0008-4c6e-9a01-000000000008', 'Smoked salmon and potato gratin', false, 4, 'Layer sliced potatoes with smoked salmon and cream, then bake in the oven for 45 minutes.', now(), now(), 0)
ON CONFLICT DO NOTHING;
INSERT INTO ingredient (recipe_id, position, name, quantity)
SELECT r.id, v.position, v.name, v.quantity FROM recipe r, (VALUES (0, 'smoked salmon', '200 g'), (1, 'potatoes', '700 g'), (2, 'cream', '300 ml'), (3, 'dill', NULL)) AS v(position, name, quantity)
WHERE r.public_id = '8f1c2a10-0008-4c6e-9a01-000000000008';

--rollback DELETE FROM recipe WHERE public_id IN ('8f1c2a10-0001-4c6e-9a01-000000000001', '8f1c2a10-0002-4c6e-9a01-000000000002', '8f1c2a10-0003-4c6e-9a01-000000000003', '8f1c2a10-0004-4c6e-9a01-000000000004', '8f1c2a10-0005-4c6e-9a01-000000000005', '8f1c2a10-0006-4c6e-9a01-000000000006', '8f1c2a10-0007-4c6e-9a01-000000000007', '8f1c2a10-0008-4c6e-9a01-000000000008');
