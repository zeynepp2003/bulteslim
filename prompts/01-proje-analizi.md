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

## P-1.11 – Gereksinimlerin Detaylandırılması ve Standartlaştırılması

BulTeslim projesinin analiz ve planlama belgelerini,
gerçekleştirilen yeniden üretilebilirlik değerlendirmesi
sonucunda aşağıdaki kurallara göre detaylandır.

Daha önce tanımlanan proje kapsamını, kullanıcı
rollerini, teknolojileri ve mimari kararları koru.

Gereksinim kodlarının farklı belgelerde aynı anlamı
ifade etmesini sağla.

### 1. Dokümantasyon Standartları

Tüm belgeleri Türkçe ve Markdown formatında hazırla.

Akademik, anlaşılır ve teknik bir anlatım kullan.

Her belgeye numaralandırılmış bir ana başlık ve
amaç bölümü ekle.

Bölümleri ve alt bölümleri numaralandır.

Gereksinimleri Markdown tabloları kullanmadan,
her gereksinim için ayrı bir üçüncü seviye başlık
oluşturarak tanımla.

Her gereksinimin altında ilgili sistem davranışını
açıklayan, doğrulanabilir ve test edilebilir bir
açıklama bulunmalıdır.

Gereksinim kodlarını atlama, tekrarlama veya
farklı bir gereksinim için yeniden kullanma.

### 2. Fonksiyonel Gereksinimler

docs/02-fonksiyonel-gereksinimler.md dosyasında
toplam 105 fonksiyonel gereksinim tanımla.

Gereksinimleri aşağıdaki kod aralıklarına ve
modüllere göre düzenle.

- FR-01 ile FR-10 – Kimlik doğrulama ve yetkilendirme
- FR-11 ile FR-18 – Kullanıcı yönetimi
- FR-19 ile FR-35 – Eşya ve ilan yönetimi
- FR-36 ile FR-44 – Arama ve filtreleme
- FR-45 ile FR-64 – Teslim talebi yönetimi
- FR-65 ile FR-77 – Fiziksel teslim yönetimi
- FR-78 ile FR-84 – Sistem kayıtları ve denetim
- FR-85 ile FR-95 – Test otomasyonu ve CI/CD
- FR-96 ile FR-105 – Yapay zekâ destekli test ajanı

Her fonksiyonel gereksinim aşağıdaki bilgileri
içermelidir.

- Gereksinim kodu
- Gereksinim başlığı
- Gereksinim açıklaması
- Öncelik seviyesi

Örnek gereksinim biçimi

### FR-01 – Kullanıcı Kaydı

Sistem, öğrencilerin ad, soyad, e-posta ve parola
bilgileriyle kayıt olmasını sağlamalıdır.

**Öncelik:** Yüksek

Aşağıdaki gereksinimlerin öncelik seviyesini
Orta olarak belirle.

- FR-12
- FR-13
- FR-22
- FR-35
- FR-39
- FR-41
- FR-43
- FR-44
- FR-58
- FR-75
- FR-76
- FR-78
- FR-79
- FR-80
- FR-83

Diğer fonksiyonel gereksinimlerin öncelik
seviyesini Yüksek olarak belirle.

Toplam 90 yüksek öncelikli ve 15 orta öncelikli
gereksinim bulunmalıdır.

Belgenin sonunda gereksinim izlenebilirliği
bölümüne yer ver.

### 3. Fonksiyonel Olmayan Gereksinimler

docs/03-fonksiyonel-olmayan-gereksinimler.md
dosyasında toplam 77 fonksiyonel olmayan
gereksinim tanımla.

Aşağıdaki kod dağılımını kullan.

- NFR-01 ile NFR-12 – Güvenlik
- NFR-13 ile NFR-17 – Performans
- NFR-18 ile NFR-25 – Kullanılabilirlik
- NFR-26 ile NFR-33 – Güvenilirlik ve veri bütünlüğü
- NFR-34 ile NFR-42 – Sürdürülebilirlik ve bakım kolaylığı
- NFR-43 ile NFR-55 – Test edilebilirlik
- NFR-56 ile NFR-63 – CI/CD ve dağıtım
- NFR-64 ile NFR-72 – Yapay zekâ destekli test süreci
- NFR-73 ile NFR-77 – Gizlilik

Aşağıdaki ölçülebilir kalite hedeflerini kullan.

