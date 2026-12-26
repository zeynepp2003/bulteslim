# 05 – Veritabanı Tasarımı

## 1. Amaç

Bu belge, BulTeslim uygulamasında kullanılacak ilişkisel
veritabanının tablolarını, alanlarını, veri tiplerini,
tablo ilişkilerini ve veri bütünlüğü kısıtlamalarını
tanımlamaktadır.

Veritabanı tasarımında veri tutarlılığı, gereksiz veri
tekrarlarının önlenmesi, sorgu performansı, güvenlik
ve test edilebilirlik dikkate alınmıştır.

## 2. Veritabanı Teknolojileri

- PostgreSQL
- Spring Data JPA
- Hibernate
- Flyway
- Testcontainers

Uygulamanın geliştirme ve üretim ortamlarında PostgreSQL
kullanılacaktır.

Entegrasyon testlerinde Testcontainers aracılığıyla
izole PostgreSQL veritabanları oluşturulacaktır.

Veritabanı şema değişiklikleri Flyway migration
dosyaları üzerinden yönetilecektir.

## 3. Veritabanı Tasarım Standartları

- Tablo isimleri İngilizce ve çoğul olarak tanımlanacaktır.
- Alan isimlerinde snake_case kullanılacaktır.
- Birincil anahtarlar id olarak adlandırılacaktır.
- Birincil anahtarlarda BIGINT veri tipi kullanılacaktır.
- Kimlik değerleri otomatik olarak üretilecektir.
- Yabancı anahtar isimlerinde ilgili varlık adı ve
  _id son eki kullanılacaktır.
- Zorunlu alanlarda NOT NULL kısıtlaması uygulanacaktır.
- Benzersiz alanlarda UNIQUE kısıtlaması uygulanacaktır.
- Geçerli değer kümeleri CHECK kısıtlamalarıyla korunacaktır.
- Tarih ve saat bilgileri TIMESTAMPTZ olarak saklanacaktır.
- Yalnızca gün bilgisi gerektiren alanlarda DATE kullanılacaktır.
- Uygulama tarafından oluşturulan zaman bilgileri UTC
  standardına göre yönetilecektir.
- Kritik geçmiş kayıtlarının fiziksel olarak silinmesi
  engellenecektir.
- Tablo ilişkilerinde referans bütünlüğü korunacaktır.

## 4. Veritabanı Tabloları

### 4.1. users

Sisteme kayıtlı öğrencilerin, görevlilerin ve yöneticilerin
hesap bilgilerini saklamaktadır.

#### Alanlar

- id (BIGINT, PRIMARY KEY, IDENTITY)
- first_name (VARCHAR(50), NOT NULL)
- last_name (VARCHAR(50), NOT NULL)
- version (BIGINT, NOT NULL, DEFAULT 0)
- email (VARCHAR(150), NOT NULL, UNIQUE)
- password_hash (VARCHAR(255), NOT NULL)
- role (VARCHAR(20), NOT NULL)
- is_active (BOOLEAN, NOT NULL)
- created_at (TIMESTAMPTZ, NOT NULL)
- updated_at (TIMESTAMPTZ, NOT NULL)

#### Kullanıcı Rolleri

- STUDENT
- STAFF
- ADMIN

#### Kısıtlamalar

- E-posta adresi benzersiz olmalıdır.
- E-posta adresi boşluklardan arındırılarak küçük harfe
  dönüştürülmüş biçimde saklanmalıdır.
- Parolalar BCrypt ile özetlenmelidir.
- Varsayılan kullanıcı rolü STUDENT olmalıdır.
- Yeni kullanıcı hesapları varsayılan olarak aktif olmalıdır.
- Rol alanı yalnızca tanımlanan rol değerlerini kabul etmelidir.
- Geçmiş işlemlerle ilişkili kullanıcı hesapları fiziksel
  olarak silinmemelidir.

#### İlişkili Gereksinimler

FR-01 – FR-18

### 4.2. categories

Kayıp ve bulunan eşyaların sınıflandırılmasını sağlayan
kategori bilgilerini saklamaktadır.

#### Alanlar

- id (BIGINT, PRIMARY KEY, IDENTITY)
- name (VARCHAR(100), NOT NULL, UNIQUE)
- description (VARCHAR(255))
- is_active (BOOLEAN, NOT NULL)
- created_at (TIMESTAMPTZ, NOT NULL)

#### Başlangıç Kategorileri

- Elektronik
- Kimlik ve Kartlar
- Anahtar
- Cüzdan
- Çanta
- Kitap ve Defter
- Giyim
- Takı ve Aksesuar
- Kırtasiye
- Diğer

#### Kısıtlamalar

- Kategori adı benzersiz olmalıdır.
- Kategori adı boş bırakılamamalıdır.
- Pasif kategoriler yeni ilan oluşturma işlemlerinde
  kullanılamamalıdır.
