# 03 – Veritabanı Kurulumu ve Yönetimi

## P-3.1 – PostgreSQL ve Docker Compose Altyapısı

BulTeslim isimli kampüs kayıp ve bulunan eşya yönetim
sistemi için Docker Compose kullanarak PostgreSQL 17
veritabanı ortamı oluştur.

Proje Java 17, Spring Boot, Maven ve Spring Data JPA
teknolojilerini kullanmaktadır.

Geliştirme ortamı macOS ve Apple Silicon mimarisine
sahiptir.

Bilgisayarda mevcut PostgreSQL servisleri ve farklı
projelere ait veritabanları bulunmaktadır.

Mevcut veritabanlarını etkilemeden BulTeslim için
bağımsız bir PostgreSQL ortamı hazırla.

### Teknik Gereksinimler

- PostgreSQL 17 Docker imajı kullanılmalıdır.
- Veritabanı adı bulteslim olmalıdır.
- Veritabanı kullanıcı adı bulteslim_user olmalıdır.
- PostgreSQL host portu 5433 olarak belirlenmelidir.
- Container içerisindeki PostgreSQL portu 5432 olmalıdır.
- Veritabanı verileri kalıcı Docker volume içerisinde saklanmalıdır.
- Veritabanı bağlantı bilgileri ortam değişkenlerinden alınmalıdır.
- Hassas bilgiler kaynak kod içerisine yazılmamalıdır.
- Veritabanı için healthcheck tanımlanmalıdır.
- Container yeniden başlatıldığında veriler korunmalıdır.

### Oluşturulacak Dosyalar

- compose.yaml
- .env
- .env.example
- .gitignore

### Güvenlik Gereksinimleri

Gerçek veritabanı parolası GitHub deposuna
gönderilmemelidir.

.env dosyası Git tarafından takip edilmemelidir.

.env.example dosyası gerçek parola içermemeli
ve örnek yapılandırma bilgilerini içermelidir.

### Beklenen Çıktılar

- Bağımsız PostgreSQL 17 container ortamı
- Kalıcı veritabanı depolama alanı
- Güvenli ortam değişkeni yönetimi
- Docker üzerinden veritabanı sağlık kontrolü
- Mevcut PostgreSQL servisleriyle çakışmayan yapılandırma

## P-3.2 – Spring Boot ve PostgreSQL Bağlantısı

BulTeslim uygulamasının Docker Compose üzerinden
çalışan PostgreSQL 17 veritabanına bağlanabilmesi
için gerekli Spring Boot yapılandırmasını hazırla.

### Mevcut Altyapı

- Java 17
- Spring Boot 4.2.1
- Maven
- Spring Data JPA
- PostgreSQL 17
- Flyway
- Docker Compose

### Veritabanı Bilgileri

- Veritabanı adı bulteslim olmalıdır.
- Kullanıcı adı bulteslim_user olmalıdır.
- Host adresi 127.0.0.1 olmalıdır.
- Host portu 5434 olmalıdır.
- Container portu 5432 olmalıdır.

### Teknik Gereksinimler

Veritabanı bağlantı bilgilerini ortam
değişkenlerinden al.

Gerçek veritabanı parolasını kaynak kod
içerisine yazma.

Geliştirme ortamı için ayrı bir Spring Boot
profili oluştur.

Spring Data JPA ve Hibernate yapılandırmasını
gerçekleştir.

Veritabanı şema yönetimini Flyway üzerinden
gerçekleştir.

Hibernate tarafından otomatik tablo oluşturulmasını
engelle ve şema doğrulamasını etkinleştir.

Tarih ve saat işlemlerinde UTC standardını kullan.

Testcontainers ile oluşturulan test ortamının
geliştirme veritabanından bağımsız kalmasını sağla.

Spring Boot Actuator üzerinden uygulamanın
sağlık durumunu doğrula.

### Beklenen Çıktılar

- application.properties
- application-dev.properties
- PostgreSQL bağlantı yapılandırması
- Hibernate yapılandırması
- Flyway yapılandırması
- Başarılı veritabanı bağlantısı
- Başarılı uygulama sağlık kontrolü

## P-3.3 – Veritabanı Yapılandırmasının Doğrulanması ve Port Çakışmasının Giderilmesi

BulTeslim uygulamasının PostgreSQL ve Spring Boot
entegrasyonunu kontrol et.

İlk Docker Compose çalıştırmasında 5433 host
portunun kullanımda olması nedeniyle aşağıdaki
hata alınmıştır.

    bind: address already in use

Mevcut PostgreSQL servislerini ve diğer projelere
ait container yapılarını durdurmadan port
çakışmasını gider.

PostgreSQL host portunu 5434 olarak güncelle.

P-3.1 içerisinde belirtilen 5433 host portunun
yerine bundan sonraki yapılandırmalarda 5434
kullanılmalıdır.

### Docker Compose Yapılandırması

compose.yaml dosyasını aşağıdaki özelliklere
uygun olarak yapılandır.

- Servis adı postgres
- Docker imajı postgres:17
- Container adı bulteslim-postgres
- Yeniden başlatma politikası unless-stopped
- Host adresi 127.0.0.1
- Host portu 5434
- Container portu 5432
- Volume adı bulteslim_postgres_data
- Veri dizini /var/lib/postgresql/data