- JWT geçerlilik süresi en fazla 60 dakika
- Temel API isteklerinin yüzde 95'i en fazla 2 saniye
- Arama isteklerinin yüzde 95'i en fazla 3 saniye
- Varsayılan sayfa boyutu 20 kayıt
- En az 1000 örnek ilan
- 20 eş zamanlı sanal kullanıcı
- 1 dakika hazırlık süresi
- 5 dakika performans ölçüm süresi
- Kritik servislerde en az yüzde 80 satır kapsamı
- Kritik servislerde en az yüzde 70 dal kapsamı
- Test raporları için en az 7 gün saklama süresi

Performans ve kod kapsama değerlerini proje hedefi
olarak tanımla.

Gerçek ölçüm yapılmadan bu hedeflerin başarıyla
karşılandığını ifade etme.

Belgenin sonunda doğrulama yöntemleri ve kalite
hedeflerinin değerlendirilmesi bölümleri bulunmalıdır.

### 4. İş Kuralları

docs/06-is-kurallari.md dosyasında toplam 94
iş kuralı tanımla.

İş kurallarını aşağıdaki kod aralıklarına göre
düzenle.

- BR-01 ile BR-07 – Kullanıcı kayıt kuralları
- BR-08 ile BR-17 – Kimlik doğrulama ve yetkilendirme
- BR-18 ile BR-28 – İlan oluşturma
- BR-29 ile BR-33 – Fotoğraf yükleme
- BR-34 ile BR-41 – İlan güncelleme ve kaldırma
- BR-42 ile BR-47 – Arama ve filtreleme
- BR-48 ile BR-52 – Eşyanın görevliye teslim edilmesi
- BR-53 ile BR-62 – Teslim talebi oluşturma
- BR-63 ile BR-74 – Teslim talebi değerlendirme
- BR-75 ile BR-82 – Fiziksel teslim
- BR-83 ile BR-89 – Veri bütünlüğü ve eş zamanlılık
- BR-90 ile BR-94 – Denetim ve kayıt

Her iş kuralına benzersiz bir kod, açıklayıcı
bir başlık ve uygulanma koşullarını içeren
bir açıklama ekle.

İlgili durumlarda geçerli ve geçersiz işlemleri,
yetki kontrollerini, sınır değerlerini ve hata
durumlarını açıkla.

İş kurallarının servis katmanında uygulanmasını,
gerekli bütünlük kurallarının veritabanı
kısıtlamalarıyla desteklenmesini planla.

### 5. Belgeler Arası Tutarlılık

Aşağıdaki belgelerin birbirleriyle tutarlı
olmasını sağla.

- docs/01-proje-kapsami.md
- docs/02-fonksiyonel-gereksinimler.md
- docs/03-fonksiyonel-olmayan-gereksinimler.md
- docs/04-teknik-mimari.md
- docs/05-veritabani-tasarimi.md
- docs/06-is-kurallari.md
- docs/07-test-stratejisi.md
- docs/08-ci-cd.md
- docs/09-ai-test-agenti.md
- docs/10-gelistirme-plani.md

Aynı kullanıcı rolü, veritabanı tablosu,
durum değeri ve gereksinim kodu bütün belgelerde
aynı anlamda kullanılmalıdır.

Geliştirme sürecini doğrudan main dalı üzerinden
yürütülecek şekilde tanımla.

Her geliştirme aşamasında ilgili testlerin
hazırlanmasını ve çalıştırılmasını planla.

### 6. Dokümantasyon Doğrulaması

Belgeleri oluşturduktan sonra aşağıdaki
kontrolleri gerçekleştir.

- Toplam 10 proje belgesi bulunmalıdır.
- 105 fonksiyonel gereksinim bulunmalıdır.
- 77 fonksiyonel olmayan gereksinim bulunmalıdır.
- 94 iş kuralı bulunmalıdır.
- Gereksinim kodlarında eksiklik bulunmamalıdır.
- Gereksinim kodlarında tekrar bulunmamalıdır.
- Modül ve gereksinim kodu dağılımları korunmalıdır.
- Fonksiyonel gereksinimlerin öncelikleri belirtilmelidir.
- Belgeler arasında tutarsızlık bulunmamalıdır.

Tespit edilen eksiklikleri ve tutarsızlıkları
raporla ve düzelt.

Bu aşamada yalnızca analiz ve planlama belgelerini
oluştur. Uygulama kaynak kodlarını geliştirmeye
başlama.

