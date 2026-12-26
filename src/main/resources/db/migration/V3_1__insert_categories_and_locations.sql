INSERT INTO categories (name, description)
VALUES
    (
        'Elektronik',
        'Telefon, tablet, bilgisayar ve elektronik cihazlar'
    ),
    (
        'Kimlik ve Kartlar',
        'Öğrenci kartı, kimlik ve diğer kartlar'
    ),
    (
        'Anahtar',
        'Ev, araç ve diğer anahtarlar'
    ),
    (
        'Cüzdan',
        'Cüzdan ve kartlıklar'
    ),
    (
        'Çanta',
        'Sırt çantası, el çantası ve diğer çantalar'
    ),
    (
        'Kitap ve Defter',
        'Ders kitapları, defterler ve basılı kaynaklar'
    ),
    (
        'Giyim',
        'Mont, ceket, atkı ve diğer giysiler'
    ),
    (
        'Takı ve Aksesuar',
        'Saat, yüzük, kolye ve diğer aksesuarlar'
    ),
    (
        'Kırtasiye',
        'Kalem, silgi, kalemlik ve kırtasiye ürünleri'
    ),
    (
        'Diğer',
        'Diğer kategorilere girmeyen eşyalar'
    )
ON CONFLICT (name) DO NOTHING;

INSERT INTO locations (name, description)
VALUES
    (
        'Merkezi Kütüphane',
        'Kütüphane binası ve çalışma alanları'
    ),
    (
        'Mühendislik Fakültesi',
        'Mühendislik Fakültesi binası ve çevresi'
    ),
    (
        'Eğitim Fakültesi',
        'Eğitim Fakültesi binası ve çevresi'
    ),
    (
        'Fen Edebiyat Fakültesi',
        'Fen Edebiyat Fakültesi binası ve çevresi'
    ),
    (
        'Merkezi Yemekhane',
        'Yemekhane ve yemek alanları'
    ),
    (
        'Öğrenci Merkezi',
        'Öğrenci merkezi ve sosyal alanlar'
    ),
    (
        'Spor Salonu',
        'Spor salonu ve spor alanları'
    ),
    (
        'Kampüs Girişi',
        'Kampüs giriş ve çıkış noktaları'
    ),
    (
        'Otobüs Durakları',
        'Kampüs içerisindeki otobüs durakları'
    ),
    (
        'Otopark',
        'Kampüs içerisindeki araç park alanları'
    ),
    (
        'Diğer',
        'Listede bulunmayan diğer kampüs konumları'
    )
ON CONFLICT (name) DO NOTHING;