Port bilgisini POSTGRES_PORT ortam değişkeninden al.

PostgreSQL sağlık kontrolünde pg_isready kullan.

Sağlık kontrolü ayarlarını aşağıdaki şekilde belirle.

- interval 10s
- timeout 5s
- retries 5
- start_period 10s

### Ortam Değişkenleri

.env.example dosyasını aşağıdaki değerlerle oluştur.

    POSTGRES_DB=bulteslim
    POSTGRES_USER=bulteslim_user
    POSTGRES_PASSWORD=change_me
    POSTGRES_PORT=5434

Gerçek bağlantı bilgilerini .env dosyasından al.

.gitignore içerisinde aşağıdaki kuralları uygula.

    .env
    .env.*
    !.env.example
    .DS_Store
    *.log
    logs/
    .venv/
    venv/
    __pycache__/
    *.pyc
    .pytest_cache/
    selenium-screenshots/
    test-reports/

Mevcut Maven ve IDE kurallarını koru.

### Spring Boot Ortak Yapılandırması

src/main/resources/application.properties
dosyasında aşağıdaki ayarları kullan.

    spring.application.name=bulteslim
    spring.jpa.hibernate.ddl-auto=validate
    spring.jpa.open-in-view=false
    spring.jpa.properties.hibernate.jdbc.time_zone=UTC
    spring.flyway.enabled=true
    spring.flyway.locations=classpath:db/migration
    management.endpoints.web.exposure.include=health,info
    management.endpoint.health.show-details=never

### Geliştirme Ortamı Yapılandırması

src/main/resources/application-dev.properties
dosyasını kullan.

Yerel ortam değişkenlerini yüklemek için aşağıdaki
yapılandırmayı uygula.

    spring.config.import=optional:file:./.env[.properties]

PostgreSQL bağlantısını aşağıdaki şekilde yapılandır.

    spring.datasource.url=jdbc:postgresql://127.0.0.1:${POSTGRES_PORT}/${POSTGRES_DB}
    spring.datasource.username=${POSTGRES_USER}
    spring.datasource.password=${POSTGRES_PASSWORD}
    spring.datasource.driver-class-name=org.postgresql.Driver

Geliştirme ortamında SQL sorgularının
görüntülenmesini sağla.

    spring.jpa.show-sql=true
    spring.jpa.properties.hibernate.format_sql=true

Mevcut web uygulamalarıyla port çakışmasını
önlemek amacıyla Spring Boot uygulamasını
8081 portunda çalıştır.

    server.port=8081

### Doğrulama İşlemleri

Docker Compose yapılandırmasını doğrula.

    docker compose config --quiet

PostgreSQL servisini başlat.

    docker compose up -d postgres

Container sağlık durumunu kontrol et.

    docker compose ps

Spring Boot uygulamasını geliştirme profiliyle
başlat.

    ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

Uygulama sağlık durumunu aşağıdaki adres
üzerinden kontrol et.

    http://localhost:8081/actuator/health

PostgreSQL içerisinde flyway_schema_history
tablosunun oluştuğunu doğrula.

Mevcut entegrasyon testlerini tekrar çalıştır.

    ./mvnw clean test

### Beklenen Sonuçlar

- PostgreSQL container durumu healthy olmalıdır.
- Veritabanı bağlantısı başarılı olmalıdır.
- Uygulama 8081 portunda çalışmalıdır.
- Actuator sağlık durumu UP olmalıdır.
- flyway_schema_history tablosu oluşturulmalıdır.
- Testcontainers testleri başarılı olmalıdır.
- Gerçek parola Git deposuna dahil edilmemelidir.

### Gerçekleştirilen Doğrulama Sonuçları

- PostgreSQL 17 bağlantısı başarılı
- Docker container durumu healthy
- PostgreSQL host portu 5434
- Spring Boot portu 8081
- Actuator sağlık durumu UP
- Flyway geçmiş tablosu oluşturuldu
- Çalıştırılan test sayısı 1
- Başarısız test sayısı 0
- Hata sayısı 0
- Atlanan test sayısı 0
- Maven sonucu BUILD SUCCESS
## P-3.4 – Kullanıcı Tablosunun Oluşturulması ve Entegrasyon Testleri

BulTeslim uygulamasının kullanıcı yönetimi ve
kimlik doğrulama işlemlerinde kullanılacak users
tablosunu PostgreSQL 17 üzerinde oluştur.

Mevcut Spring Boot, PostgreSQL, Docker Compose,
Flyway ve Testcontainers yapılandırmalarını koru.

Veritabanı tasarımında aşağıdaki proje belgelerini
esas al.

- docs/02-fonksiyonel-gereksinimler.md
- docs/03-fonksiyonel-olmayan-gereksinimler.md
- docs/05-veritabani-tasarimi.md
- docs/06-is-kurallari.md

### İlgili Gereksinimler

- FR-01 ile FR-18
- NFR-01 ve NFR-02
- NFR-29
- BR-01 ile BR-07

### Migration Dosyası