## P-1.12 – Gereksinim Kodlarının ve Başlıklarının Eşleştirilmesi

Yeniden üretilebilirlik değerlendirmesinde belirlenen
kod eşleştirme farklılıklarını gidermek amacıyla
aşağıdaki gereksinim kodlarını ve başlıklarını kullan.

Her kodu yalnızca karşısında belirtilen gereksinim
veya iş kuralı için kullan.

Kodların sırasını ve anlamını değiştirme.
Her başlık için ayrıntılı, doğrulanabilir ve
test edilebilir açıklamalar oluştur.

Test senaryolarını ve izlenebilirlik kayıtlarını
bu kodlarla ilişkilendir.

### Fonksiyonel Gereksinimler

- FR-01 – Kullanıcı Kaydı
- FR-02 – E-posta Benzersizliği
- FR-03 – Varsayılan Kullanıcı Rolü
- FR-04 – Kullanıcı Girişi
- FR-05 – Hatalı Giriş Kontrolü
- FR-06 – Erişim Belirteci Oluşturma
- FR-07 – Oturum Sonlandırma
- FR-08 – Kimlik Doğrulama Kontrolü
- FR-09 – Rol Tabanlı Yetkilendirme
- FR-10 – Pasif Hesap Kontrolü
- FR-11 – Profil Görüntüleme
- FR-12 – Profil Güncelleme
- FR-13 – Parola Değiştirme
- FR-14 – Kullanıcı Listeleme
- FR-15 – Kullanıcı Rolü Atama
- FR-16 – Hesap Durumu Yönetimi
- FR-17 – Kendi Rolünü Değiştirme Kısıtlaması
- FR-18 – Yönetici Hesabının Korunması
- FR-19 – Kayıp Eşya İlanı Oluşturma
- FR-20 – Bulunan Eşya İlanı Oluşturma
- FR-21 – İlan Bilgilerinin Alınması
- FR-22 – Eşya Fotoğrafı Ekleme
- FR-23 – Benzersiz İlan Numarası
- FR-24 – İlan Oluşturma Bilgilerinin Kaydedilmesi
- FR-25 – İlan Listeleme
- FR-26 – İlan Detaylarını Görüntüleme
- FR-27 – Kişisel İlanları Görüntüleme
- FR-28 – İlan Güncelleme
- FR-29 – İlan Kaldırma
- FR-30 – İlan Sahipliği Kontrolü
- FR-31 – Uygunsuz İlanların Kaldırılması
- FR-32 – İlan Durum Değişikliklerinin Kaydedilmesi
- FR-33 – Zorunlu Alan Kontrolü
- FR-34 – Olay Tarihi Doğrulaması
- FR-35 – Kayıp Eşya İlanını Kapatma
- FR-36 – Anahtar Kelime ile Arama
- FR-37 – Kategoriye Göre Filtreleme
- FR-38 – Konuma Göre Filtreleme
- FR-39 – Tarih Aralığına Göre Filtreleme
- FR-40 – İlan Türüne Göre Filtreleme
- FR-41 – İlan Durumuna Göre Filtreleme
- FR-42 – Çoklu Filtreleme
- FR-43 – Filtreleri Temizleme
- FR-44 – Arama Sonucu Bilgilendirmesi
- FR-45 – Teslim Talebi Oluşturma
- FR-46 – Sahiplik Açıklaması
- FR-47 – Kendi İlanına Talep Gönderme Kısıtlaması
- FR-48 – Kayıp İlanlarına Talep Kısıtlaması
- FR-49 – Mükerrer Talep Kontrolü
- FR-50 – Başlangıç Talep Durumu
- FR-51 – Teslim Taleplerini Görüntüleme
- FR-52 – Teslim Talebini İptal Etme
- FR-53 – Teslim Taleplerini Listeleme
- FR-54 – Teslim Talebi Detaylarını İnceleme
- FR-55 – Teslim Talebini Onaylama
- FR-56 – Teslim Talebini Reddetme
- FR-57 – Ret Gerekçesi Kontrolü
- FR-58 – Ret Gerekçesini Görüntüleme
- FR-59 – Tekil Talep Onayı
- FR-60 – Diğer Taleplerin Otomatik Reddedilmesi
- FR-61 – Talep Değerlendirme Bilgilerinin Kaydedilmesi
- FR-62 – Tekrar Değerlendirme Kontrolü
- FR-63 – Teslim Talebi Gizliliği
- FR-64 – Kapalı İlanlara Talep Kısıtlaması
- FR-65 – Eşyanın Birime Teslim Alınması
- FR-66 – Teslim Alma Bilgilerinin Kaydedilmesi
- FR-67 – Eşyanın Birimde Bulunma Kontrolü
- FR-68 – Fiziksel Teslim Bekleyen Talepler
- FR-69 – Fiziksel Teslim İşlemi
- FR-70 – Talep Onayı Kontrolü
- FR-71 – Teslim Bilgilerinin Kaydedilmesi
- FR-72 – İlan Durumunun Güncellenmesi
- FR-73 – Talep Durumunun Güncellenmesi
- FR-74 – Mükerrer Teslim Kontrolü
- FR-75 – Teslim Geçmişini Listeleme
- FR-76 – Kişisel Teslim Geçmişi
- FR-77 – Eş Zamanlı Teslim Kontrolü
- FR-78 – Rol Değişikliklerinin Kaydedilmesi
- FR-79 – Hesap Durumu Değişikliklerinin Kaydedilmesi
- FR-80 – İlan Kaldırma Kayıtları
- FR-81 – Talep Durumu Değişikliklerinin Kaydedilmesi
- FR-82 – Kritik İşlemlerin Kaydedilmesi
- FR-83 – Sistem Kayıtlarını Görüntüleme
- FR-84 – Denetim Kayıtlarının Korunması
- FR-85 – Otomatik Pipeline Tetikleme
- FR-86 – Otomatik Derleme
- FR-87 – Birim Testlerinin Çalıştırılması
- FR-88 – Entegrasyon Testlerinin Çalıştırılması
- FR-89 – Uçtan Uca Testlerin Çalıştırılması
- FR-90 – Kod Kapsama Raporlarının Oluşturulması
- FR-91 – AI Test Ajanının Çalıştırılması
- FR-92 – Test Sonuçlarının Saklanması
- FR-93 – Başarısız Pipeline Kontrolü
- FR-94 – Otomatik Dağıtım
- FR-95 – Dağıtım Sonrası Doğrulama
- FR-96 – Gereksinim Analizi
- FR-97 – Mevcut Testlerin İncelenmesi
- FR-98 – Eksik Test Durumlarının Belirlenmesi
- FR-99 – Test Senaryosu Oluşturma
- FR-100 – Test Senaryolarının Çalıştırılması
- FR-101 – Test Sonuçlarının Karşılaştırılması
- FR-102 – Hata Nedenlerinin Analizi
- FR-103 – Yapay Zekâ Test Raporu
- FR-104 – Başarısız Test Sonuçlarının Bildirilmesi
- FR-105 – Gereksinim ve Test İlişkilendirmesi

