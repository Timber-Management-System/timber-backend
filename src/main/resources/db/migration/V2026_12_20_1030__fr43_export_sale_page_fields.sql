-- FR-43 Export sales: what the export sales page records.
--   export_sales: the customer as typed (linked to FR-35 when the name matches), species and grade, volume, a note,
--   the dispatch note, and the targeted revision checklist (and the last one resubmitted).
--   export_documents: the uploaded file's name, type and link; one row per document type.

ALTER TABLE sales.export_sales ALTER COLUMN customer_id DROP NOT NULL;

ALTER TABLE sales.export_sales
    ADD COLUMN IF NOT EXISTS customer_name         text,
    ADD COLUMN IF NOT EXISTS species_grade         text,
    ADD COLUMN IF NOT EXISTS volume_m3             numeric(12,3),
    ADD COLUMN IF NOT EXISTS note                  text,
    ADD COLUMN IF NOT EXISTS dispatch_note         text,
    ADD COLUMN IF NOT EXISTS revision_request      jsonb,
    ADD COLUMN IF NOT EXISTS last_revision_summary jsonb;

ALTER TABLE sales.export_sales
    ADD CONSTRAINT ck_export_sales_volume   CHECK (volume_m3 IS NULL OR volume_m3 > 0),
    ADD CONSTRAINT ck_export_sales_customer CHECK (customer_id IS NOT NULL OR customer_name IS NOT NULL);

ALTER TABLE sales.export_documents
    ADD COLUMN IF NOT EXISTS file_name text,
    ADD COLUMN IF NOT EXISTS mime_type text,
    ADD COLUMN IF NOT EXISTS file_url  text;

CREATE UNIQUE INDEX IF NOT EXISTS uq_export_documents_sale_type ON sales.export_documents (export_sale_id, doc_type);