Aşağıdaki konumda ilk Flyway migration dosyasını
oluştur.

src/main/resources/db/migration/V1__create_users.sql

Dosya sürümü V1 olmalıdır.

Tablo adı users olmalıdır.

### Tablo Alanları

#### id

- Veri tipi BIGINT
- PRIMARY KEY
- GENERATED BY DEFAULT AS IDENTITY
- Otomatik artan benzersiz kimlik

#### first_name

- Veri tipi VARCHAR(50)
- NOT NULL
- Minimum 2 karakter
- Maksimum 50 karakter
- Başlangıç ve bitiş boşlukları bulunmamalıdır.
- Yalnızca boşluk karakterlerinden oluşmamalıdır.

#### last_name

- Veri tipi VARCHAR(50)
- NOT NULL
- Minimum 2 karakter
- Maksimum 50 karakter
- Başlangıç ve bitiş boşlukları bulunmamalıdır.
- Yalnızca boşluk karakterlerinden oluşmamalıdır.

#### email

- Veri tipi VARCHAR(150)
- NOT NULL
- UNIQUE
- Küçük harflerle saklanmalıdır.
- Boşluk içermemelidir.
- Boş değer kabul edilmemelidir.

E-posta normalizasyonu uygulama katmanında
gerçekleştirilecektir.

Veritabanı normalize edilmemiş e-posta
değerlerini reddetmelidir.

E-posta formatının ayrıntılı doğrulaması
uygulama katmanında gerçekleştirilecektir.

#### password_hash

- Veri tipi VARCHAR(255)
- NOT NULL
- Boş değer kabul edilmemelidir.
- Yalnızca boşluk içeren değerler reddedilmelidir.

Parola BCrypt kullanılarak uygulama katmanında
özetlenecektir.

Veritabanında açık metin parola tutulmamalıdır.

#### role

- Veri tipi VARCHAR(20)
- NOT NULL
- Varsayılan değer STUDENT

Yalnızca aşağıdaki değerler kabul edilmelidir.

- STUDENT
- STAFF
- ADMIN

Geçersiz roller CHECK kısıtlamasıyla
engellenmelidir.

#### is_active

- Veri tipi BOOLEAN
- NOT NULL
- Varsayılan değer TRUE

#### created_at

- Veri tipi TIMESTAMPTZ
- NOT NULL
- Varsayılan değer CURRENT_TIMESTAMP

#### updated_at

- Veri tipi TIMESTAMPTZ
- NOT NULL
- Varsayılan değer CURRENT_TIMESTAMP

Kayıt güncellendiğinde updated_at alanı ilerleyen
aşamalarda JPA üzerinden yönetilecektir.

### Veritabanı Kısıtlamaları

Kısıtlamaları aşağıdaki isimlerle oluştur.

- pk_users
- uk_users_email
- ck_users_first_name
- ck_users_last_name
- ck_users_email
- ck_users_password_hash
- ck_users_role

PostgreSQL tarafından UNIQUE kısıtlaması için
oluşturulan indeks dışında email alanına
tekrarlanan bir indeks ekleme.

### Entegrasyon Testleri

Aşağıdaki konumda entegrasyon test sınıfı oluştur.

src/test/java/com/bulteslim/user/UserMigrationIT.java

Aşağıdaki teknolojileri kullan.

- JUnit Jupiter
- Spring Boot Test
- PostgreSQL Testcontainers
- JdbcTemplate
- AssertJ

Mevcut TestcontainersConfiguration sınıfını kullan.

Test sınıfını Spring Boot uygulama bağlamı
içerisinde çalıştır.

Testlerde gerçek geliştirme veritabanına
bağlantı kurma.

Test verilerini birbirinden bağımsız hazırla.

Her test sonrasında gerçekleştirilen veritabanı
değişikliklerinin geri alınmasını sağla.

### Test Senaryoları

Aşağıdaki test metotlarını oluştur.

1. shouldCreateUsersTable

users tablosunun oluşturulduğunu doğrula.

2. shouldInsertValidUser

Geçerli kullanıcı bilgilerinin kaydedilebildiğini
doğrula.

3. shouldGenerateUserIdAutomatically

Kullanıcı kimliğinin otomatik oluşturulduğunu
doğrula.

4. shouldAssignStudentRoleByDefault

Rol belirtilmediğinde STUDENT rolünün
atandığını doğrula.

5. shouldActivateUserByDefault

Yeni kullanıcının varsayılan olarak aktif
olduğunu doğrula.

6. shouldRejectDuplicateEmail

Aynı e-posta adresiyle ikinci bir kayıt
oluşturulamadığını doğrula.

7. shouldRejectInvalidRole

Tanımlanmamış bir rol değerinin reddedildiğini
doğrula.

8. shouldRejectInvalidFirstName

Geçersiz ad değerlerinin reddedildiğini doğrula.

9. shouldRejectInvalidLastName

Geçersiz soyad değerlerinin reddedildiğini doğrula.

10. shouldRejectInvalidEmail

Boş, boşluk içeren veya büyük harf içeren
e-posta adreslerinin reddedildiğini doğrula.

11. shouldRejectEmptyPasswordHash