- İlanlarla ilişkili kategoriler fiziksel olarak
  silinmemelidir.

#### İlişkili Gereksinimler

FR-21, FR-37

### 4.3. locations

Kampüs içerisinde eşyanın kaybolduğu veya bulunduğu
konum bilgilerini saklamaktadır.

#### Alanlar

- id (BIGINT, PRIMARY KEY, IDENTITY)
- name (VARCHAR(150), NOT NULL, UNIQUE)
- description (VARCHAR(255))
- is_active (BOOLEAN, NOT NULL)
- created_at (TIMESTAMPTZ, NOT NULL)

#### Örnek Konumlar

- Merkezi Kütüphane
- Mühendislik Fakültesi
- Eğitim Fakültesi
- Fen Edebiyat Fakültesi
- Merkezi Yemekhane
- Öğrenci Merkezi
- Spor Salonu
- Kampüs Girişi
- Otobüs Durakları
- Otopark
- Diğer

#### Kısıtlamalar

- Konum adı benzersiz olmalıdır.
- Konum adı boş bırakılamamalıdır.
- Pasif konumlar yeni ilanlarda kullanılamamalıdır.
- İlanlarla ilişkili konumlar fiziksel olarak
  silinmemelidir.

#### İlişkili Gereksinimler

FR-21, FR-38

### 4.4. items

Öğrenciler tarafından oluşturulan kayıp ve bulunan
eşya ilanlarını saklayan temel tablodur.

#### Alanlar

- id (BIGINT, PRIMARY KEY, IDENTITY)
- item_number (VARCHAR(30), NOT NULL, UNIQUE)
- title (VARCHAR(100), NOT NULL)
- description (TEXT, NOT NULL)
- item_type (VARCHAR(20), NOT NULL)
- status (VARCHAR(30), NOT NULL)
- category_id (BIGINT, FOREIGN KEY, NOT NULL)
- location_id (BIGINT, FOREIGN KEY, NOT NULL)
- owner_id (BIGINT, FOREIGN KEY, NOT NULL)
- event_date (DATE, NOT NULL)
- removal_reason (VARCHAR(500))
- removed_by (BIGINT, FOREIGN KEY)
- removed_at (TIMESTAMPTZ)
- created_at (TIMESTAMPTZ, NOT NULL)
- updated_at (TIMESTAMPTZ, NOT NULL)
- version (BIGINT, NOT NULL)

#### Yabancı Anahtarlar

- category_id → categories.id
- location_id → locations.id
- owner_id → users.id
- removed_by → users.id

#### İlan Türleri

- LOST
- FOUND

LOST kayıp eşya ilanlarını temsil etmektedir.

FOUND bulunan eşya ilanlarını temsil etmektedir.

#### İlan Durumları

- ACTIVE
- RECEIVED
- RESERVED
- DELIVERED
- CLOSED
- REMOVED

ACTIVE, yayında olan ilanı ifade eder.

RECEIVED, bulunan eşyanın görevli tarafından teslim
alındığını ifade eder.

RESERVED, bir teslim talebinin onaylandığını ve
fiziksel teslim işleminin beklendiğini ifade eder.

DELIVERED, eşyanın sahibine teslim edildiğini ifade eder.

CLOSED, kayıp eşya ilanının ilan sahibi tarafından
eşyanın bulunması nedeniyle kapatıldığını ifade eder.

REMOVED, ilanın yayından kaldırıldığını ifade eder.

#### Kısıtlamalar

- İlan numarası benzersiz olmalıdır.
- Başlık 5 ile 100 karakter arasında olmalıdır.
- Açıklama 10 ile 1000 karakter arasında olmalıdır.
- Olay tarihi gelecek bir tarih olamaz.
- İlan geçerli bir kategoriye bağlı olmalıdır.
- İlan geçerli bir kampüs konumuna bağlı olmalıdır.
- Her ilan bir kullanıcıya ait olmalıdır.
- Varsayılan ilan durumu ACTIVE olmalıdır.
- İlan türü ve durum değerleri CHECK kısıtlamalarıyla
  doğrulanmalıdır.
- İlan türü ile ilan durumu uyumlu olmalıdır.
- Yayından kaldırılan ilanların geçmiş kayıtları
  korunmalıdır.
- Görevli tarafından kaldırılan ilanlarda kaldırma
  gerekçesi bulunmalıdır.

version alanı eş zamanlı güncelleme işlemlerinde
optimistic locking desteği sağlamak amacıyla
kullanılacaktır.

#### İlan Numarası Formatı

İlan numaraları sistem tarafından otomatik olarak
oluşturulacaktır.

Örnek ilan numaraları aşağıda verilmiştir.

