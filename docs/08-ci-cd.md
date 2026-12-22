# 08 – CI/CD Süreci ve Otomasyon Altyapısı

## 1. Amaç

Bu belge, BulTeslim uygulamasının kaynak kod yönetimi,
derleme, test, doğrulama, paketleme ve dağıtım
süreçlerinin otomatikleştirilmesi amacıyla oluşturulacak
CI/CD altyapısını tanımlamaktadır.

CI/CD sürecinin temel amacı yazılım değişikliklerinin
erken aşamada doğrulanması, hataların tespit edilmesi
ve yalnızca gerekli kalite kontrollerini başarıyla
tamamlayan sürümlerin dağıtılmasıdır.

Proje kapsamında GitHub Actions tabanlı bir otomasyon
altyapısı oluşturulacaktır.

## 2. CI/CD Kavramları

### 2.1. Continuous Integration (CI)

Sürekli entegrasyon, geliştirilen kod değişikliklerinin
merkezi bir kaynak kod deposuna düzenli olarak
aktarılması ve otomatik kontrollerden geçirilmesi
sürecidir.

BulTeslim uygulamasında sürekli entegrasyon kapsamında
aşağıdaki işlemler gerçekleştirilecektir.

- Kaynak kodun alınması
- Geliştirme ortamının hazırlanması
- Bağımlılıkların yüklenmesi
- Kaynak kodun derlenmesi
- Birim testlerinin çalıştırılması
- Entegrasyon testlerinin çalıştırılması
- Uçtan uca testlerin çalıştırılması
- Yapay zekâ destekli testlerin çalıştırılması
- Kod kapsama analizinin gerçekleştirilmesi
- Test sonuçlarının raporlanması

### 2.2. Continuous Deployment (CD)

Sürekli dağıtım, gerekli doğrulama ve test aşamalarını
başarıyla tamamlayan yazılım sürümlerinin hedef ortama
otomatik olarak dağıtılması sürecidir.

BulTeslim uygulamasında sürekli dağıtım kapsamında
aşağıdaki işlemler gerçekleştirilecektir.

- Uygulamanın paketlenmesi
- Docker image oluşturulması
- Docker image'ın sürümlendirilmesi
- Uygulamanın hedef ortama dağıtılması
- Dağıtım sonrası sağlık kontrolü
- Dağıtım sonucunun raporlanması

## 3. Kullanılacak Teknolojiler

### 3.1. Git

Kaynak kod değişikliklerinin takip edilmesi,
sürümlendirilmesi ve geliştirme geçmişinin
korunması amacıyla kullanılacaktır.

### 3.2. GitHub

Projenin merkezi kaynak kod deposu olarak
kullanılacaktır.

GitHub üzerinden aşağıdaki işlemler yürütülecektir.

- Repository yönetimi
- Commit geçmişinin takibi
- Kaynak kodun sürümlendirilmesi
- Kod değişikliklerinin incelenmesi
- Proje dokümantasyonunun saklanması
- Prompt belgelerinin saklanması
- CI/CD sonuçlarının görüntülenmesi
- Test raporlarının incelenmesi

### 3.3. GitHub Actions

CI/CD pipeline içerisindeki otomasyon işlemlerinin
yönetilmesi amacıyla kullanılacaktır.

GitHub Actions aşağıdaki özellikleri nedeniyle
tercih edilmiştir.

- GitHub ile doğrudan entegrasyon
- YAML tabanlı yapılandırma
- Otomatik workflow tetikleme
- Aşamalar arası bağımlılık tanımlama
- Linux tabanlı çalışma ortamı
- Docker desteği
- Gizli bilgi yönetimi
- Test raporlarının saklanması
- Çalışma geçmişinin görüntülenmesi

### 3.4. Maven

Java uygulamasının derlenmesi, test edilmesi ve
paketlenmesi amacıyla kullanılacaktır.

### 3.5. Docker

Uygulamanın farklı çalışma ortamlarında tutarlı
şekilde çalıştırılabilmesi ve dağıtılması amacıyla
kullanılacaktır.

### 3.6. Testcontainers

Entegrasyon testlerinde izole PostgreSQL
veritabanlarının oluşturulması amacıyla
kullanılacaktır.

### 3.7. Selenium WebDriver

Web arayüzü üzerinden uçtan uca kullanıcı
senaryolarının otomatik olarak çalıştırılması
amacıyla kullanılacaktır.

### 3.8. JaCoCo

Kod kapsama sonuçlarının ölçülmesi ve
raporlanması amacıyla kullanılacaktır.

### 3.9. Python

Yapay zekâ destekli test ajanının yürütülmesi
ve test sonuçlarının analiz edilmesi amacıyla
kullanılacaktır.

### 3.10. Spring Boot Actuator

Dağıtım sonrasında uygulamanın sağlık durumunun
otomatik olarak doğrulanması amacıyla kullanılacaktır.

## 4. Kaynak Kod Yönetimi

### 4.1. Repository Bilgileri

Proje adı BulTeslim olarak belirlenmiştir.

GitHub repository adresi:

https://github.com/zeynepp2003/bulteslim

Ana geliştirme dalı main olarak belirlenmiştir.

### 4.2. Geliştirme Stratejisi

Proje bireysel olarak geliştirildiği için
geliştirme çalışmaları doğrudan main dalı
üzerinden yürütülecektir.

Yeni özellikler, hata düzeltmeleri, testler,
dokümantasyon ve CI/CD yapılandırmaları
anlamlı commit mesajlarıyla sürümlendirilecektir.

Kod gönderilmeden önce ilgili yerel testlerin
çalıştırılması hedeflenmektedir.

GitHub deposuna yapılan kod gönderimlerinde
GitHub Actions üzerinden otomatik doğrulama
süreci başlatılacaktır.