Boş parola özeti değerlerinin reddedildiğini
doğrula.

12. shouldSetTimestampsAutomatically

created_at ve updated_at alanlarının kayıt
oluşturulurken otomatik doldurulduğunu doğrula.

### Sınır Değer Testleri

Ad ve soyad alanlarında aşağıdaki karakter
uzunluklarını test et.

- 1 karakter başarısız
- 2 karakter başarılı
- 3 karakter başarılı
- 49 karakter başarılı
- 50 karakter başarılı
- 51 karakter başarısız

E-posta alanında aşağıdaki karakter uzunluklarını
test et.

- 149 karakter başarılı
- 150 karakter başarılı
- 151 karakter başarısız

Uygun senaryolarda JUnit parametreli testlerini
kullan.

### Test Çalıştırma

Maven Failsafe yapılandırması tamamlanana kadar
entegrasyon testini aşağıdaki komutla açıkça çalıştır.

    ./mvnw -Dtest=UserMigrationIT test

Mevcut başlangıç testinin de başarılı olduğunu
doğrula.

### Beklenen Çıktılar

- V1__create_users.sql
- UserMigrationIT.java
- PostgreSQL users tablosu
- Flyway migration geçmişinde başarılı V1 kaydı
- Başarılı entegrasyon testleri
- Geçersiz verilerin veritabanı tarafından reddedilmesi
- Mevcut uygulama yapılandırmasının korunması

Bu aşamada Entity, Repository, Service ve Controller
sınıflarını oluşturma.

Yalnızca kullanıcı tablosunu ve ilgili veritabanı
entegrasyon testlerini geliştir.
## P-3.5 – Kullanıcı Migration Testlerinin Ayrıntılandırılması ve Doğrulanması

P-3.4 kapsamında oluşturulan kullanıcı tablosunun
veritabanı kısıtlamalarını ve entegrasyon testlerini
aşağıdaki teknik kararlar doğrultusunda düzenle
ve doğrula.

Mevcut Flyway migration dosyasını koru.

### Test Yapılandırması

Aşağıdaki test yapılandırma sınıfını kullan.

src/test/java/com/bulteslim/TestcontainersConfiguration.java

Bu sınıfın farklı test paketlerinden erişilebilir
olması için public olarak tanımlanmasını sağla.

PostgreSQL container yapılandırmasında postgres:17
imajını ve @ServiceConnection anotasyonunu kullan.

Testlerin yerel geliştirme veritabanından bağımsız
olarak çalışmasını sağla.

### Test Sınıfı

Dosya konumu

src/test/java/com/bulteslim/user/UserMigrationIT.java

Paket adı

com.bulteslim.user

Test sınıfı aşağıdaki anotasyonları içermelidir.

- @SpringBootTest
- @Import(TestcontainersConfiguration.class)
- @Transactional

Veritabanı sorgularını JdbcTemplate üzerinden
gerçekleştir.

JdbcTemplate bağımlılığını @Autowired kullanarak
test sınıfına dahil et.

Test işlemlerinin ardından transaction değişikliklerinin
otomatik olarak geri alınmasını sağla.

### Test Verileri

Testlerde sentetik kullanıcı verileri kullan.

- Ad Zeynep
- Soyad Yilmaz
- E-posta student@example.com

Tekrarlanan e-posta testinde ikinci kullanıcı
için Ahmet Demir bilgilerini kullan.

Geçersiz kullanıcı rolü olarak MANAGER değerini
kullan.

Parola alanında gerçek kullanıcı parolası yerine
test amaçlı sabit bir BCrypt özeti kullan.

### Yardımcı Metotlar

Aşağıdaki yardımcı metotları oluştur.

#### insertUser

Parametreler

- String firstName
- String lastName
- String email
- String passwordHash

Dönüş tipi Long olmalıdır.

JdbcTemplate.queryForObject kullanarak users
tablosuna parametrik INSERT sorgusu gönder.

PostgreSQL RETURNING id ifadesini kullanarak
oluşturulan kullanıcı kimliğini döndür.

#### createValidUser

Parametre almamalıdır.

Geçerli test verilerini insertUser metoduna
göndererek kullanıcı kaydı oluşturmalıdır.

Oluşturulan kullanıcı kimliğini Long tipinde
döndürmelidir.

#### assertDatabaseError

Parametreler

- Runnable operation
- String expectedSqlState

Dönüş tipi void olmalıdır.

JUnit assertThrows kullanarak
DataIntegrityViolationException oluşmasını doğrula.

getMostSpecificCause metodu üzerinden temel
SQLException nesnesine eriş.

AssertJ kullanarak SQLException nesnesinin
SQLState değerini beklenen hata koduyla karşılaştır.

### PostgreSQL Hata Kodları

Aşağıdaki hata kodlarını doğrula.

- 23505 UNIQUE kısıtlaması ihlali
- 23514 CHECK kısıtlaması ihlali
- 23502 NOT NULL kısıtlaması ihlali
- 22001 Karakter uzunluğu sınırının aşılması

Her negatif testte beklenen hata nedeninin
doğrulanmasını sağla.

### Kullanılacak Test Metotları

P-3.4 kapsamında belirlenen aşağıdaki test
metotlarını koru.

