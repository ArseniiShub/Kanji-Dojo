PRAGMA user_version = 62;
CREATE TABLE character_stroke(
    character       TEXT NOT NULL,
    stroke_number   INTEGER  NOT NULL,
    stroke_path     TEXT NOT NULL,
    PRIMARY KEY (character, stroke_number)
);

CREATE TABLE kanji_classification(
    kanji    TEXT NOT NULL,
    class    TEXT NOT NULL,
    PRIMARY KEY (kanji, class)
);

CREATE TABLE kanji_data(
    kanji TEXT NOT NULL PRIMARY KEY,
    frequency  INTEGER,
    variantFamily TEXT
);

CREATE TABLE kanji_meaning(
    kanji    TEXT NOT NULL,
    meaning  TEXT NOT NULL,
    priority INTEGER NOT NULL,
    PRIMARY KEY (kanji, meaning, priority)
);

CREATE TABLE kanji_radical(
    kanji         TEXT NOT NULL,
    radical       TEXT NOT NULL,
    start_stroke  INTEGER NOT NULL,
    strokes_count INTEGER NOT NULL,
    PRIMARY KEY (kanji, radical, start_stroke)
);

CREATE TABLE kanji_reading(
    kanji        TEXT NOT NULL,
    reading_type TEXT NOT NULL,
    reading      TEXT NOT NULL,
    PRIMARY KEY (kanji, reading_type, reading)
);

CREATE TABLE letter_vocab_example(
    letter      TEXT NOT NULL,
    vocab_id    INTEGER NOT NULL,
    kanji       TEXT,
    kana        TEXT NOT NULL,
    PRIMARY KEY (letter, vocab_id, kanji, kana)
);

CREATE TABLE radical(
    radical      TEXT NOT NULL,
    strokesCount INTEGER  NOT NULL,
    PRIMARY KEY (radical, strokesCount)
);

CREATE TABLE sense_note (
    sense_id INTEGER PRIMARY KEY,
    description TEXT NOT NULL,
    example TEXT,
    FOREIGN KEY (sense_id) REFERENCES vocab_sense(id) ON DELETE CASCADE
);

CREATE TABLE sentence(
    tatoeba_id INTEGER PRIMARY KEY NOT NULL,
    sentence TEXT NOT NULL,
    translation TEXT NOT NULL,
    score REAL NOT NULL,
    furigana TEXT NOT NULL
);

CREATE TABLE similar_sense (
    a_sense_id INTEGER NOT NULL,
    b_sense_id INTEGER NOT NULL,
    PRIMARY KEY (a_sense_id, b_sense_id),
    FOREIGN KEY (a_sense_id) REFERENCES vocab_sense(id) ON DELETE CASCADE,
    FOREIGN KEY (b_sense_id) REFERENCES vocab_sense(id) ON DELETE CASCADE
);

CREATE TABLE vocab_deck_card(
    jmdict_seq INTEGER NOT NULL,
    kanji TEXT,
    kana TEXT NOT NULL,
    definition TEXT,
    priority INTEGER,
    deck TEXT NOT NULL,
    PRIMARY KEY (jmdict_seq, kanji, kana, deck)
);

CREATE TABLE vocab_entity(
    name TEXT NOT NULL,
    explanation TEXT NOT NULL,
    PRIMARY KEY(name, explanation)
);

CREATE TABLE vocab_entry (
    id INTEGER UNIQUE PRIMARY KEY
);

CREATE TABLE vocab_furigana(
    text TEXT NOT NULL,
    reading TEXT NOT NULL,
    furigana TEXT NOT NULL,
    PRIMARY KEY(text, reading)
);

CREATE TABLE vocab_kana_element (
    element_id INTEGER PRIMARY KEY AUTOINCREMENT,
    entry_id INTEGER NOT NULL,
    reading TEXT NOT NULL,
    no_kanji INTEGER NOT NULL,
    priority INTEGER,
    FOREIGN KEY (entry_id) REFERENCES vocab_entry(id) ON DELETE CASCADE
);

CREATE TABLE vocab_kana_information (
    element_id INTEGER NOT NULL,
    information TEXT NOT NULL,
    PRIMARY KEY(element_id, information),
    FOREIGN KEY (element_id) REFERENCES vocab_kana_element(element_id) ON DELETE CASCADE
);

CREATE TABLE vocab_kana_priority (
    element_id INTEGER NOT NULL,
    priority TEXT NOT NULL,
    PRIMARY KEY(element_id, priority),
    FOREIGN KEY (element_id) REFERENCES vocab_kana_element(element_id) ON DELETE CASCADE
);

CREATE TABLE vocab_kana_restriction (
    element_id INTEGER NOT NULL,
    restricted_kanji TEXT NOT NULL,
    PRIMARY KEY(element_id, restricted_kanji),
    FOREIGN KEY (element_id) REFERENCES vocab_kana_element(element_id) ON DELETE CASCADE
);