- BT-2026-000001
- BT-2026-000002
- BT-2026-000003

#### İlişkili Gereksinimler

FR-19 – FR-44, FR-64, FR-72

### 4.5. item_photos

İlanlara eklenen eşya fotoğraflarının dosya
bilgilerini saklamaktadır.

#### Alanlar

- id (BIGINT, PRIMARY KEY, IDENTITY)
- item_id (BIGINT, FOREIGN KEY, NOT NULL)
- photo_slot (INTEGER, NOT NULL)
- file_name (VARCHAR(255), NOT NULL)
- file_path (VARCHAR(500), NOT NULL, UNIQUE)
- content_type (VARCHAR(100), NOT NULL)
- file_size (BIGINT, NOT NULL)
- uploaded_at (TIMESTAMPTZ, NOT NULL)

#### Yabancı Anahtarlar

- item_id → items.id

#### Kısıtlamalar

- Her fotoğraf bir ilana bağlı olmalıdır.
- Bir ilana en fazla 3 fotoğraf eklenebilmelidir.
- Her fotoğraf en fazla 5 MB olmalıdır.
- Dosya boyutu sıfırdan büyük olmalıdır.
- Desteklenen dosya türleri JPEG, PNG ve WEBP olmalıdır.
- Dosya isimleri sistem tarafından oluşturulmalıdır.
- Dosya yolları benzersiz olmalıdır.
- Dosya içeriği yükleme sırasında doğrulanmalıdır.
- photo_slot alanı 1 ile 3 arasında olmalıdır.
- Aynı ilan için photo_slot değeri benzersiz olmalıdır.
- Fotoğraf sayısı veritabanı kısıtlamalarıyla da
  korunmalıdır.
- Dosya isimleri UUID kullanılarak oluşturulmalıdır.
- JPEG dosyaları jpg uzantısıyla saklanmalıdır.
- Dosya uzantısı ile içerik türü uyumlu olmalıdır.

Fotoğraf dosyaları kalıcı dosya depolama alanında
saklanacaktır.

Veritabanında fotoğraflara ait dosya bilgileri
ve depolama yolları tutulacaktır.

#### İlişkili Gereksinimler

FR-22, NFR-12

### 4.6. claims

Öğrencilerin bulunan eşyalara yönelik oluşturduğu
teslim taleplerini saklamaktadır.

#### Alanlar

- id (BIGINT, PRIMARY KEY, IDENTITY)
- item_id (BIGINT, FOREIGN KEY, NOT NULL)
- claimant_id (BIGINT, FOREIGN KEY, NOT NULL)
- ownership_description (TEXT, NOT NULL)
- status (VARCHAR(30), NOT NULL)
- rejection_reason (VARCHAR(500))
- reviewed_by (BIGINT, FOREIGN KEY)
- reviewed_at (TIMESTAMPTZ)
- cancelled_at (TIMESTAMPTZ)
- created_at (TIMESTAMPTZ, NOT NULL)
- updated_at (TIMESTAMPTZ, NOT NULL)
- version (BIGINT, NOT NULL)

#### Yabancı Anahtarlar

- item_id → items.id
- claimant_id → users.id
- reviewed_by → users.id

#### Teslim Talebi Durumları

- PENDING
- APPROVED
- REJECTED
- CANCELLED
- COMPLETED

PENDING, değerlendirme bekleyen talebi ifade eder.

APPROVED, görevli tarafından onaylanan talebi
ifade eder.

REJECTED, reddedilen talebi ifade eder.

CANCELLED, öğrenci tarafından iptal edilen talebi
ifade eder.

COMPLETED, fiziksel teslim işlemi tamamlanan
talebi ifade eder.

#### Kısıtlamalar

- Her teslim talebi bir ilana bağlı olmalıdır.
- Her teslim talebi bir öğrenciye ait olmalıdır.
- Sahiplik açıklaması zorunlu olmalıdır.
- Sahiplik açıklaması 20 ile 1000 karakter arasında
  olmalıdır.
- Varsayılan talep durumu PENDING olmalıdır.
- Aynı öğrenci aynı ilan için birden fazla aktif
  talep oluşturamamalıdır.
- Öğrenci kendi ilanına teslim talebi oluşturamamalıdır.
- Kayıp eşya ilanlarına teslim talebi oluşturulamamalıdır.
- Aynı eşya için birden fazla talep onaylanamamalıdır.
- Reddedilen taleplerde ret gerekçesi bulunmalıdır.
- Talep değerlendirme işlemleri kayıt altına alınmalıdır.
- Tamamlanan talepler tekrar değerlendirilememelidir.
- Sahiplik açıklamalarına erişim sınırlandırılmalıdır.

Aktif teslim talepleri PENDING ve APPROVED
durumlarını kapsamaktadır.

