-- Kanji Dojo similarity curation data — source for the "Similar meanings" section.
--
-- Sense-level model (rules: curation/SIMILAR_WORDS_RULES.md):
--   similar_sense — undirected edges between two similar senses; the
--     endpoints must belong to DIFFERENT entries (same-entry spellings are
--     separated by vocab_sense_kanji_restriction, not by similarity).
--   sense_note    — one curated note per sense: description + helper example.
--
-- This file is the curation source. Its tables are merged into the dictionary
-- asset (kanji-dojo-data-base-vN.sql) at build time; the app reads them from
-- the asset, never from this file. Converted from the v59 snapshot's
-- denormalized member rows: unique sense-pair edges + per-sense notes, each
-- sense's example taken from the group it heads.
--
-- Apply to a dictionary asset with: sqlite3 ASSET < this_file


DROP TABLE IF EXISTS similar_sense;
DROP TABLE IF EXISTS sense_note;

CREATE TABLE similar_sense (
    a_sense_id INTEGER NOT NULL,
    b_sense_id INTEGER NOT NULL,
    PRIMARY KEY (a_sense_id, b_sense_id),
    FOREIGN KEY (a_sense_id) REFERENCES vocab_sense(id) ON DELETE CASCADE,
    FOREIGN KEY (b_sense_id) REFERENCES vocab_sense(id) ON DELETE CASCADE
);

CREATE TABLE sense_note (
    sense_id INTEGER PRIMARY KEY,
    description TEXT NOT NULL,
    example TEXT,
    FOREIGN KEY (sense_id) REFERENCES vocab_sense(id) ON DELETE CASCADE
);

INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (279, 15735);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (8652, 11846);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (8652, 11874);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (8652, 21715);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (9065, 10979);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (9065, 11030);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (9065, 17923);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (10979, 11030);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (10979, 17923);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (11030, 17923);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (11118, 11123);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (11728, 37727);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (11846, 11874);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (11846, 21715);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (11874, 21715);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (17210, 22584);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (20892, 34267);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (20892, 42161);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (29407, 37422);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (32921, 32926);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (34267, 42161);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (34269, 34284);
INSERT INTO similar_sense (a_sense_id, b_sense_id) VALUES (37721, 37731);