CREATE TABLE vocab_kanji_element (
    element_id INTEGER PRIMARY KEY AUTOINCREMENT,
    entry_id INTEGER NOT NULL,
    reading TEXT NOT NULL,
    priority INTEGER,
    FOREIGN KEY (entry_id) REFERENCES vocab_entry(id) ON DELETE CASCADE
);

CREATE TABLE vocab_kanji_information (
    element_id INTEGER NOT NULL,
    information TEXT NOT NULL,
    PRIMARY KEY(element_id, information),
    FOREIGN KEY (element_id) REFERENCES vocab_kanji_element(element_id) ON DELETE CASCADE
);

CREATE TABLE vocab_kanji_priority (
    element_id INTEGER NOT NULL,
    priority TEXT NOT NULL,
    PRIMARY KEY(element_id, priority),
    FOREIGN KEY (element_id) REFERENCES vocab_kanji_element(element_id) ON DELETE CASCADE
);

CREATE TABLE vocab_sense (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    entry_id INTEGER NOT NULL, sense_order INTEGER NOT NULL DEFAULT 0,
    FOREIGN KEY (entry_id) REFERENCES vocab_entry(id) ON DELETE CASCADE
);

CREATE TABLE vocab_sense_antonym (
    sense_id INTEGER NOT NULL,
    antonym TEXT NOT NULL,
    PRIMARY KEY(sense_id, antonym),
    FOREIGN KEY (sense_id) REFERENCES vocab_sense(id) ON DELETE CASCADE
);

CREATE TABLE vocab_sense_cross_reference (
    sense_id INTEGER NOT NULL,
    reading TEXT NOT NULL,
    PRIMARY KEY(sense_id, reading),
    FOREIGN KEY (sense_id) REFERENCES vocab_sense(id) ON DELETE CASCADE
);

CREATE TABLE vocab_sense_dialect (
    sense_id INTEGER NOT NULL,
    dialect TEXT NOT NULL,
    PRIMARY KEY(sense_id, dialect),
    FOREIGN KEY (sense_id) REFERENCES vocab_sense(id) ON DELETE CASCADE
);

CREATE TABLE vocab_sense_field (
    sense_id INTEGER NOT NULL,
    field_name TEXT NOT NULL,
    PRIMARY KEY(sense_id, field_name),
    FOREIGN KEY (sense_id) REFERENCES vocab_sense(id) ON DELETE CASCADE
);

CREATE TABLE vocab_sense_gloss (
    sense_id INTEGER NOT NULL,
    gloss_text TEXT NOT NULL,
    language TEXT DEFAULT 'eng',
    type TEXT DEFAULT NULL,
    PRIMARY KEY(sense_id, gloss_text),
    FOREIGN KEY (sense_id) REFERENCES vocab_sense(id) ON DELETE CASCADE
);

CREATE TABLE vocab_sense_information (
    sense_id INTEGER NOT NULL,
    information TEXT NOT NULL,
    PRIMARY KEY(sense_id, information),
    FOREIGN KEY (sense_id) REFERENCES vocab_sense(id) ON DELETE CASCADE
);

CREATE TABLE vocab_sense_kana_restriction (
    sense_id INTEGER NOT NULL,
    reading TEXT NOT NULL,
    PRIMARY KEY(sense_id, reading),
    FOREIGN KEY (sense_id) REFERENCES vocab_sense(id) ON DELETE CASCADE
);

CREATE TABLE vocab_sense_kanji_restriction (
    sense_id INTEGER NOT NULL,
    reading TEXT NOT NULL,
    PRIMARY KEY(sense_id, reading),
    FOREIGN KEY (sense_id) REFERENCES vocab_sense(id) ON DELETE CASCADE
);

CREATE TABLE vocab_sense_miscellaneous (
    sense_id INTEGER NOT NULL,
    miscellaneous_info TEXT NOT NULL,
    PRIMARY KEY(sense_id, miscellaneous_info),
    FOREIGN KEY (sense_id) REFERENCES vocab_sense(id) ON DELETE CASCADE
);

CREATE TABLE vocab_sense_part_of_speech (
    sense_id INTEGER NOT NULL,
    part_of_speech TEXT NOT NULL,
    PRIMARY KEY(sense_id, part_of_speech),
    FOREIGN KEY (sense_id) REFERENCES vocab_sense(id) ON DELETE CASCADE
);

CREATE TABLE vocab_word_example(
            entry_id INTEGER NOT NULL,
            rank INTEGER NOT NULL,
            tatoeba_id INTEGER NOT NULL,
            PRIMARY KEY (entry_id, rank)
        );

