# 10 – Geliştirme Planı

## 1. Amaç

Bu belge, BulTeslim uygulamasının geliştirme sürecinde
izlenecek aşamaları, her aşamada gerçekleştirilecek
çalışmaları ve tamamlanma kriterlerini tanımlamaktadır.

Proje, artımlı geliştirme yaklaşımıyla yürütülecektir.

Her modülün geliştirilmesi sırasında ilgili testler
yazılacak, doğrulama işlemleri gerçekleştirilecek ve
değişiklikler Git üzerinden sürümlendirilecektir.

## 2. Aşama 1 – Gereksinim Analizi ve Proje Planlama

Bu aşamada uygulamanın kapsamı, kullanıcı rolleri,
teknolojik altyapısı ve test yaklaşımı belirlenecektir.

### Yapılacak Çalışmalar

- Proje kapsamının belirlenmesi
- Kullanıcı rollerinin tanımlanması
- Fonksiyonel gereksinimlerin hazırlanması
- Fonksiyonel olmayan gereksinimlerin hazırlanması
- Teknik mimarinin belirlenmesi
- Veritabanı tasarımının hazırlanması
- İş kurallarının tanımlanması
- Test stratejisinin oluşturulması
- CI/CD sürecinin planlanması
- Yapay zekâ destekli test yaklaşımının belirlenmesi
- Geliştirme planının hazırlanması

### Tamamlanma Kriterleri

- Proje belgelerinin hazırlanmış olması
- Gereksinimlerin benzersiz kodlarla tanımlanması
- Belgeler arasındaki tutarlılığın kontrol edilmesi
- Proje belgelerinin GitHub deposuna aktarılması

## 3. Aşama 2 – Proje Altyapısının Oluşturulması

Bu aşamada uygulamanın temel geliştirme ortamı
hazırlanacaktır.

### Yapılacak Çalışmalar

- Java 17 geliştirme ortamının yapılandırılması
- Spring Boot projesinin oluşturulması
- Maven bağımlılıklarının yapılandırılması
- Maven Wrapper yapılandırmasının hazırlanması
- Özellik bazlı paket yapısının oluşturulması
- PostgreSQL bağlantısının yapılandırılması
- Docker Compose yapılandırmasının hazırlanması
- Flyway entegrasyonunun gerçekleştirilmesi
- Uygulama profillerinin oluşturulması
- Ortam değişkenlerinin yapılandırılması
- Git tarafından takip edilmeyecek dosyaların belirlenmesi
- Spring Boot Actuator entegrasyonunun gerçekleştirilmesi
- İlk GitHub Actions iş akışının oluşturulması

### Tamamlanma Kriterleri

- Uygulamanın başarıyla derlenebilmesi
- Uygulamanın yerel ortamda çalışabilmesi
- PostgreSQL bağlantısının doğrulanması
- İlk veritabanı migration işleminin tamamlanması
- Uygulama sağlık kontrolünün başarılı olması
- İlk otomatik build ve test işlemlerinin çalışması

## 4. Aşama 3 – Kimlik Doğrulama ve Kullanıcı Yönetimi

Bu aşamada kullanıcıların sisteme güvenli biçimde
erişmesini sağlayan bileşenler geliştirilecektir.

### Yapılacak Çalışmalar

- Kullanıcı modelinin oluşturulması
- Kullanıcı rollerinin tanımlanması
- Repository katmanının geliştirilmesi
- Kullanıcı kayıt işlemlerinin geliştirilmesi
- Kullanıcı giriş işlemlerinin geliştirilmesi
- BCrypt parola özetleme mekanizmasının hazırlanması
- JWT oluşturma ve doğrulama işlemlerinin geliştirilmesi
- Oturum sonlandırma mekanizmasının geliştirilmesi
- Spring Security yapılandırmasının hazırlanması
- Rol bazlı yetkilendirme işlemlerinin geliştirilmesi
- Profil yönetimi işlemlerinin geliştirilmesi
- Yönetici kullanıcı işlemlerinin geliştirilmesi
- Merkezi hata yönetiminin oluşturulması