Mükerrer talep ve birden fazla onay oluşmasını
önlemek amacıyla PostgreSQL partial unique index
özelliğinden yararlanılacaktır.

#### İlişkili Gereksinimler

FR-45 – FR-64, FR-67, FR-73

### 4.7. item_receipts

Bulunan bir eşyanın kampüs kayıp eşya birimine
bırakılması ve görevli tarafından fiziksel olarak
teslim alınması işlemini saklamaktadır.

#### Alanlar

- id (BIGINT, PRIMARY KEY, IDENTITY)
- item_id (BIGINT, FOREIGN KEY, NOT NULL, UNIQUE)
- received_by (BIGINT, FOREIGN KEY, NOT NULL)
- received_at (TIMESTAMPTZ, NOT NULL)
- notes (VARCHAR(500))
- created_at (TIMESTAMPTZ, NOT NULL)

#### Yabancı Anahtarlar

- item_id → items.id
- received_by → users.id

#### Kısıtlamalar

- Yalnızca bulunan eşyalar için kayıt oluşturulmalıdır.
- İşlemi yalnızca görevli gerçekleştirebilmelidir.
- Aynı eşya için birden fazla teslim alma kaydı
  oluşturulamamalıdır.
- Teslim alma tarihi otomatik olarak kaydedilmelidir.
- Teslim alma işlemi sonrasında ilan durumu
  RECEIVED olarak güncellenmelidir.

#### İlişkili Gereksinimler

FR-65, FR-66, FR-67

### 4.8. deliveries

Onaylanan teslim talepleri sonucunda eşyanın
gerçek sahibine fiziksel olarak teslim edilmesine
ilişkin bilgileri saklamaktadır.

#### Alanlar

- id (BIGINT, PRIMARY KEY, IDENTITY)
- item_id (BIGINT, FOREIGN KEY, NOT NULL, UNIQUE)
- claim_id (BIGINT, FOREIGN KEY, NOT NULL, UNIQUE)
- recipient_id (BIGINT, FOREIGN KEY, NOT NULL)
- delivered_by (BIGINT, FOREIGN KEY, NOT NULL)
- delivered_at (TIMESTAMPTZ, NOT NULL)
- notes (VARCHAR(500))
- created_at (TIMESTAMPTZ, NOT NULL)

#### Yabancı Anahtarlar

- item_id → items.id
- claim_id → claims.id
- recipient_id → users.id
- delivered_by → users.id

#### Kısıtlamalar

- Her teslim işlemi onaylanmış bir talebe bağlı olmalıdır.
- Bir eşya yalnızca bir kez teslim edilebilmelidir.
- Bir teslim talebi yalnızca bir teslim kaydıyla
  ilişkilendirilebilmelidir.
- Teslim alan kullanıcı ilgili talebin sahibi olmalıdır.
- Teslim edilen eşya ilgili talepte belirtilen eşya
  olmalıdır.
- Teslim işlemini yalnızca yetkili görevli
  gerçekleştirebilmelidir.
- Görevli tarafından teslim alınmamış eşya
  öğrenciye teslim edilememelidir.
- Fiziksel teslim sonrasında ilan durumu DELIVERED
  olarak güncellenmelidir.
- Teslim talebi durumu COMPLETED olarak
  güncellenmelidir.
- Teslim geçmişi korunmalıdır.

Teslim kaydındaki eşya, talep ve öğrenci bilgilerinin
birbiriyle uyumu bileşik yabancı anahtar ve servis
katmanı kontrolleriyle korunacaktır.

#### İlişkili Gereksinimler

FR-68 – FR-77

### 4.9. audit_logs

Sistem içerisinde gerçekleştirilen kritik işlemlerin
izlenebilirliğini sağlamak amacıyla kullanılacaktır.

#### Alanlar

- id (BIGINT, PRIMARY KEY, IDENTITY)
- actor_id (BIGINT, FOREIGN KEY)
- action (VARCHAR(100), NOT NULL)
- entity_type (VARCHAR(50), NOT NULL)
- entity_id (BIGINT, NOT NULL)
- old_value (JSONB)
- new_value (JSONB)
- description (VARCHAR(500))
- created_at (TIMESTAMPTZ, NOT NULL)

#### Yabancı Anahtarlar

- actor_id → users.id

#### Kayıt Türleri

- USER_REGISTERED
- USER_ROLE_CHANGED
- USER_ACTIVATED
- USER_DEACTIVATED
- ITEM_CREATED
- ITEM_UPDATED
- ITEM_REMOVED
- ITEM_CLOSED
- ITEM_RECEIVED
- ITEM_STATUS_CHANGED
- CLAIM_CREATED
- CLAIM_APPROVED
- CLAIM_REJECTED
- CLAIM_CANCELLED
- CLAIM_COMPLETED
- DELIVERY_COMPLETED