Zorunlu test aşamalarının tamamı başarılı
olmadan dağıtım gerçekleştirilmeyecektir.

Başarısız bir test sonucunda ilgili hata
giderilecek ve yeni bir commit gönderilerek
pipeline yeniden çalıştırılacaktır.

### 4.3. Commit Mesajı Standardı

Commit mesajlarında Conventional Commits
yaklaşımından yararlanılacaktır.

#### feat

Yeni bir uygulama özelliğinin eklenmesini
ifade eder.

#### fix

Mevcut bir hatanın giderilmesini ifade eder.

#### test

Test ekleme veya güncelleme işlemlerini
ifade eder.

#### docs

Dokümantasyon değişikliklerini ifade eder.

#### refactor

Uygulamanın dış davranışını değiştirmeden
gerçekleştirilen kod düzenlemelerini ifade eder.

#### build

Derleme sistemi ve bağımlılık değişikliklerini
ifade eder.

#### ci

CI/CD yapılandırma değişikliklerini ifade eder.

#### chore

Diğer bakım ve yapılandırma işlemlerini
ifade eder.

### 4.4. Kod Geliştirme ve Gönderim Süreci

Yeni bir özellik geliştirildiğinde aşağıdaki
adımlar uygulanacaktır.

1. İlgili gereksinimler incelenir.
2. Geliştirme promptu hazırlanır.
3. İlgili özellik geliştirilir.
4. Özelliğe ait testler hazırlanır.
5. Yerel testler çalıştırılır.
6. Kod değişiklikleri kontrol edilir.
7. Değişiklikler commit edilir.
8. Main dalına push işlemi gerçekleştirilir.
9. GitHub Actions otomatik olarak başlatılır.
10. Test sonuçları ve raporlar incelenir.
11. Başarılı sürüm otomatik olarak dağıtılır.
12. Dağıtım sonrası sağlık kontrolü gerçekleştirilir.

Başarısızlık durumunda hata analiz edilerek
gerekli düzeltmeler yapılır ve süreç yeniden
başlatılır.

## 5. CI/CD Pipeline Mimarisi

BulTeslim uygulamasının CI/CD pipeline yapısı
aşağıdaki temel aşamalardan oluşacaktır.

1. Code Commit ve Push
2. Build
3. Unit Test
4. Integration Test
5. E2E Test
6. AI Agent Test
7. Package
8. Deploy
9. Deployment Verification

Her zorunlu aşama kendisinden önceki aşamanın
başarıyla tamamlanmasına bağlı olacaktır.

Herhangi bir zorunlu aşamanın başarısız olması
durumunda sonraki dağıtım aşamaları
çalıştırılmayacaktır.

### 5.1. Pipeline Akış Diyagramı

```mermaid
flowchart TD
    A[Main dalına Push] --> B[Build]
    B --> C[Unit Test]
    C --> D[Integration Test]
    D --> E[E2E Test]
    E --> F[AI Agent Test]
    F --> G{Main dalına otomatik gönderim mi?}
    G -->|Evet| H[Package]
    G -->|Hayır| I[Doğrulama tamamlandı]
    H --> J[Deploy]
    J --> K[Deployment Verification]
    K --> L[Dağıtım başarılı]

    M[Manuel Tetikleme] --> B

    B -->|Hata| X[Pipeline başarısız]
    C -->|Hata| X
    D -->|Hata| X
    E -->|Hata| X
    F -->|Hata| X
    H -->|Hata| X
    J -->|Hata| X
    K -->|Hata| X

    X --> Y[Hata raporlarını sakla]

    style X fill:#FADBD8,color:#922B21
    style L fill:#D5F5E3,color:#145A32
    style I fill:#D6EAF8,color:#154360
```

## 6. Pipeline Tetikleme Koşulları

### 6.1. Otomatik Tetikleme

Main dalına yapılan her kod gönderiminde GitHub
Actions üzerinden CI/CD pipeline otomatik olarak
başlatılacaktır.

Aşağıdaki işlemler sırasıyla gerçekleştirilecektir.

1. Build
2. Unit Test
3. Integration Test
4. E2E Test
5. AI Agent Test
6. Package
7. Deploy
8. Deployment Verification

Zorunlu aşamalardan herhangi birinin başarısız
olması durumunda sonraki aşamalar durdurulacaktır.

Başarılı ve başarısız test sonuçları raporlanacaktır.

### 6.2. Manuel Tetikleme

Geliştirme ve doğrulama amacıyla GitHub Actions
üzerinden workflow_dispatch kullanılarak manuel
çalıştırma desteklenecektir.

Manuel çalıştırmalarda build ve test aşamaları
gerçekleştirilecektir.

Manuel test çalıştırmaları sonucunda üretim
ortamına otomatik dağıtım yapılmayacaktır.

### 6.3. Güvenlik Kontrolleri

Gizli API anahtarları ve hassas yapılandırma
değerleri GitHub Actions Secrets üzerinden
yönetilecektir.

Gizli bilgi gerektiren işlemler yalnızca güvenilir
çalışma ortamlarında yürütülecektir.

## 7. Aşama 1 – Code Commit

Geliştirici tarafından gerçekleştirilen kaynak
kod değişiklikleri Git kullanılarak
sürümlendirilecektir.

Değişikliklerin GitHub deposuna gönderilmesiyle
ilgili workflow tetiklenecektir.

Bu aşamada aşağıdaki bilgiler takip edilecektir.

- Commit kimliği
- Commit mesajı
- Branch adı
- Değiştirilen dosyalar
- İşlemi gerçekleştiren kullanıcı
- İşlem zamanı

Her pipeline çalıştırması ilgili commit kimliğiyle
ilişkilendirilecektir.

## 8. Aşama 2 – Build

Build aşamasında uygulamanın derlenebilir durumda
olduğu doğrulanacaktır.

