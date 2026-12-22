# 01 – Proje Analizi ve Planlama Promptları

Bu belgede proje analiz sürecinde gerçekleştirilen
çalışmalar geriye dönük olarak yeniden kullanılabilir
promptlar şeklinde düzenlenmiştir.

## P-1.1 – Proje Kapsamının Belirlenmesi

Üniversite kampüslerinde kayıp ve bulunan eşyaların
yönetilmesini sağlayan BulTeslim isimli bir web
uygulaması tasarla.

Uygulama Yazılım Doğrulama ve Geçerleme dersi
kapsamında geliştirilecektir.

Projenin temel amacı test otomasyonu ve CI/CD
süreçlerinin uçtan uca uygulanmasıdır.

Sistemde üç farklı kullanıcı rolü bulunmalıdır.

- STUDENT
- STAFF
- ADMIN

Öğrenciler kayıp ve bulunan eşya ilanları
oluşturabilmeli, ilanları inceleyebilmeli ve
teslim talebinde bulunabilmelidir.

Görevliler bulunan eşyaları teslim alabilmeli,
sahiplik açıklamalarını değerlendirebilmeli ve
fiziksel teslim işlemlerini gerçekleştirebilmelidir.

Yöneticiler kullanıcı hesaplarını, kullanıcı
rollerini ve sistem kayıtlarını yönetebilmelidir.

Projenin amacını, kapsamını, hedef kitlesini,
temel özelliklerini ve kapsam dışı özelliklerini
tanımlayan bir Markdown belgesi oluştur.

Beklenen çıktı

docs/01-proje-kapsami.md

## P-1.2 – Fonksiyonel Gereksinimlerin Hazırlanması

BulTeslim uygulamasının fonksiyonel gereksinimlerini
ayrıntılı ve test edilebilir şekilde tanımla.

Her gereksinime benzersiz bir FR kodu ve öncelik
seviyesi ata.

Aşağıdaki modülleri kapsa.

- Kimlik doğrulama ve yetkilendirme
- Kullanıcı yönetimi
- Kayıp ve bulunan eşya ilanları
- Arama ve filtreleme
- Teslim talebi yönetimi
- Fiziksel teslim yönetimi
- Sistem kayıtları ve denetim
- Test otomasyonu
- CI/CD süreçleri
- Yapay zekâ destekli test ajanı

Olumlu ve olumsuz kullanıcı senaryolarını dikkate al.

Gereksinimlerin ilerleyen aşamalarda test
senaryolarıyla ilişkilendirilebilmesini sağla.

Beklenen çıktı

docs/02-fonksiyonel-gereksinimler.md

## P-1.3 – Fonksiyonel Olmayan Gereksinimler

BulTeslim uygulaması için ölçülebilir ve
doğrulanabilir kalite gereksinimleri oluştur.

Her gereksinime benzersiz bir NFR kodu ata.

Aşağıdaki kalite özelliklerini kapsa.

- Güvenlik
- Performans
- Kullanılabilirlik
- Güvenilirlik
- Veri bütünlüğü
- Sürdürülebilirlik
- Test edilebilirlik
- Gizlilik
- CI/CD
- Yapay zekâ destekli test güvenliği

Kritik servis sınıfları için en az yüzde 80 satır
ve yüzde 70 dal kapsama hedefi belirle.

Performans testlerinde en az 1000 örnek ilan ve
20 eş zamanlı sanal kullanıcı kullanılmasını planla.

Her kalite gereksinimi grubunun hangi yöntemlerle
doğrulanacağını açıkla.

Beklenen çıktı

docs/03-fonksiyonel-olmayan-gereksinimler.md

## P-1.4 – Teknik Mimarinin Tasarlanması

BulTeslim uygulamasını özellik bazlı paketleme
yaklaşımını kullanan modüler monolit mimarisiyle
tasarla.

Aşağıdaki teknolojileri kullan.

- Java 17
- Spring Boot
- Maven
- Spring Web MVC
- Spring Data JPA
- Spring Security
- JWT
- PostgreSQL
- Flyway
- Docker
- Docker Compose
- HTML
- CSS
- JavaScript
- Fetch API
- JUnit
- Mockito
- Selenium
- Testcontainers
- JaCoCo
- GitHub Actions

Backend içerisinde Controller, Service, Repository,
Entity ve DTO bileşenlerinin sorumluluklarını açıkla.

Web arayüzünü HTML, CSS ve JavaScript ile geliştirilecek
şekilde planla.

Frontend dosyalarını Spring Boot static kaynakları
altında konumlandır.

Merkezi hata yönetimi, yetkilendirme, ortam
değişkenleri ve uygulama yapılandırmasını açıkla.

Beklenen çıktı

docs/04-teknik-mimari.md

## P-1.5 – Veritabanı Tasarımı

BulTeslim uygulaması için PostgreSQL tabanlı
ilişkisel bir veritabanı tasarla.

Aşağıdaki tabloları değerlendir.

- users
- categories
- locations
- items
- item_photos
- claims
- item_receipts
- deliveries
- audit_logs
- revoked_tokens

Her tablo için alanları, veri tiplerini, birincil
anahtarları, yabancı anahtarları ve benzersizlik
kısıtlamalarını tanımla.

Aynı eşya için birden fazla teslim işleminin
gerçekleştirilmesini engelleyecek veri bütünlüğü
kurallarını belirle.

Eş zamanlı işlemleri, transaction yönetimini ve
geçmiş kayıtların korunmasını dikkate al.

Veritabanı değişikliklerini Flyway migration
dosyalarıyla yönetilecek şekilde planla.