#### Kısıtlamalar

- Kritik işlemler kayıt altına alınmalıdır.
- İşlem zamanı otomatik olarak oluşturulmalıdır.
- Kullanıcı tarafından gerçekleştirilen işlemlerde
  kullanıcı kimliği kaydedilmelidir.
- Sistem tarafından gerçekleştirilen otomatik
  işlemler ayrıca ayırt edilebilmelidir.
- Parolalar ve JWT belirteçleri kaydedilmemelidir.
- Sahiplik doğrulama açıklamaları denetim kayıtlarına
  kopyalanmamalıdır.
- Eski ve yeni değerlerde yalnızca izin verilen
  alanlar tutulmalıdır.
- Denetim kayıtları uygulama üzerinden
  değiştirilememeli veya silinememelidir.
- Kayıtları yalnızca yetkili yönetici
  görüntüleyebilmelidir.

entity_type ve entity_id alanları işlem yapılan
kaynağı tanımlamak amacıyla kullanılacaktır.

Farklı tablolara ait kayıtların takip edilmesi
nedeniyle entity_id alanı tek bir tabloya yabancı
anahtar olarak bağlanmayacaktır.

#### İlişkili Gereksinimler

FR-32, FR-78 – FR-84

### 4.10. revoked_tokens

Oturum sonlandırma işlemi gerçekleştirilen JWT
erişim belirteçlerinin geçersiz kılınması amacıyla
kullanılacaktır.

#### Alanlar

- id (BIGINT, PRIMARY KEY, IDENTITY)
- token_id (VARCHAR(100), NOT NULL, UNIQUE)
- user_id (BIGINT, FOREIGN KEY, NOT NULL)
- revoked_at (TIMESTAMPTZ, NOT NULL)
- expires_at (TIMESTAMPTZ, NOT NULL)

#### Yabancı Anahtarlar

- user_id → users.id

#### Kısıtlamalar

- Belirteç kimliği benzersiz olmalıdır.
- JWT belirtecinin tamamı veritabanında saklanmamalıdır.
- Geçersiz kılınan belirteçlerle korumalı işlemlere
  erişim engellenmelidir.
- Süresi dolmuş kayıtlar periyodik olarak
  temizlenebilmelidir.
- Kayıtlar ilgili kullanıcıyla ilişkilendirilmelidir.

#### İlişkili Gereksinimler

FR-06, FR-07, FR-08, FR-10

## 5. Tablo İlişkileri

### 5.1. Kullanıcı ve İlan İlişkisi

Bir kullanıcı birden fazla ilan oluşturabilir.

Her ilan yalnızca bir kullanıcıya aittir.

İlişki türü One-to-Many (1:N) olarak belirlenmiştir.

### 5.2. Kategori ve İlan İlişkisi

Bir kategori birden fazla ilanla ilişkilendirilebilir.

Her ilan yalnızca bir kategoriye bağlıdır.

İlişki türü One-to-Many (1:N) olarak belirlenmiştir.

### 5.3. Konum ve İlan İlişkisi

Bir kampüs konumunda birden fazla eşya ilanı
oluşturulabilir.

Her ilan yalnızca bir konuma bağlıdır.

İlişki türü One-to-Many (1:N) olarak belirlenmiştir.

### 5.4. İlan ve Fotoğraf İlişkisi

Bir ilana birden fazla fotoğraf eklenebilir.

Her fotoğraf yalnızca bir ilana aittir.

İlişki türü One-to-Many (1:N) olarak belirlenmiştir.

### 5.5. İlan ve Teslim Talebi İlişkisi

Bir bulunan eşya ilanı için farklı öğrenciler
teslim talebi oluşturabilir.

Her teslim talebi yalnızca bir ilana bağlıdır.

İlişki türü One-to-Many (1:N) olarak belirlenmiştir.

### 5.6. Kullanıcı ve Teslim Talebi İlişkisi

Bir öğrenci farklı ilanlara teslim talebi
oluşturabilir.

Her teslim talebi yalnızca bir öğrenciye aittir.

İlişki türü One-to-Many (1:N) olarak belirlenmiştir.

### 5.7. İlan ve Teslim Alma İlişkisi

Bir bulunan eşya ilanına ait en fazla bir
teslim alma kaydı oluşturulabilir.

İlişki türü One-to-One (1:0..1) olarak belirlenmiştir.
- ItemReceipt.java
- ItemReceiptRepository.java
- ItemReceiptResponse.java
- ItemReceiptService.java
- ItemReceiptController.java

### 5.8. İlan ve Fiziksel Teslim İlişkisi

Bir eşya en fazla bir fiziksel teslim kaydıyla
ilişkilendirilebilir.