### Test Çalışmaları

- Başarılı kullanıcı kaydı
- Tekrarlanan e-posta adresiyle kayıt
- Geçerli ve geçersiz giriş bilgileri
- Geçersiz ve süresi dolmuş JWT
- Yetkisiz erişim girişimleri
- Pasif kullanıcı hesabıyla giriş
- Rol değiştirme işlemleri
- Oturum sonlandırma işlemleri

### İlgili Gereksinimler

FR-01 ile FR-18 arasındaki gereksinimler.

### Tamamlanma Kriterleri

- Kimlik doğrulama işlemlerinin çalışması
- Rol bazlı erişim kontrollerinin doğrulanması
- İlgili birim ve entegrasyon testlerinin geçmesi

## 5. Aşama 4 – Eşya ve İlan Yönetimi

Bu aşamada kayıp ve bulunan eşyalara ilişkin
ilan yönetimi geliştirilecektir.

### Yapılacak Çalışmalar

- Kategori modelinin oluşturulması
- Kampüs konumlarının tanımlanması
- Eşya ve ilan modelinin oluşturulması
- İlan türlerinin tanımlanması
- İlan durumlarının tanımlanması
- İlan oluşturma işlemlerinin geliştirilmesi
- İlan listeleme işlemlerinin geliştirilmesi
- İlan detaylarının görüntülenmesi
- İlan güncelleme işlemlerinin geliştirilmesi
- İlan kaldırma işlemlerinin geliştirilmesi
- Fotoğraf yükleme mekanizmasının oluşturulması
- Fotoğraf doğrulama işlemlerinin geliştirilmesi
- İlan sahipliği kontrollerinin gerçekleştirilmesi

### Test Çalışmaları

- Geçerli bilgilerle ilan oluşturma
- Eksik bilgilerle ilan oluşturma
- Gelecek tarihli ilan oluşturma
- Geçersiz fotoğraf yükleme
- Başka kullanıcıya ait ilanı değiştirme
- Başka kullanıcıya ait ilanı kaldırma
- İlan durum geçişlerinin doğrulanması

### İlgili Gereksinimler

FR-19 ile FR-35 arasındaki gereksinimler.

### Tamamlanma Kriterleri

- İlan yönetimi işlemlerinin çalışması
- İlan sahipliği kontrollerinin doğrulanması
- Veri doğrulama kurallarının uygulanması
- İlgili testlerin başarıyla tamamlanması

## 6. Aşama 5 – Arama ve Filtreleme

Bu aşamada kullanıcıların ilanlara kolay biçimde
erişebilmesini sağlayan arama ve filtreleme
özellikleri geliştirilecektir.

### Yapılacak Çalışmalar

- Anahtar kelime ile arama
- Kategoriye göre filtreleme
- Kampüs konumuna göre filtreleme
- Tarih aralığına göre filtreleme
- İlan türüne göre filtreleme
- İlan durumuna göre filtreleme
- Çoklu filtreleme
- Sayfalama
- Filtrelerin temizlenmesi
- Sonuç bulunamaması durumunun yönetilmesi

### Test Çalışmaları

- Tek filtre ile arama
- Birden fazla filtre ile arama
- Sonuç bulunamayan aramalar
- Tarih aralığı sınır değerleri
- Geçersiz tarih aralıkları
- Sayfalama işlemleri
- Türkçe karakter içeren aramalar

### İlgili Gereksinimler

FR-36 ile FR-44 arasındaki gereksinimler.

### Tamamlanma Kriterleri

- Arama sonuçlarının belirlenen kriterlere uygun olması
- Birden fazla filtrenin birlikte çalışabilmesi
- Sayfalama işlemlerinin doğrulanması

## 7. Aşama 6 – Teslim Talebi Yönetimi