Beklenen çıktı

docs/05-veritabani-tasarimi.md

## P-1.6 – İş Kurallarının Tanımlanması

BulTeslim uygulamasındaki iş kurallarını benzersiz
BR kodlarıyla tanımla.

Aşağıdaki durumları ayrıntılı olarak ele al.

- Kullanıcı kayıt ve giriş kuralları
- Rol bazlı erişim kontrolleri
- İlan oluşturma ve güncelleme
- İlan sahipliği
- İlan durum geçişleri
- Teslim talebi oluşturma
- Sahiplik doğrulama
- Talep onaylama ve reddetme
- Fiziksel teslim işlemleri
- Eş zamanlı işlem yönetimi
- Denetim kayıtları

Öğrencinin kendi ilanına teslim talebi
oluşturmasını engelle.

Aynı öğrenci için aynı ilana birden fazla aktif
talep oluşturulmasını engelle.

Bir eşya için yalnızca bir talebin onaylanmasına
izin ver.

Bir talep onaylandığında diğer bekleyen taleplerin
otomatik olarak gerekçeli biçimde reddedilmesini sağla.

Kayıp eşya birimine bırakılmamış eşyanın teslim
talebinin onaylanmasını engelle.

Geçerli ve geçersiz durum geçişlerini açıkla.

Beklenen çıktı

docs/06-is-kurallari.md

## P-1.7 – Test Stratejisinin Oluşturulması

BulTeslim uygulaması için kapsamlı bir yazılım
test stratejisi hazırla.

Aşağıdaki test seviyelerini planla.

- Birim testleri
- Entegrasyon testleri
- REST API testleri
- Veritabanı testleri
- Uçtan uca testler
- Yetkilendirme testleri
- Eş zamanlılık testleri
- Performans testleri
- Yapay zekâ destekli testler

JUnit, Mockito, AssertJ, Testcontainers, Selenium,
JaCoCo ve Apache JMeter araçlarının projedeki
sorumluluklarını tanımla.

Test verilerinin hazırlanmasını, test ortamlarının
izolasyonunu, test raporlamasını ve gereksinim
izlenebilirliğini açıkla.

Sınır değer analizi, eşdeğer bölümlendirme,
karar tablosu ve durum geçişi test tekniklerinin
uygulanabileceği senaryoları belirle.

Beklenen çıktı

docs/07-test-stratejisi.md

## P-1.8 – CI/CD Sürecinin Planlanması

BulTeslim uygulaması için GitHub Actions tabanlı
bir CI/CD süreci tasarla.

Geliştirme süreci doğrudan main dalı üzerinden
yürütülecektir.

Pipeline aşağıdaki aşamaları içermelidir.

1. Code Commit ve Push
2. Build
3. Unit Test
4. Integration Test
5. E2E Test
6. AI Agent Test
7. Deploy
8. Health Check

Her zorunlu aşama bir önceki aşamanın başarılı
olmasına bağlı olmalıdır.

Başarısız testler dağıtım işlemini engellemelidir.

Test sonuçları ve hata raporları artifact olarak
saklanmalıdır.

Gizli bilgiler GitHub Actions Secrets üzerinden
yönetilmelidir.

Docker tabanlı dağıtım ve dağıtım sonrası otomatik
sağlık kontrolü planlanmalıdır.

Beklenen çıktı

docs/08-ci-cd.md

## P-1.9 – Yapay Zekâ Destekli Test Ajanı

BulTeslim uygulamasının test süreçlerinde aktif
rol alacak bir yapay zekâ test ajanı tasarla.

Test ajanı Python ile geliştirilecektir.

Ücretsiz bir LLM servisi veya yerel olarak
çalıştırılabilen bir model kullanılabilmelidir.

Test ajanı aşağıdaki görevleri gerçekleştirmelidir.

- Fonksiyonel gereksinimleri analiz etmek
- Mevcut testleri incelemek
- Eksik test durumlarını belirlemek
- Yeni test senaryoları üretmek
- Üretilen senaryoları doğrulamak
- REST API üzerinden testleri çalıştırmak
- Beklenen ve gerçekleşen sonuçları karşılaştırmak
- Başarısız testleri analiz etmek
- Test sonuçlarını raporlamak

Senaryo doğrulaması için Pydantic kullan.

LLM tarafından üretilen terminal komutlarının veya
kaynak kodlarının doğrudan çalıştırılmasına izin verme.

Test sonuçlarını JSON ve Markdown formatlarında
raporlayacak bir yapı planla.

Beklenen çıktı

docs/09-ai-test-agenti.md

## P-1.10 – Geliştirme Planının Hazırlanması

BulTeslim uygulaması için artımlı bir geliştirme
planı oluştur.

Her aşamada geliştirilecek özellikleri, uygulanacak
testleri ve tamamlanma kriterlerini tanımla.

Geliştirme sırasını aşağıdaki şekilde planla.

1. Gereksinim analizi
2. Proje altyapısı
3. Kimlik doğrulama ve kullanıcı yönetimi
4. İlan yönetimi
5. Arama ve filtreleme
6. Teslim talebi yönetimi
7. Fiziksel teslim yönetimi
8. Denetim kayıtları
9. Web kullanıcı arayüzü
10. Test otomasyonu
11. Yapay zekâ destekli test ajanı
12. CI/CD entegrasyonu
13. Dağıtım
14. Son kontroller ve proje teslimi

Her geliştirme aşamasında ilgili testlerin
yazılmasını ve anlamlı Git commit mesajlarının
kullanılmasını sağla.

Beklenen çıktı

docs/10-gelistirme-plani.md