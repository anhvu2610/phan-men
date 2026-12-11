ALTER TABLE menu_items
    ADD COLUMN preparation_minutes INTEGER NOT NULL DEFAULT 10 CHECK (preparation_minutes > 0);

UPDATE menu_items
SET preparation_minutes = CASE name
    WHEN 'Pho bo' THEN 12
    WHEN 'Bun cha' THEN 15
    WHEN 'Goi cuon' THEN 8
    WHEN 'Tra sen' THEN 3
    ELSE 10
END;

INSERT INTO menu_items (name, category, description, price, available, preparation_minutes) VALUES
    ('Bun bo Hue', 'Mon chinh', 'Bun bo voi sa, mam ruoc va rau thom', 78000, TRUE, 18),
    ('Com tam suon nuong', 'Mon chinh', 'Com tam, suon nuong, bi va trung op la', 82000, TRUE, 20),
    ('Banh mi thit nuong', 'Mon chinh', 'Banh mi gion voi thit nuong va do chua', 52000, TRUE, 12),
    ('Mi xao hai san', 'Mon chinh', 'Mi xao voi tom, muc va rau theo mua', 89000, TRUE, 17),
    ('Ca kho to', 'Mon chinh', 'Ca kho trong to dat voi tieu va hanh', 95000, TRUE, 24),
    ('Banh xeo', 'Khai vi', 'Banh xeo gion, tom thit va rau song', 68000, TRUE, 16),
    ('Cha gio', 'Khai vi', 'Cha gio chien gion, an kem rau va nuoc cham', 48000, TRUE, 10),
    ('Nom du du bo kho', 'Khai vi', 'Du du bao soi voi bo kho va rau hung', 55000, TRUE, 9),
    ('Che ba mau', 'Trang mieng', 'Che dau, thach va nuoc cot dua', 35000, TRUE, 4),
    ('Banh flan ca phe', 'Trang mieng', 'Banh flan mem dung cung ca phe den', 39000, TRUE, 5),
    ('Ca phe sua da', 'Do uong', 'Ca phe phin va sua dac, dung voi da', 32000, TRUE, 6),
    ('Nuoc mia tac', 'Do uong', 'Nuoc mia tuoi voi tac va da vien', 25000, TRUE, 3);