İlişki türü One-to-One (1:0..1) olarak belirlenmiştir.

### 5.9. Teslim Talebi ve Fiziksel Teslim İlişkisi

Onaylanmış bir teslim talebi için en fazla bir
fiziksel teslim kaydı oluşturulabilir.

İlişki türü One-to-One (1:0..1) olarak belirlenmiştir.

### 5.10. Kullanıcı ve Denetim Kaydı İlişkisi

Bir kullanıcı birden fazla sistem işlemi
gerçekleştirebilir.

İlişki türü One-to-Many (1:N) olarak belirlenmiştir.

### 5.11. Kullanıcı ve Geçersiz Belirteç İlişkisi

Bir kullanıcının birden fazla geçersiz kılınmış
erişim belirteci bulunabilir.

İlişki türü One-to-Many (1:N) olarak belirlenmiştir.

## 6. Varlık İlişki Diyagramı

Aşağıdaki ER diyagramı temel tablolar arasındaki
ilişkileri göstermektedir.

```mermaid
erDiagram
    USERS ||--o{ ITEMS : olusturur
    CATEGORIES ||--o{ ITEMS : siniflandirir
    LOCATIONS ||--o{ ITEMS : konumlandirir
    ITEMS ||--o{ ITEM_PHOTOS : icerir
    ITEMS ||--o{ CLAIMS : talep_alir
    USERS ||--o{ CLAIMS : talep_eder
    USERS o|--o{ CLAIMS : degerlendirir
    ITEMS ||--o| ITEM_RECEIPTS : teslim_alinir
    USERS ||--o{ ITEM_RECEIPTS : teslim_alir
    ITEMS ||--o| DELIVERIES : teslim_edilir
    CLAIMS ||--o| DELIVERIES : tamamlanir
    USERS ||--o{ DELIVERIES : teslim_eder
    USERS ||--o{ DELIVERIES : teslim_alan
    USERS o|--o{ AUDIT_LOGS : islem_yapar
    USERS ||--o{ REVOKED_TOKENS : sahip
```

## 7. Veri Bütünlüğü Kısıtlamaları

### 7.1. Primary Key

Her tabloda kayıtların benzersiz olarak
tanımlanabilmesi amacıyla birincil anahtar
kullanılacaktır.

### 7.2. Foreign Key

Tablolar arasındaki ilişkilerin korunması ve
geçersiz referansların engellenmesi amacıyla
yabancı anahtarlar kullanılacaktır.

### 7.3. Unique Constraint

Aşağıdaki alanlarda benzersizlik uygulanacaktır.

- users.email
- categories.name
- locations.name
- items.item_number
- item_photos.file_path
- item_receipts.item_id
- deliveries.item_id
- deliveries.claim_id
- revoked_tokens.token_id

### 7.4. Not Null Constraint

Zorunlu alanların boş olarak kaydedilmesini
engellemek amacıyla kullanılacaktır.

### 7.5. Check Constraint

Aşağıdaki alanların geçerli değerler içerisinde
kalmasını sağlamak amacıyla kullanılacaktır.

- Kullanıcı rolleri
- İlan türleri
- İlan durumları
- Teslim talebi durumları
- İlan başlık uzunlukları
- Açıklama uzunlukları
- Fotoğraf boyutları
- Ret gerekçesi zorunluluğu

### 7.6. Partial Unique Index

Belirli koşulları sağlayan kayıtlar üzerinde
benzersizlik uygulanması amacıyla kullanılacaktır.

Aşağıdaki işlemler veritabanı seviyesinde
korunacaktır.

- Aynı öğrenci ve ilan için birden fazla aktif
  teslim talebi oluşturulması
- Aynı ilan için birden fazla onaylanmış veya
  tamamlanmış teslim talebi bulunması

Örnek indeks tanımları aşağıda verilmiştir.

```sql
CREATE UNIQUE INDEX uq_active_claim
ON claims (item_id, claimant_id)
WHERE status IN ('PENDING', 'APPROVED');

CREATE UNIQUE INDEX uq_approved_claim
ON claims (item_id)
WHERE status IN ('APPROVED', 'COMPLETED');
```

## 8. İndeksleme Stratejisi

Sık gerçekleştirilen sorguların performansını
artırmak amacıyla uygun alanlarda indeksler
oluşturulacaktır.

### 8.1. İlan İndeksleri

- items.category_id
- items.location_id
- items.owner_id
- items.event_date
- items.created_at
- items.status ve items.item_type

### 8.2. Teslim Talebi İndeksleri

- claims.item_id
- claims.claimant_id
- claims.status
- claims.reviewed_by

### 8.3. Fiziksel Teslim İndeksleri

- deliveries.recipient_id
- deliveries.delivered_by
- deliveries.delivered_at

### 8.4. Denetim Kaydı İndeksleri