### Fonksiyonel Olmayan Gereksinimler

- NFR-01 – Parola Güvenliği
- NFR-02 – Parolaların Saklanması
- NFR-03 – JWT Geçerlilik Süresi
- NFR-04 – Erişim Belirteci Doğrulaması
- NFR-05 – Yetkilendirme Kontrolü
- NFR-06 – Gizli Bilgilerin Korunması
- NFR-07 – Hassas Yapılandırma Yönetimi
- NFR-08 – Girdi Doğrulama
- NFR-09 – Güvenli Hata Mesajları
- NFR-10 – Güvenli İletişim
- NFR-11 – API Yanıtlarının Güvenliği
- NFR-12 – Dosya Yükleme Güvenliği
- NFR-13 – API Yanıt Süresi
- NFR-14 – Arama ve Filtreleme Performansı
- NFR-15 – Sayfalama
- NFR-16 – Sayfa Boyutu
- NFR-17 – Eş Zamanlı Kullanıcı Desteği
- NFR-18 – Dil Desteği
- NFR-19 – Ekran Uyumluluğu
- NFR-20 – Zorunlu Alanların Gösterimi
- NFR-21 – Kullanıcı Geri Bildirimi
- NFR-22 – Form Hatalarının Gösterimi
- NFR-23 – Durum Bilgilerinin Gösterimi
- NFR-24 – Klavye Erişilebilirliği
- NFR-25 – Boş Veri Durumları
- NFR-26 – Transaction Yönetimi
- NFR-27 – İşlem Geri Alma
- NFR-28 – Referans Bütünlüğü
- NFR-29 – Benzersizlik Kontrolü
- NFR-30 – Eş Zamanlı Onay Kontrolü
- NFR-31 – Teslim Kaydı Bütünlüğü
- NFR-32 – Geçmiş Kayıtların Korunması
- NFR-33 – Tarih ve Saat Tutarlılığı
- NFR-34 – Modüler Paket Yapısı
- NFR-35 – İş Kurallarının Yönetimi
- NFR-36 – Veri Erişim Katmanı
- NFR-37 – Veri Transfer Nesneleri
- NFR-38 – Merkezi Hata Yönetimi
- NFR-39 – Bağımlılık Yönetimi
- NFR-40 – Veritabanı Sürüm Yönetimi
- NFR-41 – Proje Dokümantasyonu
- NFR-42 – Kaynak Kod Sürüm Yönetimi
- NFR-43 – Test Bağımsızlığı
- NFR-44 – Veritabanından Bağımsız Birim Testleri
- NFR-45 – Harici Bağımlılıkların İzolasyonu
- NFR-46 – Test Veritabanı
- NFR-47 – Test Sonuçlarının Tutarlılığı
- NFR-48 – Test Verilerinin Yönetimi
- NFR-49 – Selenium Bekleme Yönetimi
- NFR-50 – Gereksinim İzlenebilirliği
- NFR-51 – Satır Kapsama Oranı
- NFR-52 – Dal Kapsama Oranı
- NFR-53 – Kod Kapsama Analizi
- NFR-54 – Başarısız Testlerin Görüntülenmesi
- NFR-55 – Test Sonuçlarının Raporlanması
- NFR-56 – CI/CD Yapılandırma Yönetimi
- NFR-57 – Süreç Otomasyonu
- NFR-58 – Dağıtım Koşulları
- NFR-59 – Test Raporlarının Saklanması
- NFR-60 – CI/CD Gizli Bilgi Yönetimi
- NFR-61 – Tekrar Oluşturulabilir Ortam
- NFR-62 – Sürüm İzlenebilirliği
- NFR-63 – Dağıtım Sonrası Sağlık Kontrolü
- NFR-64 – AI Agent Test Ortamı
- NFR-65 – LLM Veri Gizliliği
- NFR-66 – Test Senaryosu Doğrulaması
- NFR-67 – AI Agent Yetki Sınırları
- NFR-68 – Yapay Zekâ Çıktılarının Güvenliği
- NFR-69 – AI Agent Raporlama Formatı
- NFR-70 – Hata Sınıflandırması
- NFR-71 – Tamamlanamayan Testlerin Yönetimi
- NFR-72 – Test Sonuçlarının Doğrulanması
- NFR-73 – Kişisel İletişim Bilgilerinin Korunması
- NFR-74 – Sahiplik Bilgilerinin Gizliliği
- NFR-75 – Log Güvenliği
- NFR-76 – Test Verilerinin Gizliliği
- NFR-77 – Veri Minimizasyonu