### 8.1. Çalışma Ortamı

- Ubuntu tabanlı GitHub Actions runner
- Java 17
- Maven Wrapper
- Git

### 8.2. Gerçekleştirilecek İşlemler

1. Kaynak kod GitHub deposundan alınır.
2. Java 17 ortamı hazırlanır.
3. Maven bağımlılıkları yüklenir.
4. Bağımlılık önbelleği yapılandırılır.
5. Uygulama kaynak kodu derlenir.
6. Test kaynak kodu derlenir.
7. Derleme sonucu kontrol edilir.

### 8.3. Planlanan Maven Komutu

```bash
./mvnw -B clean test-compile
```

### 8.4. Başarı Kriterleri

- Kaynak kod başarıyla derlenmelidir.
- Test sınıfları başarıyla derlenmelidir.
- Gerekli bağımlılıklar çözümlenebilmelidir.
- Derleme hatası bulunmamalıdır.

### 8.5. Başarısızlık Durumu

Derleme hatası oluşması durumunda pipeline
başarısız olarak işaretlenecektir.

Birim testi ve sonraki aşamalar
çalıştırılmayacaktır.

## 9. Aşama 3 – Unit Test

Birim testi aşamasında bağımsız uygulama
bileşenlerinin beklenen davranışları
doğrulanacaktır.

### 9.1. Kullanılacak Araçlar

- JUnit 5
- Mockito
- AssertJ
- Maven Surefire Plugin
- JaCoCo

### 9.2. Gerçekleştirilecek Testler

- Servis katmanı testleri
- İş kuralları testleri
- Girdi doğrulama testleri
- Sınır değer testleri
- İstisna testleri
- Durum geçiş testleri
- Bağımlılık etkileşim testleri

### 9.3. Planlanan Maven Komutu

```bash
./mvnw -B test
```

Maven Surefire yapılandırmasında E2E test
sınıfları hariç tutulacaktır.

### 9.4. Test Raporları

Birim testi sonuçları aşağıdaki dizinde
oluşturulacaktır.

`target/surefire-reports/`

JaCoCo ölçüm verileri ilgili test çalıştırması
sonucunda üretilecektir.

### 9.5. Başarı Kriterleri

- Zorunlu birim testlerinin tamamı başarılı olmalıdır.
- Beklenmeyen test hatası bulunmamalıdır.
- Zorunlu testlerin çalıştırıldığı doğrulanmalıdır.
- Test raporları oluşturulmalıdır.

### 9.6. Başarısızlık Durumu

Bir veya daha fazla zorunlu birim testinin
başarısız olması durumunda entegrasyon testi
aşamasına geçilmeyecektir.

Başarısız testlerin raporları saklanacaktır.

## 10. Aşama 4 – Integration Test

Entegrasyon testi aşamasında uygulama
bileşenlerinin birlikte çalışması
doğrulanacaktır.

### 10.1. Kullanılacak Araçlar

- Spring Boot Test
- JUnit 5
- MockMvc
- Testcontainers
- PostgreSQL
- Flyway
- Maven Failsafe Plugin

### 10.2. Çalışma Ortamının Hazırlanması

1. Java ve Maven ortamı hazırlanır.
2. Docker erişimi kontrol edilir.
3. Testcontainers ile PostgreSQL başlatılır.
4. Flyway migration dosyaları uygulanır.
5. Test verileri hazırlanır.
6. Spring test ortamı başlatılır.
7. Entegrasyon testleri çalıştırılır.
8. Test ortamı temizlenir.

### 10.3. Gerçekleştirilecek Testler

- REST API testleri
- Repository testleri
- Veritabanı kısıtlama testleri
- Kimlik doğrulama testleri
- Rol tabanlı yetkilendirme testleri
- Transaction testleri
- Rollback testleri
- Eş zamanlılık testleri
- Migration doğrulama testleri

### 10.4. Planlanan Maven Komutu

```bash
./mvnw -B verify -Pintegration -DskipUnitTests=true
```

integration profili ve skipUnitTests özelliği
pom.xml içerisinde yapılandırılacaktır.

Entegrasyon testlerinde IT son ekiyle biten
test sınıfları çalıştırılacaktır.

### 10.5. Test Raporları

Entegrasyon testi sonuçları aşağıdaki dizinde
oluşturulacaktır.

`target/failsafe-reports/`

### 10.6. Başarı Kriterleri

- PostgreSQL test ortamı başarıyla başlatılmalıdır.
- Migration dosyaları uygulanmalıdır.
- API testleri başarılı olmalıdır.
- Veritabanı kısıtlamaları doğrulanmalıdır.
- Transaction bütünlüğü korunmalıdır.
- Eş zamanlılık testleri başarılı olmalıdır.
- Zorunlu entegrasyon testlerinin tamamı geçmelidir.

### 10.7. Başarısızlık Durumu

Entegrasyon testlerinin başarısız olması
durumunda E2E testleri başlatılmayacaktır.

Hata raporları saklanacak ve geçici veritabanı
kaynakları temizlenecektir.

## 11. Aşama 5 – E2E Test

Uçtan uca test aşamasında uygulamanın gerçek
kullanıcı davranışlarını temsil eden senaryoları
tarayıcı üzerinden doğrulanacaktır.

### 11.1. Kullanılacak Araçlar

- Selenium WebDriver
- Google Chrome
- Chrome Headless
- JUnit 5
- Maven Failsafe Plugin

### 11.2. Çalışma Ortamının Hazırlanması

1. Java ve Maven ortamı hazırlanır.
2. Test veritabanı oluşturulur.
3. Spring Boot uygulaması test profiliyle başlatılır.
4. Uygulamanın sağlık kontrolü gerçekleştirilir.
5. Gerekli test kullanıcıları oluşturulur.
6. Chrome Headless ortamı hazırlanır.
7. Selenium testleri çalıştırılır.
8. Tarayıcı ve uygulama kaynakları kapatılır.

