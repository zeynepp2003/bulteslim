# 03 – Fonksiyonel Olmayan Gereksinimler

## 1. Amaç

Bu belge, BulTeslim uygulamasının güvenlik, performans,
kullanılabilirlik, güvenilirlik, sürdürülebilirlik ve
test edilebilirlik açısından karşılaması gereken kalite
gereksinimlerini tanımlamaktadır.

Her gereksinim benzersiz bir NFR (Non-Functional Requirement)
kodu ile tanımlanmıştır.

Belirtilen sayısal değerler proje kapsamında belirlenen
hedeflerdir. Gerçekleşen değerler test ve ölçüm sonuçları
üzerinden raporlanacaktır.

## 2. Güvenlik Gereksinimleri

### NFR-01 – Parola Güvenliği

Kullanıcı parolaları BCrypt kullanılarak tek yönlü olarak
özetlenmelidir.

### NFR-02 – Parolaların Saklanması

Kullanıcı parolaları veritabanında açık metin olarak
saklanmamalıdır.

### NFR-03 – JWT Geçerlilik Süresi

JWT erişim belirteçlerinin geçerlilik süresi en fazla
60 dakika olmalıdır.

### NFR-04 – Erişim Belirteci Doğrulaması

Süresi dolmuş veya geçersiz erişim belirteçleri
reddedilmelidir.

### NFR-05 – Yetkilendirme Kontrolü

Yetkilendirme kontrolleri sunucu tarafında
gerçekleştirilmelidir.

### NFR-06 – Gizli Bilgilerin Korunması

Veritabanı parolaları, JWT anahtarları ve API anahtarları
kaynak kod içerisinde tutulmamalıdır.

### NFR-07 – Hassas Yapılandırma Yönetimi

Hassas yapılandırma değerleri ortam değişkenleri veya
güvenli gizli bilgi yönetimi mekanizmaları üzerinden
sağlanmalıdır.

### NFR-08 – Girdi Doğrulama

Kullanıcı girdileri sunucu tarafında doğrulanmalıdır.

### NFR-09 – Güvenli Hata Mesajları

Hata mesajları kullanıcıya sistemin teknik ayrıntılarını
ve hassas bilgileri göstermemelidir.

### NFR-10 – Güvenli İletişim

Canlı ortamda istemci ve sunucu arasındaki iletişim
HTTPS üzerinden gerçekleştirilmelidir.

### NFR-11 – API Yanıtlarının Güvenliği

API yanıtlarında parola özetleri ve gizli yapılandırma
bilgileri bulunmamalıdır.

### NFR-12 – Dosya Yükleme Güvenliği

Fotoğraf yükleme işlemlerinde dosya boyutu, dosya türü
ve gerçek dosya içeriği doğrulanmalıdır.

## 3. Performans Gereksinimleri

### NFR-13 – API Yanıt Süresi

Temel API isteklerinin en az %95'i tanımlanan performans
test ortamında 2 saniye içerisinde tamamlanmalıdır.

### NFR-14 – Arama ve Filtreleme Performansı

İlan arama ve filtreleme isteklerinin en az %95'i
3 saniye içerisinde tamamlanmalıdır.

### NFR-15 – Sayfalama

İlan listeleme işlemlerinde sayfalama kullanılmalıdır.

### NFR-16 – Sayfa Boyutu

Varsayılan ilan listeleme sayfa boyutu 20 kayıt olmalıdır.

### NFR-17 – Eş Zamanlı Kullanıcı Desteği

Sistem en az 20 eş zamanlı kullanıcıyla gerçekleştirilen
performans testinde beklenmeyen sunucu hatası
üretmemelidir.

### Performans Testi Koşulları

Performans ölçümleri aşağıdaki başlangıç koşulları
üzerinden gerçekleştirilecektir.

- En az 1.000 örnek ilan kaydı
- 20 eş zamanlı sanal kullanıcı
- 1 dakika hazırlık süresi
- 5 dakika ölçüm süresi
- Yerel veya izole test ortamı

Fotoğraf aktarımı, harici LLM çağrıları ve uygulamanın
ilk başlatılma süresi temel API yanıt süresi ölçümlerine
dahil edilmeyecektir.