1. shouldCreateUsersTable
2. shouldInsertValidUser
3. shouldGenerateUserIdAutomatically
4. shouldAssignStudentRoleByDefault
5. shouldActivateUserByDefault
6. shouldRejectDuplicateEmail
7. shouldRejectInvalidRole
8. shouldRejectInvalidFirstName
9. shouldRejectInvalidLastName
10. shouldRejectInvalidEmail
11. shouldRejectEmptyPasswordHash
12. shouldSetTimestampsAutomatically

Sınır değer analizleri için aşağıdaki üç ek
parametreli test metodunu oluştur.

13. shouldValidateFirstNameLength
14. shouldValidateLastNameLength
15. shouldValidateEmailLength

### Tablo Varlığının Doğrulanması

information_schema.tables üzerinden public
şeması içerisinde users tablosunun varlığını
SELECT EXISTS sorgusuyla doğrula.

### Varsayılan Değerlerin Doğrulanması

Kullanıcı oluşturulurken role, is_active,
created_at ve updated_at alanlarına doğrudan
değer gönderme.

Veritabanının varsayılan değerlerini kontrol et.

- role STUDENT olmalıdır.
- is_active TRUE olmalıdır.
- created_at NULL olmamalıdır.
- updated_at NULL olmamalıdır.
- id otomatik üretilen pozitif bir değer olmalıdır.

### Parametreli Negatif Testler

JUnit Jupiter içerisinde aşağıdaki anotasyonları
kullan.

- @ParameterizedTest
- @NullAndEmptySource
- @ValueSource

Ad alanı için aşağıdaki değerleri test et.

- null
- Boş metin
- A
- İki boşluk
- Başında boşluk bulunan Ali
- Sonunda boşluk bulunan Ali
- Sekme karakteri

Soyad alanı için aşağıdaki değerleri test et.

- null
- Boş metin
- A
- İki boşluk
- Başında boşluk bulunan Demir
- Sonunda boşluk bulunan Demir
- Sekme karakteri

E-posta alanı için aşağıdaki değerleri test et.

- null
- Boş metin
- Tek boşluk
- STUDENT@example.com
- student @example.com
- Başında boşluk bulunan student@example.com
- Sonunda boşluk bulunan student@example.com

Parola özeti için aşağıdaki değerleri test et.

- null
- Boş metin
- Tek boşluk
- Üç boşluk
- Sekme karakteri
- Yeni satır karakteri

### Sınır Değer Analizi

Ad uzunluğu için 1, 2, 3, 49, 50 ve 51
karakterlik girdiler oluştur.

Soyad uzunluğu için 1, 2, 3, 49, 50 ve 51
karakterlik girdiler oluştur.

String.repeat metodunu kullanarak belirtilen
uzunluklarda test verileri üret.

1 karakterlik değerlerde CHECK ihlalini doğrula.

51 karakterlik değerlerde VARCHAR uzunluk
sınırının aşıldığını doğrula.

Geçerli uzunluklarda oluşturulan kayıtların
kimlik değerlerinin pozitif olduğunu doğrula.

E-posta uzunluğu için 149, 150 ve 151 karakterlik
girdiler oluştur.

E-posta verisini aşağıdaki bileşenlerden oluştur.

- 60 adet a karakteri
- @ karakteri
- 40 adet b karakteri
- Nokta karakteri
- Hedef uzunluktan 106 çıkarılarak elde edilen
  sayı kadar c karakteri
- .com uzantısı

Oluşturulan e-posta adresinin hedef uzunluğa
sahip olduğunu AssertJ ile doğrula.

149 ve 150 karakterlik değerlerin kabul
edildiğini doğrula.

151 karakterlik değerin reddedildiğini doğrula.

### Kullanılan Test Teknikleri

- Pozitif testler
- Negatif testler
- Sınır değer analizi
- Eşdeğerlik sınıflarına ayırma
- Parametreli testler
- İstisna doğrulama
- Veritabanı entegrasyon testleri
- Transaction tabanlı test izolasyonu

### Test Çalıştırma Komutu

    ./mvnw -Dtest=UserMigrationIT test

### Beklenen Test Dağılımı

- Standart testler 8
- Geçersiz ad testleri 7
- Geçersiz soyad testleri 7
- Geçersiz e-posta testleri 7
- Geçersiz parola özeti testleri 6
- Ad sınır değer testleri 6
- Soyad sınır değer testleri 6
- E-posta sınır değer testleri 3

Toplam 15 test metodu üzerinden 50 test
çalıştırması gerçekleştirilmelidir.

### Gerçekleştirilen Doğrulama Sonuçları

Test tarihi 23 Aralık 2026

- Java sürümü 17.0.19
- Spring Boot sürümü 4.2.1
- PostgreSQL sürümü 17.12
- Maven Wrapper sürümü 3.10.2
- Flyway migration sürümü V1
- Test sınıfı UserMigrationIT
- Toplam test sayısı 50
- Başarılı test sayısı 50
- Başarısız test sayısı 0
- Hata sayısı 0
- Atlanan test sayısı 0
- Test sınıfı çalışma süresi 4.903 saniye
- Toplam Maven çalışma süresi 7.855 saniye
- Maven sonucu BUILD SUCCESS

