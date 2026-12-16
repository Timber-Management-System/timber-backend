-- FR-11 Tree survey: notes and the photo of each surveyed tree, and range checks on the measurements.

ALTER TABLE site.trees
    ADD COLUMN notes         text,
    ADD COLUMN photo_name    text,
    ADD COLUMN photo_file_id bigint REFERENCES admin.files (id),
    ADD CONSTRAINT ck_trees_girth CHECK (girth_cm IS NULL OR girth_cm > 0),
    ADD CONSTRAINT ck_trees_height CHECK (height_m IS NULL OR height_m > 0),
    ADD CONSTRAINT ck_trees_volume CHECK (est_volume_m3 IS NULL OR est_volume_m3 >= 0),
    ADD CONSTRAINT ck_trees_latitude CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),
    ADD CONSTRAINT ck_trees_longitude CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180);

CREATE INDEX ix_trees_status ON site.trees (status);
CREATE INDEX ix_trees_surveyed_by ON site.trees (surveyed_by);