- audit_logs.actor_id
- audit_logs.created_at
- audit_logs.entity_type ve audit_logs.entity_id

### 8.5. Geçersiz Belirteç İndeksleri

- revoked_tokens.user_id
- revoked_tokens.expires_at

İndekslerin gerekliliği sorgu planları ve performans
testleri üzerinden değerlendirilecektir.

Benzersizlik kısıtlamaları tarafından oluşturulan
indeksler gereksiz şekilde tekrarlanmayacaktır.

## 9. Transaction Yönetimi

Birden fazla tabloyu etkileyen kritik işlemlerde
transaction yönetimi kullanılacaktır.

### 9.1. Teslim Talebi Onaylama

1. İlgili ilan kaydı kilitlenir.
2. İlanın güncel durumu kontrol edilir.
3. Teslim alma kaydı doğrulanır.
4. İlgili talebin durumu kontrol edilir.
5. Talep APPROVED durumuna getirilir.
6. Diğer bekleyen talepler reddedilir.
7. İlan RESERVED durumuna getirilir.
8. Denetim kayıtları oluşturulur.
9. Transaction tamamlanır.

### 9.2. Fiziksel Teslim İşlemi

1. İlgili ilan kaydı kilitlenir.
2. Teslim talebinin onay durumu kontrol edilir.
3. Daha önce teslim kaydı oluşturulmadığı doğrulanır.
4. Fiziksel teslim kaydı oluşturulur.
5. İlan DELIVERED durumuna getirilir.
6. Talep COMPLETED durumuna getirilir.
7. Denetim kayıtları oluşturulur.
8. Transaction tamamlanır.

İşlem sırasında hata meydana gelmesi durumunda
transaction geri alınarak veri bütünlüğünün
korunması sağlanacaktır.

## 10. Eş Zamanlılık Yönetimi

Birden fazla kullanıcının aynı kayıt üzerinde
eş zamanlı işlem gerçekleştirmesi durumunda
veri tutarlılığının korunması amaçlanmaktadır.

### 10.1. Optimistic Locking

İlan ve teslim talebi güncellemelerinde version
alanı kullanılarak güncel olmayan veriler üzerinden
işlem yapılması engellenecektir.

JPA @Version anotasyonundan yararlanılacaktır.

### 10.2. Pessimistic Locking

Teslim talebi oluşturma, onaylama ve fiziksel
teslim gibi kritik işlemlerde ilgili ilan kaydı
transaction süresince kilitlenecektir.

Spring Data JPA üzerinden PESSIMISTIC_WRITE
kilitleme mekanizması kullanılacaktır.

### 10.3. Veritabanı Kısıtlamaları

Benzersizlik kısıtlamaları ve koşullu benzersiz
indeksler kritik işlemlerde ek veri bütünlüğü
koruması sağlayacaktır.

## 11. Veri Silme Politikası

Kritik kayıtların geçmişinin korunması amacıyla
mantıksal silme yaklaşımı kullanılacaktır.

### Kullanıcılar

Kullanıcı hesapları pasif duruma getirilecektir.

### İlanlar

Kaldırılan ilanlar REMOVED durumuna getirilecektir.

### Teslim Talepleri

İptal edilen talepler CANCELLED durumuna
getirilecektir.

### Fiziksel Teslim Kayıtları

Tamamlanan fiziksel teslim işlemleri geçmiş
kayıtlarıyla birlikte korunacaktır.

### Denetim Kayıtları

Denetim kayıtları uygulama kullanıcıları tarafından
silinemeyecek veya değiştirilemeyecektir.

### Geçersiz Erişim Belirteçleri

Geçerlilik süresi dolan belirteç kayıtları
periyodik olarak temizlenebilecektir.

## 12. Veritabanı Migration Planı

Veritabanı değişiklikleri Flyway kullanılarak
sürümlendirilecektir.

Migration dosyaları aşağıdaki dizinde tutulacaktır.

`src/main/resources/db/migration/`

Planlanan migration dosyaları aşağıda belirtilmiştir.

- V1__create_users.sql
- V2__create_categories_and_locations.sql
- V2_1__create_revoked_tokens.sql
- V2_2__add_password_version.sql
- V3_3__create_item_receipts.sql
- V2_3__create_audit_logs.sql
- V2_4__add_user_version.sql
- V3__create_items.sql
- V3_1__insert_categories_and_locations.sql
- V3_2__create_item_photos.sql
- V4__create_claims.sql
- V5__create_deliveries.sql
- V10__create_indexes.sql


Oturum sonlandırma işlevinin kimlik doğrulama
modülüyle birlikte geliştirilebilmesi amacıyla
revoked_tokens tablosu V2_1 ara sürümüne alınmıştır.