Bu aşamada öğrencilerin bulunan eşyalar için
teslim talebi oluşturabilmesi ve görevlilerin
bu talepleri değerlendirebilmesi sağlanacaktır.

### Yapılacak Çalışmalar

- Teslim talebi modelinin oluşturulması
- Talep durumlarının tanımlanması
- Sahiplik doğrulama açıklamalarının alınması
- Teslim talebi oluşturulması
- Teslim taleplerinin listelenmesi
- Talep iptal işlemlerinin geliştirilmesi
- Talep onaylama işlemlerinin geliştirilmesi
- Talep reddetme işlemlerinin geliştirilmesi
- Ret gerekçelerinin kaydedilmesi
- Tekrarlanan taleplerin engellenmesi
- Diğer bekleyen taleplerin otomatik reddedilmesi
- Eş zamanlı işlem kontrollerinin oluşturulması

### Test Çalışmaları

- Geçerli teslim talebi oluşturma
- Kullanıcının kendi ilanına talep oluşturması
- Kayıp eşya ilanına talep oluşturma
- Tekrarlanan aktif talep oluşturma
- Açıklama olmadan talep oluşturma
- Gerekçe olmadan talep reddetme
- Aynı eşya için birden fazla talebin onaylanması
- Eş zamanlı talep onaylama
- Yetkisiz talep görüntüleme

### İlgili Gereksinimler

FR-45 ile FR-64 arasındaki gereksinimler.

### Tamamlanma Kriterleri

- Teslim talebi yaşam döngüsünün çalışması
- Geçersiz durum geçişlerinin engellenmesi
- Aynı eşya için tek bir talebin onaylanabilmesi
- Sahiplik bilgilerinin gizliliğinin sağlanması
- Eş zamanlılık testlerinin başarıyla tamamlanması

## 8. Aşama 7 – Fiziksel Teslim Yönetimi

Bu aşamada bulunan eşyaların kayıp eşya birimine
bırakılmasından gerçek sahibine teslim edilmesine
kadar olan süreç geliştirilecektir.

### Yapılacak Çalışmalar

- Eşyanın birime teslim alınmasının kaydedilmesi
- Teslim alan görevlinin kaydedilmesi
- Teslim alınma zamanının kaydedilmesi
- Onaylanmış taleplerin listelenmesi
- Fiziksel teslim işleminin gerçekleştirilmesi
- Teslim bilgilerinin kaydedilmesi
- İlan ve talep durumlarının güncellenmesi
- Teslim geçmişinin görüntülenmesi
- Tekrarlanan teslim işlemlerinin engellenmesi

### Test Çalışmaları

- Birime bırakılmamış eşya için talep onaylama
- Onaylanmamış talep üzerinden teslim gerçekleştirme
- Başarılı fiziksel teslim
- Aynı eşyanın tekrar teslim edilmesi
- Yetkisiz teslim işlemi
- Eş zamanlı fiziksel teslim işlemleri
- Başarısız işlem sonrasında veri bütünlüğünün kontrolü

### İlgili Gereksinimler

FR-65 ile FR-77 arasındaki gereksinimler.

### Tamamlanma Kriterleri

- Fiziksel teslim sürecinin tamamlanabilmesi
- İlan ve talep durumlarının tutarlı güncellenmesi
- Tekrarlanan teslim işlemlerinin engellenmesi
- Veritabanı bütünlüğünün korunması

## 9. Aşama 8 – Sistem Kayıtları ve Denetim

Bu aşamada kritik sistem işlemlerinin izlenebilirliği
sağlanacaktır.

### Yapılacak Çalışmalar

- Denetim kayıtlarının oluşturulması
- Kullanıcı rolü değişikliklerinin kaydedilmesi
- Hesap durum değişikliklerinin kaydedilmesi
- İlan kaldırma işlemlerinin kaydedilmesi
- Talep durum değişikliklerinin kaydedilmesi
- Fiziksel teslim işlemlerinin kaydedilmesi
- Yönetici denetim ekranı için API geliştirilmesi
- Hassas bilgilerin kayıtlar dışında tutulması

