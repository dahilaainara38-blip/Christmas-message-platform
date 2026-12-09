ALTER TABLE share_asset
    DROP CHECK chk_share_asset_type;

ALTER TABLE share_asset
    ADD CONSTRAINT chk_share_asset_type
        CHECK (asset_type IN ('QR_CODE', 'SHARE_POSTER', 'OG_IMAGE'));