Test ortamının donanım ve yazılım özellikleri sonuç
raporunda belirtilecektir.

## 4. Kullanılabilirlik Gereksinimleri

### NFR-18 – Dil Desteği

Kullanıcı arayüzü Türkçe olarak sunulmalıdır.

### NFR-19 – Ekran Uyumluluğu

Arayüz masaüstü, tablet ve mobil ekran boyutlarına
uyum sağlamalıdır.

### NFR-20 – Zorunlu Alanların Gösterimi

Formlarda zorunlu alanlar açıkça belirtilmelidir.

### NFR-21 – Kullanıcı Geri Bildirimi

Kullanıcıya başarılı ve başarısız işlemler için
anlaşılır geri bildirim sağlanmalıdır.

### NFR-22 – Form Hatalarının Gösterimi

Doğrulama hataları ilgili form alanlarıyla
ilişkilendirilmelidir.

### NFR-23 – Durum Bilgilerinin Gösterimi

İlan ve talep durumları metinlerle ve görsel
göstergelerle ifade edilmelidir.

### NFR-24 – Klavye Erişilebilirliği

Temel kullanıcı işlemleri klavye ile
gerçekleştirilebilmelidir.

### NFR-25 – Boş Veri Durumları

Veri bulunmayan ekranlarda açıklayıcı bilgilendirme
mesajları gösterilmelidir.

## 5. Güvenilirlik ve Veri Bütünlüğü

### NFR-26 – Transaction Yönetimi

Birden fazla tabloyu etkileyen kritik işlemler
transaction içerisinde gerçekleştirilmelidir.

### NFR-27 – İşlem Geri Alma

Başarısız işlemlerde veritabanında kısmi değişiklik
bırakılmamalıdır.

### NFR-28 – Referans Bütünlüğü

Tablolar arasındaki referans bütünlüğü foreign key
kısıtlamalarıyla korunmalıdır.

### NFR-29 – Benzersizlik Kontrolü

Benzersiz olması gereken alanlar veritabanı
seviyesinde de korunmalıdır.

### NFR-30 – Eş Zamanlı Onay Kontrolü

Eş zamanlı talep onaylama işlemlerinde aynı eşya
için birden fazla onay oluşmamalıdır.

### NFR-31 – Teslim Kaydı Bütünlüğü

Aynı eşya için birden fazla fiziksel teslim kaydı
oluşturulamamalıdır.

### NFR-32 – Geçmiş Kayıtların Korunması

Geçmiş teslim ve denetim kayıtları ilişkili ilan
kaldırıldığında korunmalıdır.

### NFR-33 – Tarih ve Saat Tutarlılığı

Tarih ve saat bilgileri tutarlı bir zaman standardı
kullanılarak saklanmalıdır.

## 6. Sürdürülebilirlik ve Bakım Kolaylığı

### NFR-34 – Modüler Paket Yapısı

Kaynak kod özellik bazlı modüler paket yapısı
kullanılarak düzenlenmelidir.

### NFR-35 – İş Kurallarının Yönetimi

İş kuralları servis katmanında yönetilmelidir.

### NFR-36 – Veri Erişim Katmanı

Veritabanı erişim işlemleri repository katmanında
gerçekleştirilmelidir.

### NFR-37 – Veri Transfer Nesneleri

API istek ve yanıtlarında uygun DTO sınıfları
kullanılmalıdır.

### NFR-38 – Merkezi Hata Yönetimi

Uygulama hataları merkezi bir hata yönetimi
mekanizmasıyla ele alınmalıdır.

### NFR-39 – Bağımlılık Yönetimi

Bağımlılıklar Maven üzerinden yönetilmelidir.

### NFR-40 – Veritabanı Sürüm Yönetimi

Veritabanı şema değişiklikleri sürümlendirilmiş
migration dosyalarıyla yönetilmelidir.

### NFR-41 – Proje Dokümantasyonu

Kurulum, çalıştırma ve test adımları proje
dokümantasyonunda açıklanmalıdır.

### NFR-42 – Kaynak Kod Sürüm Yönetimi