### Test Çalışmaları

- Kritik işlemlerin kaydedilmesi
- İşlem zamanının doğrulanması
- İşlemi gerçekleştiren kullanıcının doğrulanması
- Yetkisiz kayıt erişiminin engellenmesi
- Denetim kayıtlarının korunması
- Hassas bilgilerin loglara yazılmadığının kontrolü

### İlgili Gereksinimler

FR-78 ile FR-84 arasındaki gereksinimler.

### Tamamlanma Kriterleri

- Kritik işlemlerin izlenebilir olması
- Denetim kayıtlarına erişimin yetkilendirilmesi
- Hassas verilerin korunması

## 10. Aşama 9 – Web Kullanıcı Arayüzü

Bu aşamada kullanıcıların uygulama özelliklerine
web tarayıcısı üzerinden erişebilmesi sağlanacaktır.

Kullanıcı arayüzü HTML, CSS ve JavaScript
kullanılarak geliştirilecektir.

Backend servisleriyle iletişim Fetch API üzerinden
gerçekleştirilecektir.

### Geliştirilecek Ekranlar

- Giriş ekranı
- Kayıt ekranı
- Ana sayfa
- İlan listeleme ekranı
- İlan detay ekranı
- İlan oluşturma ekranı
- İlan güncelleme ekranı
- İlanlarım ekranı
- Teslim talebi oluşturma ekranı
- Taleplerim ekranı
- Profil ekranı
- Görevli yönetim paneli
- Fiziksel teslim ekranı
- Teslim geçmişi ekranı
- Yönetici paneli
- Kullanıcı yönetimi ekranı
- Denetim kayıtları ekranı

### Yapılacak Çalışmalar

- Ortak arayüz bileşenlerinin oluşturulması
- Responsive tasarımın uygulanması
- Form doğrulama işlemlerinin geliştirilmesi
- REST API entegrasyonunun gerçekleştirilmesi
- Rol bazlı menülerin hazırlanması
- Hata ve başarı mesajlarının gösterilmesi
- Yüklenme durumlarının yönetilmesi
- Boş veri durumlarının yönetilmesi
- Klavye erişilebilirliğinin sağlanması

### Tamamlanma Kriterleri

- Temel kullanıcı işlemlerinin arayüzden yapılabilmesi
- Backend servisleriyle veri iletişiminin sağlanması
- Farklı ekran boyutlarında kullanılabilirlik
- Kullanıcı rollerine uygun ekranların sunulması

## 11. Aşama 10 – Test Otomasyonunun Tamamlanması

Geliştirme sırasında oluşturulan testler bu aşamada
bütüncül olarak değerlendirilecek ve eksik test
senaryoları tamamlanacaktır.

### Birim Testleri

- JUnit 5 testlerinin tamamlanması
- Mockito ile bağımlılıkların izole edilmesi
- Servis katmanı testlerinin geliştirilmesi
- Sınır değer testlerinin uygulanması
- İstisna durumlarının doğrulanması

### Entegrasyon Testleri

- REST API testlerinin geliştirilmesi
- PostgreSQL entegrasyonunun doğrulanması
- Testcontainers yapılandırmasının tamamlanması
- Yetkilendirme testlerinin gerçekleştirilmesi
- Transaction işlemlerinin doğrulanması
- Eş zamanlılık testlerinin gerçekleştirilmesi

### Uçtan Uca Testler

- Selenium WebDriver yapılandırmasının hazırlanması
- Page Object Model yapısının oluşturulması
- Kullanıcı senaryolarının otomatikleştirilmesi
- Tarayıcı üzerinden iş akışlarının doğrulanması
- Başarısız testlerde ekran görüntüsü alınması

### Performans Testleri

