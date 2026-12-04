-- Banking Transaction Processing System
-- Database permissions and environment isolation
--
-- Prerequisites:
-- 1. Create banking_db, banking_test_db and banking_benchmark_db.
-- 2. Create banking_user, banking_test_user and
--    banking_benchmark_user.
-- 3. Execute schema.sql in each database.
--
-- Execute this script as postgres in each database separately.
-- Never store database passwords in this file.

BEGIN;

DO $$
BEGIN

    IF current_database() = 'banking_db' THEN

        -- Development database permissions

        REVOKE CONNECT ON DATABASE banking_db FROM PUBLIC;

        GRANT CONNECT ON DATABASE banking_db TO banking_user;

        GRANT USAGE ON SCHEMA public TO banking_user;

        GRANT SELECT ON TABLE public.customers
        TO banking_user;

        GRANT SELECT, UPDATE ON TABLE public.accounts
        TO banking_user;

        GRANT SELECT, INSERT, UPDATE ON TABLE public.transactions
        TO banking_user;

        GRANT SELECT, INSERT ON TABLE
            public.transaction_audit,
            public.failed_transactions
        TO banking_user;

        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public
        TO banking_user;

        RAISE NOTICE 'Development database permissions configured.';

    ELSIF current_database() = 'banking_test_db' THEN

        -- Test database permissions

        REVOKE CONNECT ON DATABASE banking_test_db FROM PUBLIC;

        GRANT CONNECT ON DATABASE banking_test_db
        TO banking_test_user;

        GRANT USAGE ON SCHEMA public TO banking_test_user;

        GRANT SELECT, INSERT, UPDATE, DELETE
        ON ALL TABLES IN SCHEMA public
        TO banking_test_user;

        GRANT USAGE, SELECT
        ON ALL SEQUENCES IN SCHEMA public
        TO banking_test_user;

        RAISE NOTICE 'Test database permissions configured.';

    ELSIF current_database() = 'banking_benchmark_db' THEN

        -- Benchmark database permissions
        -- TRUNCATE allows fast reset of benchmark data between runs.

        REVOKE CONNECT ON DATABASE banking_benchmark_db FROM PUBLIC;

        GRANT CONNECT ON DATABASE banking_benchmark_db
        TO banking_benchmark_user;

        GRANT USAGE ON SCHEMA public TO banking_benchmark_user;

        GRANT SELECT, INSERT, UPDATE, DELETE, TRUNCATE
        ON ALL TABLES IN SCHEMA public
        TO banking_benchmark_user;

        GRANT USAGE, SELECT
        ON ALL SEQUENCES IN SCHEMA public
        TO banking_benchmark_user;

        RAISE NOTICE 'Benchmark database permissions configured.';

    ELSE

        RAISE EXCEPTION 'Invalid database: %', current_database();

    END IF;

END;
$$;

COMMIT;