### 11.3. Gerçekleştirilecek Senaryolar

- Kullanıcı kaydı
- Başarılı ve başarısız giriş
- İlan oluşturma
- İlan güncelleme
- İlan arama ve filtreleme
- Teslim talebi oluşturma
- Talep iptal etme
- Teslim talebi onaylama
- Teslim talebi reddetme
- Fiziksel teslim işlemi
- Yönetici işlemleri
- Oturum sonlandırma

### 11.4. Planlanan Maven Komutu

```bash
./mvnw -B verify -Pe2e -DskipUnitTests=true
```

e2e profili pom.xml içerisinde tanımlanacaktır.

Bu profilde yalnızca E2ETest son ekiyle biten
Selenium test sınıfları çalıştırılacaktır.

### 11.5. Hata Kanıtları

Başarısız uçtan uca testlerde aşağıdaki bilgiler
saklanacaktır.

- Ekran görüntüsü
- Test sınıfı
- Test metodu
- Hata mesajı
- Hata zamanı
- İlgili sayfa bilgisi

Ekran görüntüleri aşağıdaki dizinde
oluşturulacaktır.

`target/screenshots/`

### 11.6. Başarı Kriterleri

- Uygulama başarıyla başlatılmalıdır.
- Tarayıcı otomasyonu çalışmalıdır.
- Kritik kullanıcı senaryoları tamamlanmalıdır.
- Beklenen arayüz davranışları doğrulanmalıdır.
- Zorunlu Selenium testlerinin tamamı geçmelidir.

### 11.7. Başarısızlık Durumu

Herhangi bir zorunlu Selenium testinin başarısız
olması durumunda AI Agent aşamasına
geçilmeyecektir.

Başarısız testlere ait ekran görüntüleri ve
raporlar saklanacaktır.

## 12. Aşama 6 – AI Agent Test

Yapay zekâ destekli test aşamasında uygulamanın
gereksinimleri, iş kuralları ve mevcut test
kapsamı analiz edilecektir.

### 12.1. Kullanılacak Bileşenler

- Python
- LLM istemcisi
- Gereksinim analiz bileşeni
- Senaryo üretim bileşeni
- JSON şema doğrulama bileşeni
- API test yürütme bileşeni
- Sonuç değerlendirme bileşeni
- Raporlama bileşeni

### 12.2. Girdi Kaynakları

- Fonksiyonel gereksinimler
- Fonksiyonel olmayan gereksinimler
- İş kuralları
- Test stratejisi
- Mevcut test senaryoları
- Gereksinim izlenebilirlik matrisi
- Önceki aşamalardan alınan test raporları

### 12.3. Gerçekleştirilecek İşlemler

1. Python çalışma ortamı hazırlanır.
2. Gerekli bağımlılıklar yüklenir.
3. İzole test veritabanı hazırlanır.
4. Uygulama test ortamında başlatılır.
5. Gereksinim belgeleri okunur.
6. Mevcut test kapsamı analiz edilir.
7. Eksik test durumları belirlenir.
8. LLM üzerinden yeni test senaryoları oluşturulur.
9. Senaryolar doğrulanır.
10. Geçerli senaryolar çalıştırılır.
11. Beklenen ve gerçekleşen sonuçlar karşılaştırılır.
12. Tespit edilen hatalar analiz edilir.
13. Test raporları oluşturulur.
14. Pipeline sonucu belirlenir.

### 12.4. Planlanan Çalıştırma Komutu

```bash
python ai-agent/main.py
```

### 12.5. Raporlama

AI Agent tarafından aşağıdaki raporlar
oluşturulması planlanmaktadır.

- requirements-analysis.json
- missing-tests.json
- generated-scenarios.json
- execution-results.json
- ai-test-report.json
- ai-test-report.md

Raporlar aşağıdaki dizinde saklanacaktır.

`ai-agent/reports/`

### 12.6. Çıkış Kodları

AI Agent çalışma sonucu Python çıkış kodları
üzerinden pipeline'a iletilecektir.

#### Exit Code 0

Zorunlu senaryolar başarıyla çalıştırılmış ve
doğrulama kontrolleri tamamlanmıştır.

#### Exit Code 1

En az bir doğrulanmış uygulama testi başarısız
olmuştur.

#### Exit Code 2

LLM servisi, bağlantı veya altyapı kaynaklı
bir hata oluşmuştur.

#### Exit Code 3

Senaryo doğrulama veya zorunlu test kapsamı
koşulları sağlanamamıştır.

### 12.7. Başarı Kriterleri

- Gereksinim belgeleri okunabilmelidir.
- Mevcut testler analiz edilebilmelidir.
- Geçerli test senaryoları oluşturulmalıdır.
- Zorunlu senaryolar çalıştırılmalıdır.
- Beklenen sonuçlar doğrulanmalıdır.
- Doğrulanmış uygulama hatası bulunmamalıdır.
- Test raporları oluşturulmalıdır.

### 12.8. Başarısızlık Durumu

AI Agent aşamasının başarısız olması veya
tamamlanamaması durumunda paketleme ve
dağıtım aşamalarına geçilmeyecektir.

LLM servis hataları ile uygulama kaynaklı test
başarısızlıkları ayrı kategorilerde raporlanacaktır.

AI Agent tarafından önerilen doğrulanmamış
hata tahminleri doğrudan uygulama hatası
olarak kabul edilmeyecektir.

## 13. Aşama 7 – Package

Paketleme aşamasında doğrulama işlemlerini geçen
kaynak kod dağıtılabilir hale getirilecektir.

### 13.1. JAR Oluşturma