- Apache JMeter test planının hazırlanması
- Test verilerinin oluşturulması
- Eş zamanlı kullanıcı testlerinin gerçekleştirilmesi
- API yanıt sürelerinin ölçülmesi
- Performans sonuçlarının raporlanması

### Kod Kapsama Analizi

- JaCoCo entegrasyonunun tamamlanması
- Satır kapsama oranının ölçülmesi
- Dal kapsama oranının ölçülmesi
- Test edilmemiş kritik kodların belirlenmesi
- Eksik testlerin geliştirilmesi

### Tamamlanma Kriterleri

- Zorunlu testlerin başarıyla tamamlanması
- Kritik servislerde en az %80 satır kapsama hedefine ulaşılması
- Kritik servislerde en az %70 dal kapsama hedefine ulaşılması
- Test raporlarının otomatik oluşturulması
- Gereksinim izlenebilirlik matrisinin hazırlanması

## 12. Aşama 11 – Yapay Zekâ Destekli Test Ajanı

Bu aşamada uygulamanın test süreçlerine katkı sağlayan
bir yapay zekâ test ajanı geliştirilecektir.

### Yapılacak Çalışmalar

- Python çalışma ortamının hazırlanması
- LLM sağlayıcısının belirlenmesi
- LLM bağlantısının yapılandırılması
- Gereksinim analiz mekanizmasının geliştirilmesi
- Mevcut testlerin analiz edilmesi
- Eksik test senaryolarının belirlenmesi
- Yeni test senaryolarının üretilmesi
- Pydantic ile senaryo doğrulamasının yapılması
- İzin verilen test işlemlerinin tanımlanması
- REST API üzerinden testlerin yürütülmesi
- Beklenen ve gerçekleşen sonuçların karşılaştırılması
- Başarısız testlerin analiz edilmesi
- JSON ve Markdown raporlarının oluşturulması

### Test Çalışmaları

- Geçerli senaryo üretimi
- Geçersiz senaryo üretimi
- Hatalı JSON çıktısının yönetilmesi
- LLM servis hatalarının yönetilmesi
- İzin verilmeyen işlemlerin engellenmesi
- Beklenen ve gerçekleşen sonuçların doğrulanması
- Test ajanının kendi birim testlerinin geliştirilmesi

### İlgili Gereksinimler

FR-96 ile FR-105 arasındaki gereksinimler.

### Tamamlanma Kriterleri

- Test ajanının gereksinimleri analiz edebilmesi
- Yeni test senaryoları oluşturabilmesi
- Geçerli senaryoları çalıştırabilmesi
- Başarısız testleri raporlayabilmesi
- CI/CD sürecine uygun sonuç üretebilmesi
- Tamamlanamayan testlerin başarısızlık olarak bildirilmesi

## 13. Aşama 12 – CI/CD Entegrasyonunun Tamamlanması

Proje başlangıcında oluşturulan GitHub Actions
iş akışı bu aşamada tüm test seviyelerini içerecek
şekilde tamamlanacaktır.

### Yapılacak Çalışmalar

- Otomatik build işlemlerinin yapılandırılması
- Birim testlerinin pipeline'a eklenmesi
- Entegrasyon testlerinin pipeline'a eklenmesi
- Selenium testlerinin pipeline'a eklenmesi
- JaCoCo raporlarının oluşturulması
- AI Agent testlerinin pipeline'a eklenmesi
- Test raporlarının artifact olarak saklanması
- Gizli bilgilerin GitHub Actions Secrets ile yönetilmesi
- Aşamalar arasındaki bağımlılıkların tanımlanması
- Başarısızlık durumlarının yönetilmesi

### Pipeline Çalışma Sırası

1. Code Commit ve Push
2. Build
3. Unit Test
4. Integration Test
5. E2E Test
6. AI Agent Test
7. Deploy
8. Health Check

### İlgili Gereksinimler

FR-85 ile FR-93 arasındaki gereksinimler.