Testcontainers tarafından geçici PostgreSQL
veritabanı oluşturulmuş ve Flyway migration
işlemi başarıyla gerçekleştirilmiştir.

Testler geliştirme veritabanından bağımsız olarak
çalıştırılmıştır.

Belirtilen süreler gerçekleştirilen test
çalıştırmasına aittir ve farklı ortamlarda
değişiklik gösterebilir.

Bu bölüm P-3.4 sonrasında gerçekleştirilen
uygulama kararlarını ve test sonuçlarını
belgelemek amacıyla hazırlanmıştır.
## P-3.6 – Kullanıcı Entegrasyon Testlerinin Standartlaştırılması

Yeniden üretilebilirlik değerlendirmesi sonucunda
kullanıcı tablosuna ait entegrasyon testlerinin
uygulama ayrıntılarını aşağıdaki kurallara göre
standartlaştır.

P-3.4 ve P-3.5 içerisinde belirtilen gereksinimleri,
test senaryolarını, sınır değerlerini ve test
verilerini koru.

### 1. Test Sınıfının Konumu

Test dosyasını aşağıdaki konumda oluştur.

src/test/java/com/bulteslim/user/UserMigrationIT.java

Paket adı com.bulteslim.user olmalıdır.

Test sınıfını package-private olarak tanımla.

### 2. Import Sıralaması

Aşağıdaki importları belirtilen sırayla kullan.

- java.sql.SQLException

Statik importlar

- org.assertj.core.api.Assertions.assertThat
- org.junit.jupiter.api.Assertions.assertThrows

JUnit importları

- org.junit.jupiter.api.Test
- org.junit.jupiter.params.ParameterizedTest
- org.junit.jupiter.params.provider.NullAndEmptySource
- org.junit.jupiter.params.provider.ValueSource

Spring importları

- org.springframework.beans.factory.annotation.Autowired
- org.springframework.boot.test.context.SpringBootTest
- org.springframework.context.annotation.Import
- org.springframework.dao.DataIntegrityViolationException
- org.springframework.jdbc.core.JdbcTemplate
- org.springframework.transaction.annotation.Transactional

Proje importları

- com.bulteslim.TestcontainersConfiguration

Wildcard import kullanma.

### 3. Sınıf Anotasyonları

UserMigrationIT sınıfı üzerinde aşağıdaki
anotasyonları belirtilen sırayla kullan.

    @SpringBootTest
    @Import(TestcontainersConfiguration.class)
    @Transactional

Her testin bağımsız çalışmasını sağla.

Test sonunda veritabanında yapılan değişikliklerin
transaction rollback ile geri alınmasını sağla.

### 4. Sınıf Alanları

Sınıf içerisinde ilk olarak JdbcTemplate
bağımlılığını tanımla.

    @Autowired
    private JdbcTemplate jdbcTemplate;

Ardından aşağıdaki iki sabiti oluştur.

- VALID_EMAIL
- HASH

Her iki sabiti private static final String
olarak tanımla.

VALID_EMAIL değeri student@example.com olmalıdır.

HASH için yalnızca test amacıyla kullanılan
sabit ve sentetik bir BCrypt parola özeti kullan.

Gerçek kullanıcı parolalarını veya üretim
ortamına ait parola özetlerini kullanma.

Ad ve soyad bilgileri için ilave sınıf
sabitleri oluşturma.

### 5. Yardımcı Metotlar

Yardımcı metotları sınıf alanlarından sonra
ve test metotlarından önce oluştur.

Aşağıdaki sıralamayı kullan.

1. insertUser
2. createValidUser
3. assertDatabaseError

### 5.1. insertUser Metodu

Metodu private erişim belirleyicisiyle tanımla.

Dönüş tipi Long olmalıdır.

Parametreleri aşağıdaki sırayla oluştur.

- String firstName
- String lastName
- String email
- String passwordHash

JdbcTemplate sınıfının queryForObject metodunu
kullan.

SQL sorgusunu Java text block içerisinde yaz.

Aşağıdaki SQL yapısını kullan.

    INSERT INTO users
    (first_name, last_name, email, password_hash)
    VALUES (?, ?, ?, ?)
    RETURNING id

Dönüş tipi olarak Long.class kullan.

SQL parametrelerini metot parametreleriyle
aynı sırada gönder.

Kullanıcı ekleme işlemi sonucunda oluşturulan
kullanıcı kimliğini döndür.

Varsayılan veritabanı değerlerinin test edilebilmesi
için role, is_active, created_at ve updated_at
alanlarını INSERT sorgusuna dahil etme.

### 5.2. createValidUser Metodu

Metodu private erişim belirleyicisiyle tanımla.

Dönüş tipi Long olmalıdır.

Parametre almamalıdır.

insertUser metodunu aşağıdaki değerlerle çağır.

- firstName değeri Zeynep
- lastName değeri Yilmaz
- email değeri VALID_EMAIL
- passwordHash değeri HASH

insertUser metodundan dönen kullanıcı kimliğini
doğrudan döndür.

### 5.3. assertDatabaseError Metodu

