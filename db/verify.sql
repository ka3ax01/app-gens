\set ON_ERROR_STOP on
DO $guard$
BEGIN
    IF current_database() <> 'postgres' OR current_user <> 'postgres'
       OR NOT EXISTS (
           SELECT FROM stand_private.marker WHERE stand = 'app-gens-test-migrations'
       )
    THEN
        RAISE EXCEPTION 'Only the isolated app-gens test cluster can be reset';
    END IF;
END;
$guard$;