Spring Boot uygulaması Maven aracılığıyla
çalıştırılabilir JAR dosyasına dönüştürülecektir.

Planlanan Maven komutu aşağıda verilmiştir.

```bash
./mvnw -B package -DskipTests
```

Bu aşamada testlerin tekrar çalıştırılmaması
önceki zorunlu test aşamalarının başarıyla
tamamlanmasına bağlıdır.

Paketleme işlemi test edilen commit üzerinden
gerçekleştirilecektir.

### 13.2. Docker Image Oluşturma

Dockerfile kullanılarak uygulamanın çalıştırılabilir
Docker image'ı oluşturulacaktır.

Docker image içerisinde aşağıdaki bileşenler
bulunacaktır.

- Java çalışma ortamı
- Spring Boot JAR dosyası
- Uygulama başlatma komutu
- Gerekli çalışma zamanı yapılandırmaları

Veritabanı parolaları, JWT anahtarları ve diğer
gizli bilgiler Docker image içerisine eklenmeyecektir.

### 13.3. Image Sürümlendirme

Her dağıtılabilir Docker image ilgili Git commit
kimliğiyle etiketlenecektir.

Örnek etiket formatı aşağıda verilmiştir.

`bulteslim:<commit-sha>`

Oluşturulan image ile kaynak kod sürümü arasında
izlenebilirlik sağlanacaktır.

### 13.4. Başarı Kriterleri

- JAR dosyası oluşturulmalıdır.
- Docker image başarıyla oluşturulmalıdır.
- Image ilgili commit kimliğiyle ilişkilendirilmelidir.
- Oluşturulan image için temel başlatma kontrolü
  başarılı olmalıdır.

## 14. Aşama 8 – Deploy

Dağıtım aşamasında testleri ve paketleme işlemlerini
başarıyla tamamlayan uygulama hedef ortama
aktarılacaktır.

### 14.1. Dağıtım Koşulları

Dağıtım işleminin gerçekleştirilebilmesi için
aşağıdaki koşulların tamamı sağlanmalıdır.

- Kaynak kod main dalında bulunmalıdır.
- Workflow uygun bir push işlemiyle tetiklenmiş olmalıdır.
- Build aşaması başarılı olmalıdır.
- Birim testleri başarılı olmalıdır.
- Entegrasyon testleri başarılı olmalıdır.
- Selenium testleri başarılı olmalıdır.
- AI Agent testleri başarılı olmalıdır.
- Paketleme işlemi başarılı olmalıdır.
- Gerekli ortam değişkenleri tanımlanmış olmalıdır.

### 14.2. Dağıtım Ortamı Gereksinimleri

- Java 17 uyumluluğu
- Docker desteği
- PostgreSQL bağlantısı
- HTTPS desteği
- Kalıcı veri depolama
- Ortam değişkenlerinin yönetimi
- Otomatik dağıtım desteği
- Uygulama loglarına erişim

Dağıtım platformu geliştirme sürecinde teknik
gereksinimler ve maliyetler dikkate alınarak
belirlenecektir.

### 14.3. Dağıtım İşlemleri

1. Doğrulanmış Docker image seçilir.
2. Hedef ortam yapılandırmaları kontrol edilir.
3. Gerekli ortam değişkenleri sağlanır.
4. Uygulama hedef ortama dağıtılır.
5. PostgreSQL bağlantısı gerçekleştirilir.
6. Flyway migration işlemleri uygulanır.
7. Uygulama başlatılır.
8. Sağlık kontrolü aşamasına geçilir.

Dağıtım platformunun GitHub üzerindeki her
değişikliği doğrudan yayımlamasına izin
verilmeyecektir.

Dağıtım işlemi başarılı CI/CD aşamaları
tarafından kontrol edilecektir.

## 15. Aşama 9 – Deployment Verification

Dağıtım işlemi sonrasında uygulamanın erişilebilir
ve çalışır durumda olduğu doğrulanacaktır.

### 15.1. Sağlık Kontrolü

Spring Boot Actuator tarafından sağlanan
health endpoint'i kullanılacaktır.

```http
GET /actuator/health
```

Beklenen HTTP durum kodu 200 olmalıdır.

Beklenen yanıt aşağıdaki yapıdadır.

```json
{
  "status": "UP"
}
```

### 15.2. Smoke Test

Dağıtım sonrasında temel uygulama işlevlerinin
çalıştığını doğrulamak amacıyla sınırlı sayıda
smoke test uygulanacaktır.

- Ana sayfanın erişilebilirliği
- Giriş sayfasının erişilebilirliği
- API servisinin yanıt vermesi
- Veritabanı bağlantısının doğrulanması
- Dağıtılan sürümün beklenen sürümle eşleşmesi

### 15.3. Yeniden Deneme Mekanizması

Uygulamanın başlatılma süresi dikkate alınarak
sağlık kontrolünde sınırlı yeniden deneme
mekanizması kullanılacaktır.

Başlangıç yapılandırması aşağıdaki şekilde
planlanmıştır.

- Maksimum deneme sayısı 12
- Denemeler arası bekleme süresi 10 saniye
- Her HTTP isteği için bağlantı ve yanıt zaman aşımı

Bu değerler dağıtım ortamının özelliklerine göre
güncellenebilecektir.

### 15.4. Başarısız Dağıtım Kontrolü

Sağlık kontrolü başarısız olduğunda pipeline
başarısız olarak işaretlenecektir.

Dağıtım hatasına ilişkin kayıtlar saklanacaktır.

Hedef platformun desteklediği durumlarda önceki
kararlı sürüme dönüş işlemi uygulanacaktır.

## 16. GitHub Actions Job Yapısı

Pipeline aşamaları ayrı GitHub Actions job'ları
olarak düzenlenecektir.

### 16.1. build

Kaynak kodun derlenmesini ve test sınıflarının
hazırlanmasını sağlayacaktır.

