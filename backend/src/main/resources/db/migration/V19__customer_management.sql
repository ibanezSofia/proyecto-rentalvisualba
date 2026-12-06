ALTER TABLE clients
    ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE;

UPDATE clients
SET phone = 'DEMO-RENTAL-101'
WHERE id = '00000000-0000-0000-0000-000000000101'
  AND phone = '0000000000';

UPDATE clients
SET phone = 'DEMO-RENTAL-102'
WHERE id = '00000000-0000-0000-0000-000000000102'
  AND phone = '0000000000';

DO $$
DECLARE
    duplicates TEXT;
BEGIN
    SELECT string_agg(value, ', ')
    INTO duplicates
    FROM (
        SELECT btrim(display_name) AS value
        FROM clients
        GROUP BY btrim(display_name)
        HAVING COUNT(*) > 1
        ORDER BY value
        LIMIT 20
    ) duplicate_display_names;
    IF duplicates IS NOT NULL THEN
        RAISE EXCEPTION 'Resolve duplicate customer display names before migration V17: %', duplicates;
    END IF;

    SELECT string_agg(value, ', ')
    INTO duplicates
    FROM (
        SELECT lower(btrim(email)) AS value
        FROM clients
        GROUP BY lower(btrim(email))
        HAVING COUNT(*) > 1
        ORDER BY value
        LIMIT 20
    ) duplicate_emails;
    IF duplicates IS NOT NULL THEN
        RAISE EXCEPTION 'Resolve duplicate customer emails before migration V17: %', duplicates;
    END IF;

    SELECT string_agg(value, ', ')
    INTO duplicates
    FROM (
        SELECT btrim(phone) AS value
        FROM clients
        GROUP BY btrim(phone)
        HAVING COUNT(*) > 1
        ORDER BY value
        LIMIT 20
    ) duplicate_phones;
    IF duplicates IS NOT NULL THEN
        RAISE EXCEPTION 'Resolve duplicate customer phone numbers before migration V17: %', duplicates;
    END IF;

    SELECT string_agg(value, ', ')
    INTO duplicates
    FROM (
        SELECT btrim(document_number) AS value
        FROM clients
        GROUP BY btrim(document_number)
        HAVING COUNT(*) > 1
        ORDER BY value
        LIMIT 20
    ) duplicate_document_numbers;
    IF duplicates IS NOT NULL THEN
        RAISE EXCEPTION 'Resolve duplicate customer document numbers before migration V17: %', duplicates;
    END IF;
END
$$;

CREATE UNIQUE INDEX uk_clients_display_name_normalized
    ON clients (btrim(display_name));

CREATE UNIQUE INDEX uk_clients_email_normalized
    ON clients (lower(btrim(email)));

CREATE UNIQUE INDEX uk_clients_phone_normalized
    ON clients (btrim(phone));

CREATE UNIQUE INDEX uk_clients_document_number_normalized
    ON clients (btrim(document_number));