Kaynak kod ve proje belgeleri Git üzerinden
sürümlendirilmelidir.

## 7. Test Edilebilirlik Gereksinimleri

### NFR-43 – Test Bağımsızlığı

Birim testleri birbirinden bağımsız çalışabilmelidir.

### NFR-44 – Veritabanından Bağımsız Birim Testleri

Birim testleri gerçek veritabanı bağlantısına
ihtiyaç duymamalıdır.

### NFR-45 – Harici Bağımlılıkların İzolasyonu

Harici bağımlılıklar birim testlerinde gerektiğinde
test doubles kullanılarak izole edilmelidir.

### NFR-46 – Test Veritabanı

Entegrasyon testleri üretim veritabanından bağımsız
bir test veritabanı kullanmalıdır.

### NFR-47 – Test Sonuçlarının Tutarlılığı

Testler çalıştırılma sırasından bağımsız olarak aynı
koşullarda tutarlı sonuçlar üretmelidir.

### NFR-48 – Test Verilerinin Yönetimi

Test verileri her test için kontrollü biçimde
hazırlanmalı ve temizlenmelidir.

### NFR-49 – Selenium Bekleme Yönetimi

Selenium testlerinde sabit bekleme süreleri yerine
koşula bağlı beklemeler kullanılmalıdır.

### NFR-50 – Gereksinim İzlenebilirliği

Test senaryoları ilgili fonksiyonel gereksinim
kodlarıyla ilişkilendirilmelidir.

### NFR-51 – Satır Kapsama Oranı

Kritik servis sınıflarında en az %80 satır kapsama
oranı hedeflenmelidir.

### NFR-52 – Dal Kapsama Oranı

Kritik servis sınıflarında en az %70 dal kapsama
oranı hedeflenmelidir.

### NFR-53 – Kod Kapsama Analizi

Kod kapsama sonuçları JaCoCo ile ölçülerek
raporlanmalıdır.

### NFR-54 – Başarısız Testlerin Görüntülenmesi

Başarısız Selenium testlerinde ekran görüntüsü
alınmalıdır.

### NFR-55 – Test Sonuçlarının Raporlanması

Test sonuçları otomatik olarak okunabilir raporlar
halinde oluşturulmalıdır.

## 8. CI/CD ve Dağıtım Gereksinimleri

### NFR-56 – CI/CD Yapılandırma Yönetimi

CI/CD yapılandırmaları sürüm kontrol sistemi
içerisinde tutulmalıdır.

### NFR-57 – Süreç Otomasyonu

Pipeline aşamaları manuel müdahale gerektirmeden
çalışabilmelidir.

### NFR-58 – Dağıtım Koşulları

Dağıtım işlemi yalnızca tüm zorunlu kontrolleri
geçen ana dal sürümleri için gerçekleştirilmelidir.

### NFR-59 – Test Raporlarının Saklanması

Test raporları en az 7 gün boyunca erişilebilir
olmalıdır.

### NFR-60 – CI/CD Gizli Bilgi Yönetimi

Pipeline içerisinde kullanılan gizli bilgiler
GitHub Actions Secrets veya eşdeğer güvenli
mekanizmalarla yönetilmelidir.

### NFR-61 – Tekrar Oluşturulabilir Ortam

Uygulama Docker kullanılarak tekrar oluşturulabilir
ve çalıştırılabilir olmalıdır.

### NFR-62 – Sürüm İzlenebilirliği

Dağıtılan sürüm ilgili Git commit bilgisiyle
ilişkilendirilebilmelidir.

### NFR-63 – Dağıtım Sonrası Sağlık Kontrolü

Dağıtım sonrasında uygulamanın sağlık kontrolü
otomatik olarak gerçekleştirilmelidir.

## 9. Yapay Zekâ Destekli Test Süreci

### NFR-64 – AI Agent Test Ortamı

AI Agent üretim ortamından bağımsız bir test
ortamında çalışmalıdır.

### NFR-65 – LLM Veri Gizliliği

LLM servisine gerçek kullanıcı bilgileri, parolalar
ve gizli anahtarlar gönderilmemelidir.