Ön koşulu bulunmamaktadır.

### 16.2. unit-test

Birim testlerini çalıştıracaktır.

Bağımlı olduğu job build olarak belirlenmiştir.

### 16.3. integration-test

API ve veritabanı entegrasyon testlerini
çalıştıracaktır.

Bağımlı olduğu job unit-test olarak belirlenmiştir.

### 16.4. e2e-test

Selenium testlerini çalıştıracaktır.

Bağımlı olduğu job integration-test olarak
belirlenmiştir.

### 16.5. ai-agent-test

Yapay zekâ destekli test senaryolarını
oluşturacak ve çalıştıracaktır.

Bağımlı olduğu job e2e-test olarak belirlenmiştir.

### 16.6. package

JAR ve Docker image oluşturma işlemlerini
gerçekleştirecektir.

Bağımlı olduğu job ai-agent-test olarak
belirlenmiştir.

### 16.7. deploy

Uygulamayı hedef ortama dağıtacaktır.

Bağımlı olduğu job package olarak belirlenmiştir.

### 16.8. deployment-verification

Dağıtılan uygulamanın çalışır durumda olduğunu
doğrulayacaktır.

Bağımlı olduğu job deploy olarak belirlenmiştir.

## 17. Job Bağımlılıkları

GitHub Actions içerisinde job bağımlılıklarını
tanımlamak amacıyla needs özelliği kullanılacaktır.

Örnek bağımlılık yapısı aşağıda verilmiştir.

```yaml
jobs:
  build:
    runs-on: ubuntu-latest

  unit-test:
    needs: build
    runs-on: ubuntu-latest

  integration-test:
    needs: unit-test
    runs-on: ubuntu-latest

  e2e-test:
    needs: integration-test
    runs-on: ubuntu-latest

  ai-agent-test:
    needs: e2e-test
    runs-on: ubuntu-latest

  package:
    needs: ai-agent-test
    runs-on: ubuntu-latest
    if: github.ref == 'refs/heads/main' && github.event_name == 'push'

  deploy:
    needs: package
    runs-on: ubuntu-latest

  deployment-verification:
    needs: deploy
    runs-on: ubuntu-latest
```

Yukarıdaki yapı job bağımlılıklarını göstermek
amacıyla hazırlanmış bir taslaktır.

Çalıştırılabilir workflow dosyasında gerekli steps,
ortam hazırlıkları, güvenlik izinleri ve test
komutları ayrıca tanımlanacaktır.

Her job bağımsız bir çalışma ortamında
gerçekleştirilecektir.

Job'lar arasında gerekli dosyaların aktarılması
için artifact mekanizması kullanılacaktır.

## 18. Test Raporları ve Artifact Yönetimi

Her test aşamasında oluşturulan raporlar GitHub
Actions artifact mekanizmasıyla saklanacaktır.

### 18.1. Unit Test Raporları

Artifact adı:

`unit-test-reports`

Kaynak dizin:

`target/surefire-reports/`

### 18.2. Integration Test Raporları

Artifact adı:

`integration-test-reports`

Kaynak dizin:

`target/failsafe-reports/`

### 18.3. Selenium Test Raporları

Artifact adı:

`e2e-test-reports`

Kaynak dizinler:

- target/failsafe-reports/
- target/screenshots/

### 18.4. Kod Kapsama Raporları

Artifact adı:

`jacoco-coverage-reports`

Kaynak dizin:

`target/site/jacoco/`

### 18.5. AI Agent Raporları

Artifact adı:

`ai-agent-reports`

Kaynak dizin:

`ai-agent/reports/`

### 18.6. Uygulama Paketi

Artifact adı:

`bulteslim-application`

İçerik:

- Çalıştırılabilir JAR dosyası
- Sürüm bilgisi
- Commit kimliği

### 18.7. Rapor Saklama Politikası

Test raporları en az 7 gün süreyle
saklanacaktır.

Başarısız testlerin raporlarının da yüklenebilmesi
amacıyla raporlama adımlarında uygun durum
koşulları kullanılacaktır.

Örnek:

```yaml
if: always()
```

Bu koşul test sonuçlarının saklanması ve gerekli
temizlik işlemleri amacıyla kullanılacaktır.

Başarısız testlerden sonra dağıtım yapılmasına
izin verilmeyecektir.

## 19. Kod Kapsama ve Kalite Kontrolleri

Kod kapsama ölçümleri JaCoCo aracılığıyla
gerçekleştirilecektir.

### 19.1. Kalite Hedefleri

Kritik servis sınıfları için aşağıdaki hedefler
belirlenmiştir.

- Minimum %80 satır kapsamı
- Minimum %70 dal kapsamı

### 19.2. Kapsama Analizi

Birim ve entegrasyon testleri sonucunda üretilen
JaCoCo ölçüm verileri gerektiğinde birleştirilerek
ortak kapsama raporu oluşturulacaktır.

Farklı job'larda oluşturulan ölçüm dosyaları
artifact mekanizması üzerinden aktarılacaktır.

### 19.3. Kalite Eşiklerinin Değerlendirilmesi

İlk geliştirme aşamalarında kapsama oranları
raporlanacaktır.

Kritik servislerin geliştirilmesi tamamlandığında
belirlenen kapsama eşikleri otomatik kalite
kontrolüne dahil edilecektir.

Etkinleştirilen zorunlu kalite eşiklerinin
sağlanamaması durumunda pipeline başarısız
olarak işaretlenecektir.

## 20. Gizli Bilgi Yönetimi

Uygulama ve CI/CD süreçlerinde kullanılan
hassas bilgiler kaynak kod deposunda
saklanmayacaktır.

GitHub Actions Secrets ve dağıtım platformunun
ortam değişkeni yönetim mekanizmaları
kullanılacaktır.