INSERT INTO sense_note (sense_id, description, example) VALUES (279, 'Demanding or harsh — of work, conditions or a person, pushing beyond what is comfortable.', 'きつい仕事, きつい練習');
INSERT INTO sense_note (sense_id, description, example) VALUES (7757, 'Stubborn and headstrong — refusing to listen, often in a wayward way.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (7836, 'To be different or unlike — two things are not the same.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (8652, 'The image something leaves in the mind — the effect it has on a person who sees or experiences it.', '良い印象を与える, 強い印象を残す');
INSERT INTO sense_note (sense_id, description, example) VALUES (9065, 'To hold or perform a ceremony — literary, and tied to religious or memorial rites.', '儀式を営む, 法要を営む');
INSERT INTO sense_note (sense_id, description, example) VALUES (9248, 'A noun for postponement — the standard word for moving an event to a later date, not a plain verb.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (9252, 'A noun for lengthening or prolongation — of extending a deadline, a line, a stay; not a plain verb.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (10858, 'To rectify or reform something that has become improper — habits, schedules, behavior.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (10979, 'To hold an event or gathering — to stage it for people to attend.', '会議を開く, パーティーを開く');
INSERT INTO sense_note (sense_id, description, example) VALUES (11030, 'A formal noun for holding a conference, exhibition, or large event, and not a plain verb.', '会議を開催する, オリンピックを開催する');
INSERT INTO sense_note (sense_id, description, example) VALUES (11118, 'The physical exterior — the outside look of a building, a product, or a place.', '建物の外観, 外観を損なう');
INSERT INTO sense_note (sense_id, description, example) VALUES (11123, 'The outward appearance set against the inner nature — looks versus substance.', '外見が威圧的, 外見だけではない');
INSERT INTO sense_note (sense_id, description, example) VALUES (11728, 'The coldness of weather, air, or a place — a cold day, a cold room.', '寒い日, 寒い部屋');
INSERT INTO sense_note (sense_id, description, example) VALUES (11846, 'The feeling or sense a person gets from something — the subjective side of an experience.', '良い感じ, 不吉な感じ');
INSERT INTO sense_note (sense_id, description, example) VALUES (11874, 'The thoughts and feelings that arise after experiencing something — the reaction a person states or writes down.', '感想を述べる, 感想を書く');
INSERT INTO sense_note (sense_id, description, example) VALUES (12307, 'Stubborn — refusing to change an opinion or attitude.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (12310, 'Stubborn of a person or character — clinging to one opinion or way.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (14500, 'To defer or reschedule — of pushing a date or a decision back, to be handled again later.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (15286, 'Hard or solid as a material — stone or metal.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (15290, 'Obstinate or stubborn of a person or attitude.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (15730, 'Strict or severe — the demanding side of hard and tough.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (15735, 'Strict or rigorous — of standards, discipline or review, with no room for laxity.', '厳格な審査, 厳格な基準');
INSERT INTO sense_note (sense_id, description, example) VALUES (16803, 'Spreading outward over a wide area until common — of news, a name, or a custom gaining ground.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (17210, 'A rise in degree or intensity — of expectations, popularity, or prices — not physical movement.', '期待が高まる, 人気が高まる');
INSERT INTO sense_note (sense_id, description, example) VALUES (17923, 'To give or hold a party, dinner, or event — hosted for guests.', '宴を催す, パーティーを催す');
INSERT INTO sense_note (sense_id, description, example) VALUES (19215, 'Stops or turns off a thing — a car, an engine, a sound — not a person.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (19218, 'Stops people, not things.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (19222, 'Stops or quits an activity — smoking, drinking, a habit — not a thing.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (19463, 'The circumstances and background that explain a situation — the reasons behind it.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (19814, 'Quits a job or post, not an activity.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (20892, 'To correct errors — in documents, code, or data.', '論文を修正する, データを修正する');
INSERT INTO sense_note (sense_id, description, example) VALUES (21715, 'Humble register — one''s own impressions, offered modestly, as when asking a superior for theirs.', '所感を申し上げる, 所感を伺う');
INSERT INTO sense_note (sense_id, description, example) VALUES (22459, 'Something that goes up — a temperature, a score, a state. Also to improve, to be finished, or to win a game.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (22534, 'Active climbing or going up — of stairs, a mountain, a ladder. The broadest of these: climbing, rising, and going up all fit.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (22584, 'A noun for rising or ascent, and not a plain verb.', '気温の上昇, 株価の上昇');
INSERT INTO sense_note (sense_id, description, example) VALUES (22773, 'The state of affairs on a large scale — political, economic, or social.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (22797, 'The situation or state of affairs around a thing — the concrete circumstances at hand.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (22798, 'The condition or state of a thing itself.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (22925, 'Holds an advance or spread at bay — an infection, losses, an attack.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (24179, 'To become or turn into a new state, role, or identity — often with に.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (29407, 'News or a rumour travelling from person to person until it becomes known — information moving on its own, mouth to mouth.', '噂は村に広まった, 話は人から人へ伝わった');
INSERT INTO sense_note (sense_id, description, example) VALUES (32835, 'A noun for the normal or accepted level something should meet, not a plain verb.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (32921, 'A noun or suru-verb for the judgment of how good or valuable something is — a rating or appraisal that may be high or low.', '新作を評価する, 評価の高い作品');
INSERT INTO sense_note (sense_id, description, example) VALUES (32926, 'A noun for the view many people hold about someone or something — a reputation, good or bad, spread by public talk; never a private opinion.', '評判のよい店, 評判が高い歌手');
INSERT INTO sense_note (sense_id, description, example) VALUES (34267, 'To change or make something different — the thing itself becomes different. The plain, everyday verb for change.', '生活を変える, 環境を変える');
INSERT INTO sense_note (sense_id, description, example) VALUES (34269, 'To be transformed — literary and formal.', '様相が変わじる, 容姿が変わじる');
INSERT INTO sense_note (sense_id, description, example) VALUES (34279, 'To change — the thing itself becomes different. The everyday intransitive verb for change.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (34284, 'A noun for change or transformation — of seasons, appearance, or the world.', '時代の変化, 環境の変化');
INSERT INTO sense_note (sense_id, description, example) VALUES (34294, 'A formal noun for change — of plans, schedules, or rules, and not a plain verb.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (36497, 'The way things actually stand or look — often with pity or criticism.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (36776, 'The way things look or appear — signs of what is happening.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (36777, 'The visible look or behavior — the surface that hints at the state behind it.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (37422, 'A noun or suru-verb for information becoming dispersed among many people — of rumour, belief, or a story in circulation; formal.', '噂が流布した, 騒ぎが流布している');
INSERT INTO sense_note (sense_id, description, example) VALUES (37538, 'A pleasant, refreshing coolness — relief from heat, like a breeze or the shade.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (37721, 'Growing cold from room temperature or body warmth — a room, hands, food left out.', '冷えた手, 冷えた部屋');
INSERT INTO sense_note (sense_id, description, example) VALUES (37727, 'The coldness of things you touch — water, hands, a surface — and of a person or manner.', '冷たい水, 冷たい手');
INSERT INTO sense_note (sense_id, description, example) VALUES (37729, 'Cooling something that was hot down to room temperature — letting tea or food cool.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (37731, 'Cooling down from a hot state — tea, a fever, or enthusiasm losing heat.', 'お茶が冷める, 熱が冷める');
INSERT INTO sense_note (sense_id, description, example) VALUES (37737, 'Actively cooling something from room temperature — chilling a drink, icing a swelling, calming a heated head.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (40340, 'A light chill you feel on bare skin — cool enough to notice, but not yet cold.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (40916, 'To carry out or perform a task or activity — the plain, everyday verb for doing something organized.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (41047, 'To replace or exchange one thing for another.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (41105, 'Harsh or severe — of conditions, labor or tests beyond what is bearable.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (41177, 'To be replaced or to take the place of.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (41231, 'A noun for the reference point something is judged or measured against, not a plain verb.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (41861, 'The overall bearing — the way a person, a building, or a scene presents itself as a whole.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (42161, 'To put right — to repair or correct something broken or wrong.', '時計を直す, 癖を直す');
INSERT INTO sense_note (sense_id, description, example) VALUES (42271, 'To make something longer or stretched — of physical extension and of extending in time.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (42276, 'To move an event or a deadline to a later time — of meetings, decisions, deadlines.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (42277, 'To make something last longer — of stays, meetings, life; extending the duration.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (42471, 'Detains or restrains someone physically.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (42789, 'How something seems at first sight — the apparent side, often set against how it really is.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (43561, 'The purely visual look — what the eyes take in, saying nothing about the inside.', NULL);
INSERT INTO sense_note (sense_id, description, example) VALUES (49618, 'To change gradually with time — of the seasons, the times, or the scene.', NULL);