### NFR-66 – Test Senaryosu Doğrulaması

AI Agent tarafından oluşturulan test senaryoları
çalıştırılmadan önce tanımlanan veri şemasına
göre doğrulanmalıdır.

### NFR-67 – AI Agent Yetki Sınırları

AI Agent yalnızca önceden izin verilen test
işlemlerini gerçekleştirebilmelidir.

### NFR-68 – Yapay Zekâ Çıktılarının Güvenliği

LLM tarafından üretilen kaynak kod veya terminal
komutları doğrudan çalıştırılmamalıdır.

### NFR-69 – AI Agent Raporlama Formatı

AI Agent test sonuçları makine tarafından okunabilir
JSON ve kullanıcı tarafından okunabilir Markdown
formatında raporlanmalıdır.

### NFR-70 – Hata Sınıflandırması

LLM servis hataları ile doğrulanmış uygulama hataları
raporlarda ayrı olarak gösterilmelidir.

### NFR-71 – Tamamlanamayan Testlerin Yönetimi

AI Agent aşamasının tamamlanamaması başarılı test
sonucu olarak değerlendirilmemelidir.

### NFR-72 – Test Sonuçlarının Doğrulanması

Testlerin başarılı veya başarısız olduğuna ilişkin
nihai karar önceden tanımlanmış doğrulama kurallarına
dayanmalıdır.

## 10. Gizlilik Gereksinimleri

### NFR-73 – Kişisel İletişim Bilgilerinin Korunması

İlanlarda kullanıcıların kişisel iletişim bilgileri
herkese açık olarak gösterilmemelidir.

### NFR-74 – Sahiplik Bilgilerinin Gizliliği

Sahiplik doğrulama açıklamalarına yalnızca ilgili
talep sahibi ve yetkili görevliler erişebilmelidir.

### NFR-75 – Log Güvenliği

Uygulama loglarında parolalar, JWT bilgileri ve
hassas kişisel veriler bulunmamalıdır.

### NFR-76 – Test Verilerinin Gizliliği

Test ve sunum ortamlarında sentetik kullanıcı
verileri kullanılmalıdır.

### NFR-77 – Veri Minimizasyonu

Sistemde yalnızca iş süreçleri için gerekli kişisel
bilgiler tutulmalıdır.

## 11. Doğrulama Yöntemleri

Fonksiyonel olmayan gereksinimler aşağıdaki yöntemlerle
doğrulanacaktır.

### 11.1. Güvenlik

API testleri, yetkilendirme testleri ve kaynak kod
incelemeleri gerçekleştirilecektir.

### 11.2. Performans

Yük testleri ve yanıt süresi ölçümleri
gerçekleştirilecektir.

### 11.3. Kullanılabilirlik

Selenium testleri ve manuel kullanıcı arayüzü
incelemeleri gerçekleştirilecektir.

### 11.4. Veri Bütünlüğü

Veritabanı entegrasyon testleri ve eş zamanlılık
testleri uygulanacaktır.

### 11.5. Sürdürülebilirlik

Kaynak kod ve yazılım mimarisi incelenerek belirlenen
standartlara uygunluk değerlendirilecektir.

### 11.6. Test Edilebilirlik

JUnit ve Mockito kullanılarak geliştirilen testler
çalıştırılacak ve JaCoCo kapsama raporları
incelenecektir.

### 11.7. CI/CD

GitHub Actions çalışma kayıtları, pipeline sonuçları
ve dağıtım raporları incelenecektir.

### 11.8. Yapay Zekâ Destekli Testler

AI Agent tarafından oluşturulan senaryoların
doğruluğu ve test yürütme raporları incelenecektir.

### 11.9. Gizlilik

API yanıtları, erişim kontrolleri ve uygulama
logları incelenecektir.

## 12. Kalite Hedeflerinin Değerlendirilmesi

Belirlenen kalite hedeflerinin karşılanma durumu
test aşamalarında ölçülecek ve raporlanacaktır.

Karşılanamayan hedefler, ilgili gerekçeler ve iyileştirme
önerileriyle birlikte dokümante edilecektir.