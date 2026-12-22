USE atelier;
SET @genre_ddl = IF(
    EXISTS (SELECT 1 FROM information_schema.columns
            WHERE table_schema = DATABASE() AND table_name = 'general_post' AND column_name = 'genre'),
    'DO 0', 'ALTER TABLE general_post ADD COLUMN genre VARCHAR(100) NULL'
);
PREPARE genre_statement FROM @genre_ddl;
EXECUTE genre_statement;
DEALLOCATE PREPARE genre_statement;
