INSERT INTO festival (id, code, name, description, enabled)
VALUES (
    '01JZZZZZZZZZZZZZZZZZZZZZ00',
    'CHRISTMAS',
    '圣诞节',
    '以冬夜森林和圣诞树为核心的祝福留言体验',
    1
);

INSERT INTO theme_template (
    id,
    festival_id,
    template_key,
    template_version,
    display_name,
    renderer_key,
    config_schema_version,
    capabilities,
    default_config,
    status,
    published_at
)
VALUES (
    '01JZZZZZZZZZZZZZZZZZZZZZ01',
    '01JZZZZZZZZZZZZZZZZZZZZZ00',
    'christmas-tree',
    1,
    '冬夜森林',
    'christmas-tree-v1',
    1,
    JSON_OBJECT(
        'backgrounds', JSON_ARRAY('snow-night', 'forest-dawn'),
        'palettes', JSON_ARRAY('winter-wonderland', 'champagne-gold', 'snow-silver'),
        'toppers', JSON_ARRAY('star', 'snowflake', 'ribbon'),
        'decorationKinds', JSON_ARRAY('bauble', 'bell', 'gift', 'letter')
    ),
    JSON_OBJECT(
        'schemaVersion', 1,
        'templateKey', 'christmas-tree',
        'templateVersion', 1,
        'palette', 'winter-wonderland',
        'background', 'snow-night',
        'topper', 'star',
        'decorationKinds', JSON_ARRAY('bauble', 'bell', 'gift', 'letter'),
        'copy', JSON_OBJECT('eyebrow', 'MERRY CHRISTMAS')
    ),
    'PUBLISHED',
    CURRENT_TIMESTAMP(6)
);