Parola değişikliği sonrasında önceki erişim
belirteçlerinin geçersiz kılınabilmesi amacıyla
password_version alanı V2_2 ara sürümünde
kullanıcı tablosuna eklenmiştir.

Kullanıcı rolü ve hesap durumu değişikliklerinin
izlenebilirliğini sağlamak amacıyla audit_logs
tablosu planlanan V6 sürümünden V2_3 ara
sürümüne alınmıştır.

Denetim kayıtlarının güncellenmesi, silinmesi
ve toplu olarak temizlenmesi PostgreSQL trigger
mekanizmasıyla engellenecektir.

Sistem tarafından gerçekleştirilen işlemlerde
actor_id alanı NULL olarak tutulacaktır.

Kullanıcı tarafından gerçekleştirilen işlemlerde
işlemi gerçekleştiren kullanıcının kimliği
kaydedilecektir.
Kullanıcı kayıtlarında eş zamanlı güncellemeler
nedeniyle oluşabilecek veri kayıplarını önlemek
amacıyla V2_4 ara sürümünde version alanı
eklenmiştir.

JPA @Version anotasyonu kullanılarak optimistic
locking uygulanacaktır. Güncel olmayan kayıtlar
üzerinden gerçekleştirilen yönetici güncelleme
işlemleri reddedilecektir.

İlan oluşturma, arama ve filtreleme işlemlerinde
kullanılacak başlangıç kategori ve kampüs konum
verilerinin sağlanması amacıyla planlanan V11
migration dosyası V3_1 ara sürümüne alınmıştır.

Başlangıç verileri mevcut kayıtların üzerine
yazılmadan eklenecektir. Kategori ve konum
isimlerinin benzersizliği veritabanı kısıtlamaları
ile korunacaktır.

Uygulanmış migration dosyaları değiştirilmeyecektir.

Yeni şema değişiklikleri yeni migration dosyaları
üzerinden gerçekleştirilecektir.
Bulunan eşyaların görevli tarafından teslim
alınması işlemlerinin teslim taleplerinden önce
gerçekleştirilebilmesi amacıyla item_receipts
tablosu planlanan V8 sürümünden V3_3 ara
sürümüne alınmıştır.

Aynı eşyanın birden fazla teslim alınmasını
engellemek amacıyla item_id alanında benzersizlik
kısıtlaması uygulanmıştır.

Teslim alan kullanıcının aktif görevli olması ve
ilgili ilanın FOUND türünde, RECEIVED durumunda
bulunması PostgreSQL trigger mekanizmasıyla
doğrulanmaktadır.

İlan durumunun güncellenmesi, teslim alma kaydının
oluşturulması ve denetim kaydının oluşturulması
aynı transaction içerisinde gerçekleştirilmektedir.

## 13. Veritabanı Test Stratejisi

Veritabanı işlemleri izole PostgreSQL ortamında
entegrasyon testleriyle doğrulanacaktır.

Aşağıdaki test senaryoları uygulanacaktır.

- Geçerli kullanıcı kaydı oluşturma
- Aynı e-posta adresiyle tekrar kayıt oluşturma
- Geçersiz kullanıcı rolü kaydetme
- Geçersiz kategoriyle ilan oluşturma
- Geçersiz konumla ilan oluşturma
- Zorunlu alanları boş bırakma
- Karakter sınırlarını kontrol etme
- Yabancı anahtar bütünlüğünü doğrulama
- Mükerrer teslim talebi oluşturma
- Aynı eşya için iki talep onaylama
- Aynı eşya için iki teslim kaydı oluşturma
- Transaction rollback davranışını doğrulama
- Eş zamanlı işlem kontrolü
- Optimistic locking kontrolü
- Pessimistic locking kontrolü
- İlan arama ve filtreleme
- Sayfalama ve sıralama
- Geçmiş kayıtların korunması
- Migration dosyalarının çalıştırılması

Testler JUnit 5, Spring Boot Test ve Testcontainers
kullanılarak gerçekleştirilecektir.

## 14. Veritabanı Ortamları

### 14.1. Geliştirme Ortamı

Geliştirme işlemleri için yerel PostgreSQL
veritabanı kullanılacaktır.

Veritabanı adı bulteslim_dev olarak belirlenmiştir.

### 14.2. Test Ortamı

Testcontainers kullanılarak geçici ve izole
PostgreSQL veritabanı oluşturulacaktır.

Test verileri kontrollü biçimde hazırlanacak ve
testler tamamlandıktan sonra temizlenecektir.

### 14.3. Üretim Ortamı

Dağıtım platformuna uygun PostgreSQL veritabanı
kullanılacaktır.

Veritabanı bağlantı bilgileri ortam değişkenleri
üzerinden sağlanacaktır.

Üretim ortamındaki veriler otomatik testlerde
kullanılmayacaktır.