--liquibase formatted sql
--changeset gameselector:005-history-deletion-guard splitStatements:false

CREATE FUNCTION guard_history_deletion() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'Selection history cannot be deleted' USING ERRCODE = '23514';
END;
$$;

CREATE TRIGGER prevent_result_deletion BEFORE DELETE ON selection_results
    FOR EACH ROW EXECUTE FUNCTION guard_history_deletion();
CREATE TRIGGER prevent_result_item_deletion BEFORE DELETE ON result_items
    FOR EACH ROW EXECUTE FUNCTION guard_history_deletion();