### İş Kuralları

- BR-01 – Zorunlu Kayıt Bilgileri
- BR-02 – Ad ve Soyad Uzunluğu
- BR-03 – E-posta Formatı
- BR-04 – E-posta Benzersizliği
- BR-05 – Parola Kuralları
- BR-06 – Varsayılan Kullanıcı Rolü
- BR-07 – Varsayılan Hesap Durumu
- BR-08 – Giriş Bilgilerinin Doğruluğu
- BR-09 – Hatalı Giriş
- BR-10 – Pasif Hesap Kontrolü
- BR-11 – JWT Geçerlilik Süresi
- BR-12 – Geçersiz Belirteç Kontrolü
- BR-13 – Oturum Sonlandırma
- BR-14 – Rol Tabanlı Erişim
- BR-15 – Parola Değiştirme
- BR-16 – Rol Değiştirme Yetkisi
- BR-17 – Yönetici Hesabının Korunması
- BR-18 – İlan Oluşturma Yetkisi
- BR-19 – Zorunlu İlan Bilgileri
- BR-20 – İlan Başlığı Uzunluğu
- BR-21 – İlan Açıklaması Uzunluğu
- BR-22 – Geçerli İlan Türü
- BR-23 – Olay Tarihi Kontrolü
- BR-24 – Kategori Kontrolü
- BR-25 – Konum Kontrolü
- BR-26 – İlan Numarası Oluşturma
- BR-27 – İlan Sahipliği
- BR-28 – Başlangıç İlan Durumu
- BR-29 – İsteğe Bağlı Fotoğraf
- BR-30 – Maksimum Fotoğraf Sayısı
- BR-31 – Maksimum Dosya Boyutu
- BR-32 – Desteklenen Dosya Türleri
- BR-33 – Fotoğraf Yönetim Yetkisi
- BR-34 – İlan Güncelleme Yetkisi
- BR-35 – İlan Güncelleme Durumu
- BR-36 – Değiştirilemeyen İlan Bilgileri
- BR-37 – İlan Sahibi Tarafından Kaldırma
- BR-38 – Görevli Tarafından İlan Kaldırma
- BR-39 – İlan Kaldırma Gerekçesi
- BR-40 – Kayıp İlanını Kapatma
- BR-41 – Mantıksal Silme
- BR-42 – Anahtar Kelime Araması
- BR-43 – Tarih Aralığı Kontrolü
- BR-44 – Çoklu Filtreleme
- BR-45 – Varsayılan Sayfalama
- BR-46 – İlan Sıralaması
- BR-47 – İlan Görünürlüğü
- BR-48 – Teslim Alma Yetkisi
- BR-49 – Teslim Alma Koşulları
- BR-50 – Teslim Alma Kaydı
- BR-51 – Teslim Alma Sonrası İlan Durumu
- BR-52 – Mükerrer Teslim Alma Kontrolü
- BR-53 – Teslim Talebi Yetkisi
- BR-54 – Teslim Talebine Uygun İlan
- BR-55 – Kendi İlanına Talep Oluşturma
- BR-56 – Kayıp İlanına Talep Oluşturma
- BR-57 – Sahiplik Açıklaması Zorunluluğu
- BR-58 – Mükerrer Teslim Talebi
- BR-59 – Yeniden Teslim Talebi Oluşturma
- BR-60 – Birden Fazla Öğrencinin Talebi
- BR-61 – Başlangıç Talep Durumu
- BR-62 – Teslim Talebi Gizliliği
- BR-63 – Değerlendirme Yetkisi
- BR-64 – Değerlendirilebilir Talep Durumu
- BR-65 – Talep Onaylama Koşulları
- BR-66 – Tekil Talep Onayı
- BR-67 – Diğer Taleplerin Reddedilmesi
- BR-68 – Onay Sonrası Durum Güncellemesi
- BR-69 – Talep Reddetme
- BR-70 – Ret Gerekçesi Zorunluluğu
- BR-71 – Ret Sonrası İlan Durumu
- BR-72 – Değerlendirme Bilgileri
- BR-73 – Teslim Talebi İptali
- BR-74 – Tekrar Değerlendirme Kısıtlaması
- BR-75 – Fiziksel Teslim Yetkisi
- BR-76 – Fiziksel Teslim Koşulları
- BR-77 – Teslim Alan Kişinin Doğrulanması
- BR-78 – Fiziksel Teslim Kaydı
- BR-79 – Teslim Sonrası Durum Güncellemesi
- BR-80 – Mükerrer Teslim Kontrolü
- BR-81 – Teslim Edilen Eşyanın Korunması
- BR-82 – Teslim Geçmişine Erişim
- BR-83 – Transaction Bütünlüğü
- BR-84 – Başarısız İşlemlerin Geri Alınması
- BR-85 – Eş Zamanlı Talep Onayı
- BR-86 – Eş Zamanlı Teslim İşlemi
- BR-87 – Eş Zamanlı Mükerrer Talep
- BR-88 – Güncel Olmayan Veri Kontrolü
- BR-89 – Referans Bütünlüğü
- BR-90 – Kritik İşlemlerin Kaydedilmesi
- BR-91 – Denetim Kaydı İçeriği
- BR-92 – Hassas Bilgilerin Korunması
- BR-93 – Denetim Kayıtlarının Değiştirilememesi
- BR-94 – Denetim Kayıtlarına Erişim

### Doğrulama Kriterleri

Toplam 276 gereksinim ve iş kuralının
kodlarını ve başlıklarını kontrol et.

Eksik, tekrarlanan veya farklı bir anlamda
kullanılan kodları tespit ederek düzelt.

Bu aşamada yalnızca proje belgelerini güncelle.
Uygulama kaynak kodlarını değiştirme.