### Tamamlanma Kriterleri

- Kod gönderildiğinde pipeline'ın otomatik başlaması
- Test aşamalarının belirlenen sırayla çalışması
- Başarısız testlerin dağıtımı engellemesi
- Test raporlarının erişilebilir olması
- Kontrollü başarısızlık senaryolarının doğrulanması

## 14. Aşama 13 – Dağıtım ve Yayına Alma

Bu aşamada uygulamanın hedef ortama otomatik
olarak dağıtılması sağlanacaktır.

### Yapılacak Çalışmalar

- Dockerfile hazırlanması
- Docker imajının oluşturulması
- Dağıtım ortamının belirlenmesi
- Ortam değişkenlerinin yapılandırılması
- Üretim veritabanı bağlantısının hazırlanması
- HTTPS yapılandırmasının gerçekleştirilmesi
- Otomatik dağıtım işlemlerinin hazırlanması
- Dağıtılan sürümün Git commit bilgisiyle ilişkilendirilmesi
- Dağıtım sonrası sağlık kontrolünün uygulanması
- Başarısız dağıtım durumlarının yönetilmesi

### İlgili Gereksinimler

FR-94 ve FR-95.

### Tamamlanma Kriterleri

- Uygulamanın hedef ortamda çalışabilmesi
- Başarılı ana dal sürümlerinin otomatik dağıtılması
- Başarısız testlerde dağıtım yapılmaması
- Sağlık kontrolünün başarılı olması
- Dağıtılan sürümün doğrulanabilmesi

## 15. Aşama 14 – Son Kontroller ve Proje Teslimi

Bu aşamada uygulamanın tüm bileşenleri birlikte
değerlendirilecektir.

### Yapılacak Çalışmalar

- Fonksiyonel gereksinimlerin kontrol edilmesi
- Fonksiyonel olmayan gereksinimlerin değerlendirilmesi
- İş kurallarının doğrulanması
- Eksik test senaryolarının tamamlanması
- Kod kapsama sonuçlarının incelenmesi
- Performans sonuçlarının değerlendirilmesi
- Güvenlik kontrollerinin gerçekleştirilmesi
- CI/CD sürecinin uçtan uca doğrulanması
- AI Agent sonuçlarının değerlendirilmesi
- README dosyasının güncellenmesi
- Kurulum ve kullanım bilgilerinin hazırlanması
- Proje sunumunun hazırlanması
- Demo senaryolarının oluşturulması

### Tamamlanma Kriterleri

- Uygulamanın temel işlevlerinin çalışması
- Kritik iş kurallarının doğrulanması
- Zorunlu testlerin başarıyla tamamlanması
- CI/CD sürecinin otomatik çalışması
- Test raporlarının erişilebilir olması
- Projenin yeniden kurulabilir olması
- Proje belgelerinin güncel olması
- Bilinen eksikliklerin dokümante edilmesi

## 16. Git ve Sürüm Kontrol Yaklaşımı

BulTeslim uygulamasının geliştirme sürecinde Git
ve GitHub kullanılacaktır.

Proje bireysel olarak geliştirildiği için geliştirme
çalışmaları doğrudan main dalı üzerinden yürütülecektir.

Her geliştirme aşaması anlamlı commit mesajlarıyla
sürümlendirilecektir.

### 16.1. Commit Türleri

- feat – Yeni özellik geliştirilmesi
- fix – Hata giderilmesi
- test – Test eklenmesi veya güncellenmesi
- docs – Dokümantasyon çalışmaları
- refactor – Kod yapısının iyileştirilmesi
- build – Derleme ve bağımlılık işlemleri
- ci – CI/CD yapılandırmaları
- chore – Yardımcı proje işlemleri
- style – Kod biçimlendirme işlemleri

### 16.2. Geliştirme Süreci

Her geliştirme aşamasında aşağıdaki adımlar
uygulanacaktır.

