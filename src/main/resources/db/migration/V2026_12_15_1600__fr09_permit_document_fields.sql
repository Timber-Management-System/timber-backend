-- FR-09 Permit documents: upload note, the linked permit's short note, and compliance report fields.
ALTER TABLE licence.permit_documents
    ADD COLUMN IF NOT EXISTS note         text,
    ADD COLUMN IF NOT EXISTS linked_note  text,
    ADD COLUMN IF NOT EXISTS period_from  date,
    ADD COLUMN IF NOT EXISTS period_to    date,
    ADD COLUMN IF NOT EXISTS included_ids jsonb,
    ADD COLUMN IF NOT EXISTS linked_count integer;

ALTER TABLE licence.permit_documents
    ADD CONSTRAINT ck_permit_documents_period CHECK (period_from IS NULL OR period_to IS NULL OR period_to >= period_from),
    ADD CONSTRAINT ck_permit_documents_kind   CHECK (permit_kind IS NULL OR permit_kind IN ('COMPANY_LICENCE', 'FELLING_PERMIT', 'TRANSPORT_PERMIT'));

CREATE UNIQUE INDEX IF NOT EXISTS uq_permit_documents_doc_no ON licence.permit_documents (doc_no) WHERE doc_no IS NOT NULL;
CREATE INDEX IF NOT EXISTS ix_permit_documents_linked ON licence.permit_documents (category, linked_reference);
CREATE INDEX IF NOT EXISTS ix_permit_documents_uploaded_at ON licence.permit_documents (uploaded_at DESC);