### 20.1. Planlanan Gizli Değerler

- DB_URL
- DB_USERNAME
- DB_PASSWORD
- JWT_SECRET
- ADMIN_EMAIL
- ADMIN_PASSWORD
- LLM_API_KEY
- DEPLOY_TOKEN

Gerekli gizli değerler seçilecek dağıtım
platformuna göre güncellenecektir.

### 20.2. Gizli Bilgi Kullanım Kuralları

- Gerçek gizli bilgiler GitHub'a gönderilmemelidir.
- .env dosyası Git tarafından takip edilmemelidir.
- .env.example içerisinde yalnızca örnek değerler bulunmalıdır.
- Gizli bilgiler uygulama loglarına yazdırılmamalıdır.
- Test raporlarında hassas bilgiler bulunmamalıdır.
- Üretim veritabanı bilgileri testlerde kullanılmamalıdır.
- LLM servisine gerçek kullanıcı verileri gönderilmemelidir.
- Her job yalnızca ihtiyaç duyduğu izinlere sahip olmalıdır.

## 21. Hata Yönetimi

### 21.1. Build Hataları

Derleme ve bağımlılık hatalarında pipeline
durdurulacaktır.

### 21.2. Birim Testi Hataları

Başarısız birim testleri raporlanacak ve
entegrasyon aşaması başlatılmayacaktır.

### 21.3. Entegrasyon Testi Hataları

Veritabanı veya API entegrasyon hatalarında
E2E aşaması başlatılmayacaktır.

### 21.4. Selenium Testi Hataları

Başarısız kullanıcı senaryolarına ait ekran
görüntüleri ve hata raporları saklanacaktır.

AI Agent aşaması başlatılmayacaktır.

### 21.5. AI Agent Hataları

Doğrulanmış uygulama hataları, geçersiz
senaryolar ve LLM servis hataları ayrı
kategorilerde raporlanacaktır.

Zorunlu AI Agent aşaması başarılı şekilde
tamamlanmadan dağıtım gerçekleştirilmeyecektir.

### 21.6. Paketleme Hataları

JAR veya Docker image oluşturma işleminin
başarısız olması durumunda dağıtım
gerçekleştirilmeyecektir.

### 21.7. Deployment Hataları

Dağıtım hataları kayıt altına alınacak ve
pipeline başarısız olarak işaretlenecektir.

### 21.8. Sağlık Kontrolü Hataları

Dağıtılan uygulamanın erişilememesi veya
sağlıklı durumda olmaması halinde ilgili sürüm
başarılı olarak kabul edilmeyecektir.

## 22. Rollback Stratejisi

Dağıtım sonrasında kritik bir hata tespit edilmesi
durumunda önceki kararlı sürüme geri dönülmesi
planlanmaktadır.

Rollback sürecinde aşağıdaki adımlar uygulanacaktır.

1. Başarısız sürüm belirlenir.
2. Önceki kararlı sürüm tespit edilir.
3. Veritabanı şema uyumluluğu kontrol edilir.
4. Uygun Docker image seçilir.
5. Önceki sürüm yeniden dağıtılır.
6. Sağlık kontrolü gerçekleştirilir.
7. İşlem sonucu raporlanır.

Veritabanı migration işlemlerinin geriye dönük
uyumluluğu ayrıca değerlendirilecektir.

Uygulama sürümünün geri alınması sırasında
veri kaybına neden olabilecek otomatik veritabanı
değişiklikleri uygulanmayacaktır.

## 23. Pipeline Doğrulama Senaryoları

Oluşturulan CI/CD altyapısının doğru çalıştığını
göstermek amacıyla kontrollü doğrulama
senaryoları gerçekleştirilecektir.

### CI-001 – Başarılı Pipeline

Geçerli kaynak kod GitHub deposuna gönderilir.

Beklenen sonuç:

- Build başarılı olmalıdır.
- Birim testleri başarılı olmalıdır.
- Entegrasyon testleri başarılı olmalıdır.
- Selenium testleri başarılı olmalıdır.
- AI Agent testleri başarılı olmalıdır.
- Ana dal sürümü paketlenmelidir.
- Dağıtım başarılı olmalıdır.
- Sağlık kontrolü başarılı olmalıdır.

### CI-002 – Başarısız Birim Testi

Ayrı bir doğrulama dalında kontrollü olarak
başarısız bir birim testi oluşturulur.

Beklenen sonuç:

- Build başarılı olmalıdır.
- Unit Test başarısız olmalıdır.
- Integration Test çalıştırılmamalıdır.
- E2E Test çalıştırılmamalıdır.
- AI Agent Test çalıştırılmamalıdır.
- Deployment gerçekleştirilmemelidir.
- Başarısız test raporu saklanmalıdır.

### CI-003 – Başarısız Entegrasyon Testi

Kontrollü bir API veya veritabanı doğrulama
hatası oluşturulur.

Beklenen sonuç:

- Unit Test başarılı olmalıdır.
- Integration Test başarısız olmalıdır.
- Sonraki zorunlu aşamalar çalıştırılmamalıdır.
- Deployment gerçekleştirilmemelidir.

### CI-004 – Başarısız Selenium Testi

Kontrollü bir kullanıcı senaryosunda beklenen
arayüz sonucu ile gerçekleşen sonuç arasında
uyumsuzluk oluşturulur.

Beklenen sonuç:

- E2E Test başarısız olmalıdır.
- Ekran görüntüsü oluşturulmalıdır.
- Selenium hata raporu saklanmalıdır.
- Deployment gerçekleştirilmemelidir.

### CI-005 – Başarısız AI Agent Testi

AI Agent tarafından yürütülen kontrollü bir
senaryoda doğrulama hatası oluşturulur.

Beklenen sonuç:

- AI Agent başarısız sonuç üretmelidir.
- Hatalı senaryo raporlanmalıdır.
- Beklenen ve gerçekleşen sonuçlar gösterilmelidir.
- Deployment gerçekleştirilmemelidir.

### CI-006 – Başarısız Deployment Verification

İzole bir dağıtım doğrulama ortamında uygulamanın
sağlık kontrolünden başarısız sonuç alınması
sağlanır.

Beklenen sonuç:

- Sağlık kontrolü başarısız olmalıdır.
- Pipeline başarısız olarak işaretlenmelidir.
- İlgili hata raporu oluşturulmalıdır.
- Rollback gereksinimi değerlendirilmelidir.

### CI-007 – Manuel Tetikleme Dağıtım Kontrolü

GitHub Actions üzerinden pipeline manuel olarak
çalıştırılır.

Beklenen sonuçlar

- Pipeline başarıyla başlatılmalıdır.
- Build işlemi gerçekleştirilmelidir.
- Zorunlu test aşamaları çalıştırılmalıdır.
- Test sonuçları raporlanmalıdır.
- Başarılı testlere rağmen üretim ortamına
  otomatik dağıtım gerçekleştirilmemelidir.

### CI-008 – Test Hatasının Giderilmesi

Daha önce kontrollü olarak oluşturulan test
hatası giderilerek yeni commit gönderilir.

Beklenen sonuç:

- Pipeline yeniden otomatik olarak başlamalıdır.
- Düzeltilen test başarılı olmalıdır.
- Sonraki zorunlu aşamalar çalışmalıdır.
- Uygun ana dal gönderiminde dağıtım
  gerçekleştirilebilmelidir.

## 24. CI/CD Performans Metrikleri

Otomasyon sürecinin değerlendirilmesi amacıyla
aşağıdaki metrikler takip edilecektir.

- Toplam pipeline çalışma süresi
- Build süresi
- Birim testi çalışma süresi
- Entegrasyon testi çalışma süresi
- Selenium testi çalışma süresi
- AI Agent çalışma süresi
- Deployment süresi
- Başarılı workflow sayısı
- Başarısız workflow sayısı
- Başarı oranı
- Başarısızlıkların aşamalara göre dağılımı

Ölçüm sonuçları GitHub Actions çalışma kayıtları
üzerinden elde edilecektir.

## 25. CI/CD Dosya Yapısı

### .github/workflows/ci-cd.yml

Temel CI/CD pipeline yapılandırmasını içerecektir.

### pom.xml

Maven bağımlılıklarını, test eklentilerini,
çalıştırma profillerini ve JaCoCo yapılandırmasını
içerecektir.

### Dockerfile

Uygulamanın dağıtılabilir Docker image
yapılandırmasını içerecektir.

### docker-compose.yml

Yerel geliştirme ortamındaki uygulama ve
PostgreSQL servislerini yönetecektir.

### ai-agent/main.py

Yapay zekâ test ajanının başlangıç noktası
olacaktır.

### ai-agent/requirements.txt

AI Agent tarafından kullanılan Python
bağımlılıklarını içerecektir.

### scripts/

Uygulama başlatma, sağlık kontrolü ve otomasyon
işlemlerinde ihtiyaç duyulan yardımcı betikleri
barındıracaktır.

### .env.example

Gerekli ortam değişkenlerinin örneklerini
içerecektir.

### .gitignore

Geçici dosyaların, gizli bilgilerin ve yerel
derleme çıktılarının Git deposuna eklenmesini
engelleyecektir.

## 26. Gereksinim İzlenebilirliği

CI/CD altyapısı aşağıdaki fonksiyonel
gereksinimlerle ilişkilidir.

- FR-85 Otomatik pipeline tetikleme
- FR-86 Otomatik derleme
- FR-87 Birim testlerinin çalıştırılması
- FR-88 Entegrasyon testlerinin çalıştırılması
- FR-89 Uçtan uca testlerin çalıştırılması
- FR-90 Kod kapsama raporlarının oluşturulması
- FR-91 AI test ajanının çalıştırılması
- FR-92 Test sonuçlarının saklanması
- FR-93 Başarısız pipeline kontrolü
- FR-94 Otomatik dağıtım
- FR-95 Dağıtım sonrası doğrulama
- FR-96 – FR-105 Yapay zekâ destekli test ajanı

Aşağıdaki fonksiyonel olmayan gereksinimler
de CI/CD sürecinde dikkate alınacaktır.

- NFR-43 – NFR-55 Test edilebilirlik
- NFR-56 – NFR-63 CI/CD ve dağıtım
- NFR-64 – NFR-72 Yapay zekâ destekli test süreci
- NFR-73 – NFR-77 Gizlilik

## 27. Başarı Kriterleri

CI/CD altyapısının başarılı kabul edilebilmesi
için aşağıdaki koşullar sağlanmalıdır.

- Kod gönderimi sonrasında pipeline otomatik başlamalıdır.
- Uygulama otomatik olarak derlenmelidir.
- Test seviyeleri ayrı aşamalarda çalıştırılmalıdır.
- Aşamalar arasında doğru bağımlılıklar kurulmalıdır.
- Başarısız testler sonraki aşamaları engellemelidir.
- Başarısız test raporları saklanmalıdır.
- Kod kapsama sonuçları oluşturulmalıdır.
- AI Agent pipeline içerisinde aktif olarak çalışmalıdır.
- Başarılı ana dal sürümü otomatik dağıtılmalıdır.
- Dağıtım sonrası uygulama doğrulanmalıdır.
- Her dağıtım ilgili Git commit bilgisiyle eşleştirilmelidir.
- Gizli bilgiler güvenli şekilde yönetilmelidir.
- Başarılı ve başarısız pipeline örnekleri
  sunum sırasında gösterilebilmelidir.