1. İlgili gereksinimlerin incelenmesi
2. Geliştirme promptunun hazırlanması
3. Kaynak kodun oluşturulması
4. İlgili testlerin geliştirilmesi
5. Yerel testlerin çalıştırılması
6. Değişikliklerin kontrol edilmesi
7. Commit oluşturulması
8. GitHub deposuna gönderilmesi
9. CI/CD sonuçlarının incelenmesi

### 16.3. Sürekli Entegrasyon

Main dalına yapılan kod gönderimlerinde GitHub
Actions üzerinden CI/CD süreci otomatik olarak
başlatılacaktır.

Zorunlu test aşamalarından herhangi birinin
başarısız olması durumunda dağıtım işlemi
gerçekleştirilmeyecektir.

### 16.4. Prompt Dokümantasyonu

Geliştirme sürecinde kullanılan yapay zekâ
promptları prompts klasörü içerisinde tutulacaktır.

Her prompt benzersiz bir kod ile tanımlanacaktır.

Promptlar ilgili geliştirme aşamasının amacını,
teknik gereksinimlerini, uygulanacak kuralları ve
beklenen çıktıları içerecektir.

Prompt belgeleri kaynak kodla birlikte Git üzerinden
sürümlendirilecektir.
## 17. Risk Yönetimi

### 17.1. Yapay Zekâ Servislerinin Kullanılamaması

LLM servislerinde kota, bağlantı veya erişim
problemleri yaşanabilir.

Bu durumda alternatif sağlayıcılar veya yerel
modeller değerlendirilecektir.

Test ajanının tamamlanamayan çalışmaları başarılı
olarak kabul edilmeyecektir.

### 17.2. Eş Zamanlı İşlem Problemleri

Aynı eşya üzerinde birden fazla kullanıcının
işlem gerçekleştirmesi veri tutarsızlığına
neden olabilir.

Transaction yönetimi, veritabanı kısıtlamaları
ve eş zamanlılık testleri uygulanacaktır.

### 17.3. Kararsız Selenium Testleri

Tarayıcı yüklenme süreleri ve dinamik arayüz
davranışları test sonuçlarını etkileyebilir.

Koşula bağlı beklemeler, bağımsız test verileri
ve Page Object Model kullanılacaktır.

### 17.4. Dağıtım Ortamı Kısıtlamaları

Ücretsiz dağıtım servislerinde kaynak ve kullanım
kısıtlamaları bulunabilir.

Docker tabanlı taşınabilir dağıtım yapısı
kullanılacaktır.

### 17.5. Kapsamın Genişlemesi

Geliştirme sırasında yeni özelliklerin eklenmesi
proje takvimini etkileyebilir.

Öncelikle yüksek öncelikli gereksinimler
tamamlanacak ve test otomasyonuna yeterli
zaman ayrılacaktır.

## 18. Genel Başarı Kriterleri

Projenin başarılı kabul edilebilmesi için
aşağıdaki hedeflerin karşılanması amaçlanmaktadır.

- Kullanıcıların güvenli biçimde sisteme erişebilmesi
- Kayıp ve bulunan eşya ilanlarının yönetilebilmesi
- Teslim taleplerinin değerlendirilebilmesi
- Fiziksel teslim süreçlerinin izlenebilmesi
- Kritik veri bütünlüğü kurallarının korunması
- Birim testlerinin otomatik çalışması
- Entegrasyon testlerinin otomatik çalışması
- Selenium testlerinin otomatik çalışması
- Yapay zekâ test ajanının aktif olarak test gerçekleştirmesi
- Test sonuçlarının raporlanması
- Başarısız testlerin dağıtımı engellemesi
- Başarılı sürümlerin otomatik olarak dağıtılması
- Dağıtım sonrasında uygulamanın doğrulanması

Proje sonunda elde edilen sonuçlar, belirlenen
gereksinimler ve kalite hedefleri doğrultusunda
değerlendirilecektir.