Metodu private void olarak tanımla.

Aşağıdaki parametreleri kullan.

- Runnable operation
- String expectedSqlState

JUnit assertThrows metoduyla
DataIntegrityViolationException oluşmasını doğrula.

Yakalanan exception nesnesini exception isimli
yerel değişkende sakla.

Çalıştırılacak işlem için operation::run kullan.

getMostSpecificCause metoduyla temel hata
nedenine ulaş.

AssertJ kullanarak temel hata nedeninin
SQLException türünde olduğunu doğrula.

Temel hata nedenini SQLException türüne
dönüştür ve sqlException isimli değişkende sakla.

getSQLState metodundan dönen değeri
expectedSqlState ile karşılaştır.

Aşağıdaki PostgreSQL SQLSTATE kodlarını kullan.

- 23502 – NOT NULL ihlali
- 23505 – UNIQUE ihlali
- 23514 – CHECK ihlali
- 22001 – Karakter uzunluğu aşımı

Hata mesajlarının metinsel içeriklerine bağımlı
doğrulamalar oluşturma.

### 6. Test Metotlarının Sıralaması

Test metotlarını kaynak dosya içerisinde aşağıdaki
sıralamayla oluştur.

1. shouldCreateUsersTable
2. shouldInsertValidUser
3. shouldGenerateUserIdAutomatically
4. shouldAssignStudentRoleByDefault
5. shouldActivateUserByDefault
6. shouldRejectDuplicateEmail
7. shouldRejectInvalidRole
8. shouldRejectInvalidFirstName
9. shouldRejectInvalidLastName
10. shouldRejectInvalidEmail
11. shouldRejectEmptyPasswordHash
12. shouldSetTimestampsAutomatically
13. shouldValidateFirstNameLength
14. shouldValidateLastNameLength
15. shouldValidateEmailLength

Testlerin çalışma sırasına bağımlılık oluşturma.

Metotların tamamını package-private ve void
olarak tanımla.

### 7. Pozitif Testlerin Uygulama Ayrıntıları

#### shouldCreateUsersTable

information_schema.tables üzerinden public
şemasındaki users tablosunun varlığını kontrol et.

SELECT EXISTS sorgusu kullan.

Sonucu Boolean exists değişkeninde sakla.

AssertJ isTrue metoduyla doğrula.

#### shouldInsertValidUser

createValidUser metodunu çağır.

Dönen kullanıcı kimliğini Long id isimli
değişkende sakla.

Aşağıdaki sorguyu kullan.

    SELECT email FROM users WHERE id = ?

Sonucu String email değişkeninde sakla.

E-posta değerinin VALID_EMAIL sabitine
eşit olduğunu doğrula.

#### shouldGenerateUserIdAutomatically

createValidUser metodundan dönen kullanıcı
kimliğini Long id değişkeninde sakla.

Aşağıdaki doğrulamaları ayrı ifadelerle gerçekleştir.

- assertThat(id).isNotNull()
- assertThat(id).isPositive()

#### shouldAssignStudentRoleByDefault

Geçerli bir kullanıcı oluştur.

Aşağıdaki sorguyu kullan.

    SELECT role FROM users WHERE id = ?

Sonucu String role değişkeninde sakla.

Rol değerinin STUDENT olduğunu doğrula.

#### shouldActivateUserByDefault

Geçerli bir kullanıcı oluştur.

Aşağıdaki sorguyu kullan.

    SELECT is_active FROM users WHERE id = ?

Sonucu Boolean active değişkeninde sakla.

AssertJ isTrue metoduyla doğrula.

#### shouldSetTimestampsAutomatically

Geçerli bir kullanıcı oluştur.

Aşağıdaki SQL yapısını kullan.

    SELECT created_at IS NOT NULL
    AND updated_at IS NOT NULL
    FROM users
    WHERE id = ?

Sonucu Boolean timestampsExist değişkeninde sakla.

Her iki zaman bilgisinin oluşturulduğunu
isTrue metoduyla doğrula.

### 8. Negatif Testlerin Uygulama Ayrıntıları

#### shouldRejectDuplicateEmail

createValidUser metoduyla ilk kullanıcıyı oluştur.

İkinci kullanıcı için aşağıdaki değerleri kullan.

- Ahmet
- Demir
- VALID_EMAIL
- HASH

insertUser metodunu lambda ifadesi içerisinde
çağır.

assertDatabaseError yardımcı metoduyla 23505
SQLSTATE kodunu doğrula.

#### shouldRejectInvalidRole

JdbcTemplate update metoduyla role alanını
içeren parametrik INSERT sorgusu oluştur.

Aşağıdaki değerleri kullan.

- Zeynep
- Yilmaz
- VALID_EMAIL
- HASH
- MANAGER

MANAGER rolünün kabul edilmediğini 23514
SQLSTATE koduyla doğrula.

#### Geçersiz Alan Testleri

Aşağıdaki metotlarda parametreli test kullan.

- shouldRejectInvalidFirstName
- shouldRejectInvalidLastName
- shouldRejectInvalidEmail
- shouldRejectEmptyPasswordHash

Anotasyonları aşağıdaki sırayla kullan.

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource

P-3.5 içerisinde belirtilen test verilerini
aynen kullan.

Her testte yalnızca doğrulanacak alanı değiştir.

Diğer alanlarda geçerli test verilerini kullan.

Beklenen SQLSTATE değerini ternary operatörüyle
belirle.

- null değer için 23502
- Diğer geçersiz değerler için 23514

### 9. Sınır Değer Testlerinin Uygulama Ayrıntıları

#### shouldValidateFirstNameLength

Metot parametresini int length olarak tanımla.

Aşağıdaki değerleri kullan.

    @ValueSource(ints = {1, 2, 3, 49, 50, 51})

Test verisini aşağıdaki şekilde oluştur.

    String firstName = "A".repeat(length);

Uzunluk 2 karakterden küçük veya 50 karakterden
büyük olduğunda assertDatabaseError metodunu kullan.

50 karakterden büyük değerler için 22001,
2 karakterden küçük değerler için 23514
SQLSTATE kodunu doğrula.

Geçerli uzunluklarda kullanıcı oluştur ve
dönen id değerinin pozitif olduğunu doğrula.

#### shouldValidateLastNameLength

Metot parametresini int length olarak tanımla.

Ad sınır değer testindeki uzunlukları kullan.

Test verisini aşağıdaki şekilde oluştur.

    String lastName = "B".repeat(length);

Ad sınır değer testindeki doğrulama yaklaşımını
soyad alanı için uygula.

#### shouldValidateEmailLength

Metot parametresini int length olarak tanımla.

Aşağıdaki değerleri kullan.

    @ValueSource(ints = {149, 150, 151})

E-posta test verisini aşağıdaki ifadeyle oluştur.

    String email = "a".repeat(60)
            + "@"
            + "b".repeat(40)
            + "."
            + "c".repeat(length - 106)
            + ".com";

Oluşturulan e-posta adresinin hedef uzunlukta
olduğunu AssertJ hasSize metoduyla doğrula.

150 karakterden büyük değerler için 22001
SQLSTATE kodunu doğrula.

Geçerli uzunluklarda kullanıcı oluştur ve
üretilen id değerinin pozitif olduğunu doğrula.

### 10. Kod Biçimlendirme Kuralları

UserMigrationIT.java dosyasında aşağıdaki
biçimlendirme kurallarını uygula.

- Dört boşluk girinti kullan.
- Yardımcı metotları testlerden önce konumlandır.
- Uzun metot çağrılarının parametrelerini ayrı satırlara yaz.
- Çok satırlı SQL sorgularında Java text block kullan.
- Tek satırlı SELECT sorgularında String kullan.
- Kullanılmayan import oluşturma.
- Gereksiz yardımcı sınıflar ekleme.
- Testler arasında veri bağımlılığı oluşturma.
- Test metotlarını İngilizce isimlendir.
- AssertJ ve JUnit doğrulamalarını birlikte kullan.

### 11. Kullanıcı Migration Dosyasının Standartlaştırılması

V1__create_users.sql dosyasının yeniden oluşturulması
sırasında P-3.4 içerisinde belirtilen tablo yapısını
ve kısıtlama isimlerini koru.

Ad ve soyad alanlarının uzunluk kontrollerinde
BETWEEN 2 AND 50 ifadesini kullan.

Başlangıç ve bitiş boşluklarını tek bir düzenli
ifadeyle kontrol et.

E-posta adresinin boş olmadığını, küçük harflerden
oluştuğunu ve boşluk içermediğini doğrula.

Parola özetinin en az bir boşluk dışı karakter
içermesini sağla.

Mevcut veritabanına uygulanmış migration dosyasını
değiştirme.

Sonraki şema değişiklikleri için yeni sürümlendirilmiş
Flyway migration dosyaları oluştur.

### 12. Testlerin Birlikte Doğrulanması

Java 17 ve Maven Wrapper kullanıldığını doğrula.

Docker servisinin çalışır durumda olduğunu kontrol et.

Aşağıdaki komutla başlangıç ve kullanıcı migration
testlerini birlikte çalıştır.

    ./mvnw clean test -Dtest=BulteslimApplicationTests,UserMigrationIT

Beklenen test dağılımı

- BulteslimApplicationTests için 1 test
- UserMigrationIT için 50 test
- Toplam 51 test
- Başarısız test sayısı 0
- Hata sayısı 0
- Atlanan test sayısı 0

Test sonuçlarını Maven Surefire raporlarından doğrula.

Gerçek çalıştırma sonuçlarını beklenen sonuçlarla
karşılaştır ve oluşan farklılıkları raporla.

Testler çalıştırılmadan başarılı sonuç raporlama.

### 13. Kapsam Sınırları

Bu aşamada yalnızca kullanıcı tablosunu, ilgili
yapılandırmaları ve veritabanı entegrasyon testlerini
oluştur.

Aşağıdaki bileşenleri henüz geliştirme.

- Entity
- Repository
- Service
- Controller
- DTO
- JWT servisleri
- Kullanıcı arayüzü
- Diğer veritabanı tabloları

Sonraki geliştirme aşamalarını ilgili promptlar
üzerinden gerçekleştir.