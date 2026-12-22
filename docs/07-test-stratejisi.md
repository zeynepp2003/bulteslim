# 07 – Test Stratejisi

## 1. Amaç

Bu belge, BulTeslim uygulamasının doğrulanması ve
geçerlenmesi amacıyla uygulanacak test seviyelerini,
test tekniklerini, kullanılacak araçları, test ortamlarını
ve başarı kriterlerini tanımlamaktadır.

Test sürecinin temel amacı uygulamanın belirlenen
gereksinimlere uygun çalıştığını doğrulamak, yazılım
hatalarını erken aşamada tespit etmek ve kullanıcı
ihtiyaçlarının karşılandığını değerlendirmektir.

Testler geliştirme sürecinin başlangıcından itibaren
uygulanacak ve CI/CD pipeline içerisinde otomatik
olarak çalıştırılacaktır.

## 2. Test Hedefleri

- Fonksiyonel gereksinimlerin karşılandığını doğrulamak
- İş kurallarının doğru uygulandığını kontrol etmek
- Hatalı kullanıcı girdilerini tespit etmek
- Yetkisiz erişimlerin engellendiğini doğrulamak
- Veritabanı bütünlüğünü kontrol etmek
- Uygulama bileşenleri arasındaki veri akışını doğrulamak
- Kullanıcı senaryolarının çalışmasını kontrol etmek
- Eş zamanlı işlemlerde veri tutarlılığını doğrulamak
- Kod kapsama oranlarını ölçmek
- Regresyon hatalarını erken tespit etmek
- Eksik test senaryolarını belirlemek
- Yapay zekâ destekli test süreçlerini uygulamak
- Başarısız sürümlerin dağıtılmasını engellemek
- Test sonuçlarının izlenebilirliğini sağlamak

## 3. Doğrulama ve Geçerleme Yaklaşımı

### 3.1. Doğrulama (Verification)

Yazılımın belirlenen gereksinimlere, tasarım
kararlarına ve teknik özelliklere uygun olarak
geliştirilip geliştirilmediği değerlendirilecektir.

Doğrulama kapsamında aşağıdaki çalışmalar
gerçekleştirilecektir.

- Gereksinim incelemesi
- Teknik mimari incelemesi
- Veritabanı tasarımı incelemesi
- Kaynak kod incelemesi
- Birim testleri
- Entegrasyon testleri
- Kod kapsama analizi

### 3.2. Geçerleme (Validation)

Geliştirilen uygulamanın kullanıcı ihtiyaçlarını
karşılayıp karşılamadığı değerlendirilecektir.

Geçerleme kapsamında aşağıdaki çalışmalar
gerçekleştirilecektir.

- Kullanıcı senaryolarının doğrulanması
- Uçtan uca testler
- Kullanılabilirlik kontrolleri
- Kabul kriterlerinin değerlendirilmesi
- Gerçek kullanım koşullarını temsil eden testler

## 4. Risk Tabanlı Test Yaklaşımı

Test çalışmalarında hata oluşma olasılığı ve
hataların sistem üzerindeki etkileri dikkate
alınacaktır.

### 4.1. Kritik Riskler

- Aynı eşyanın birden fazla kişiye teslim edilmesi
- Yetkisiz kullanıcının teslim talebi onaylaması
- Başka kullanıcıya ait bilgilerin görüntülenmesi
- Birden fazla teslim talebinin onaylanması
- Onaysız fiziksel teslim gerçekleştirilmesi
- Transaction sırasında veri bütünlüğünün bozulması
- Başarısız testlere rağmen dağıtım yapılması

### 4.2. Yüksek Riskler

- Mükerrer kullanıcı kaydı
- Geçersiz erişim belirtecinin kabul edilmesi
- Pasif kullanıcı hesaplarının işlem yapabilmesi
- Geçersiz durum geçişlerinin kabul edilmesi
- Mükerrer teslim talebi oluşturulması
- Hatalı ilan sahipliği kontrolü

### 4.3. Orta Riskler

- Arama sonuçlarının hatalı görüntülenmesi
- Filtreleme işlemlerinin yanlış sonuç üretmesi
- Sayfalama hataları
- Form doğrulama hataları
- Kullanıcıya yanlış bilgilendirme mesajı gösterilmesi

Kritik ve yüksek riskli işlevlerin testlerine
öncelik verilecektir.

## 5. Test Seviyeleri

### 5.1. Birim Testleri (Unit Testing)

Birim testleri uygulamadaki bağımsız sınıfların,
metotların ve iş kurallarının doğrulanması
amacıyla gerçekleştirilecektir.

#### Kullanılacak Araçlar

- JUnit 5
- Mockito
- AssertJ
- Maven Surefire Plugin

#### Test Edilecek Bileşenler

- AuthService
- TokenService
- UserService
- ItemService
- ClaimService
- DeliveryService
- FileValidationService
- CategoryService
- LocationService
- AuditLogService

#### Birim Testi İlkeleri

- Testler birbirinden bağımsız çalışmalıdır.
- Gerçek veritabanı bağlantısı kullanılmamalıdır.
- Harici bağımlılıklar gerektiğinde izole edilmelidir.
- Testler tekrar çalıştırılabilir olmalıdır.
- Test sonuçları çalıştırılma sırasından etkilenmemelidir.
- Her test belirli bir davranışı doğrulamalıdır.
- Başarılı ve başarısız senaryolar birlikte ele alınmalıdır.

#### Örnek Birim Testi Senaryoları

- Geçerli bilgilerle ilan oluşturma
- Geçersiz başlık uzunluğunu reddetme
- Gelecek tarihli ilanı reddetme
- Kendi ilanına teslim talebi oluşturmayı engelleme
- Mükerrer teslim talebini reddetme
- Onaylanmamış talep için teslim işlemini engelleme
- Geçersiz durum geçişini reddetme
- Ret gerekçesinin zorunlu olduğunu doğrulama
- Geçersiz fotoğraf boyutunu reddetme
- Pasif kullanıcı işlemlerini engelleme

### 5.2. Entegrasyon Testleri (Integration Testing)

Entegrasyon testleri uygulamanın farklı bileşenlerinin
birlikte doğru çalışmasını doğrulamak amacıyla
gerçekleştirilecektir.

#### Kullanılacak Araçlar

- JUnit 5
- Spring Boot Test
- MockMvc
- Testcontainers
- PostgreSQL
- Maven Failsafe Plugin

#### Test Edilecek Entegrasyonlar

- Controller ve Service
- Service ve Repository
- Repository ve PostgreSQL
- Spring Security ve REST API
- JWT ve kullanıcı doğrulama
- Flyway ve PostgreSQL
- Transaction yönetimi
- Denetim kayıtları ve iş süreçleri

#### Örnek Entegrasyon Testi Senaryoları

- Kullanıcı kaydının veritabanına eklenmesi
- Aynı e-posta adresiyle tekrar kayıt oluşturulması
- Başarılı giriş sonrasında JWT üretilmesi
- JWT ile korumalı endpoint'e erişilmesi
- İlan oluşturma isteğinin veritabanına yansıması
- Teslim talebinin onaylanması
- Diğer bekleyen taleplerin otomatik reddedilmesi
- İlan durumunun güncellenmesi
- Fiziksel teslim kaydının oluşturulması
- Hata durumunda transaction rollback uygulanması
- Eş zamanlı işlemlerde veri bütünlüğünün korunması

### 5.3. Sistem Testleri (System Testing)

Sistem testlerinde uygulamanın bütün bileşenleriyle
birlikte belirlenen gereksinimleri karşılayıp
karşılamadığı değerlendirilecektir.

Test kapsamına aşağıdaki işlemler dahil edilecektir.

- Kullanıcı yönetimi
- İlan yönetimi
- Teslim talebi yönetimi
- Fiziksel teslim süreci
- Yetkilendirme mekanizması
- Sistem kayıtları
- Uygulama yapılandırmaları
- Hata yönetimi

### 5.4. Uçtan Uca Testler (End-to-End Testing)

Uçtan uca testler kullanıcıların web arayüzü
üzerinden gerçekleştirdiği işlemleri başlangıçtan
sonuca kadar doğrulamak amacıyla uygulanacaktır.

#### Kullanılacak Araçlar

- Selenium WebDriver
- Google Chrome
- Chrome Headless
- JUnit 5
- Maven Failsafe Plugin

#### Uçtan Uca Test İlkeleri

- Testler gerçek tarayıcı üzerinden yürütülmelidir.
- CI/CD ortamında headless tarayıcı kullanılmalıdır.
- Test kullanıcıları kontrollü olarak oluşturulmalıdır.
- Testler birbirlerinin sonuçlarına bağımlı olmamalıdır.
- Sabit bekleme sürelerinden kaçınılmalıdır.
- Koşula bağlı bekleme mekanizmaları kullanılmalıdır.
- Başarısız testlerde ekran görüntüsü alınmalıdır.
- Test sonrasında tarayıcı kaynakları kapatılmalıdır.

#### Örnek Uçtan Uca Test Senaryoları

- Öğrencinin kayıt olması
- Öğrencinin giriş yapması
- Hatalı giriş işlemi
- Kayıp eşya ilanı oluşturulması
- Bulunan eşya ilanı oluşturulması
- İlanların aranması ve filtrelenmesi
- Görevlinin eşyayı teslim alması
- Öğrencinin teslim talebi oluşturması
- Görevlinin teslim talebini onaylaması
- Görevlinin teslim talebini reddetmesi
- Fiziksel teslim işleminin tamamlanması
- Öğrencinin teslim geçmişini görüntülemesi
- Yöneticinin kullanıcı rolünü değiştirmesi
- Kullanıcının oturumunu sonlandırması

### 5.5. Kabul Testleri (Acceptance Testing)

Kabul testleri belirlenen kullanıcı ihtiyaçlarının
ve kabul kriterlerinin karşılandığını değerlendirmek
amacıyla gerçekleştirilecektir.

Temel kabul kriterleri aşağıda belirtilmiştir.

- Öğrenci sisteme kayıt olabilmelidir.
- Öğrenci kayıp ve bulunan eşya ilanı oluşturabilmelidir.
- Kullanıcı ilgili ilanları bulabilmelidir.
- Öğrenci uygun eşya için teslim talebi oluşturabilmelidir.
- Görevli teslim taleplerini değerlendirebilmelidir.
- Görevli fiziksel teslim işlemini tamamlayabilmelidir.
- Aynı eşyanın tekrar teslim edilmesi engellenmelidir.
- Yetkisiz işlemler reddedilmelidir.
- Başarısız testler dağıtım sürecini durdurmalıdır.

## 6. Test Tasarım Teknikleri

### 6.1. Eşdeğerlik Sınıflarına Ayırma

Equivalence Partitioning tekniği kullanılarak
girdi değerleri geçerli ve geçersiz sınıflara
ayrılacaktır.

Her sınıfı temsil eden test verileri seçilecektir.

#### Örnek

İlan başlığı uzunluğu 5 ile 100 karakter arasında
olmalıdır.

Geçerli eşdeğerlik sınıfı:

- 5 ile 100 karakter arasındaki başlıklar

Geçersiz eşdeğerlik sınıfları:

- Null değerler
- Boş değerler
- Yalnızca boşluklardan oluşan değerler
- 1 ile 4 karakter arasındaki başlıklar
- 100 karakterden uzun başlıklar

İlgili gereksinimler FR-21 ve FR-33'tür.

İlgili iş kuralı BR-20'dir.

### 6.2. Sınır Değer Analizi

Boundary Value Analysis tekniği kullanılarak
geçerli değer aralıklarının sınır noktaları ve
bu noktaların yakınındaki değerler test edilecektir.

#### İlan Başlığı

- 4 karakter reddedilmelidir.
- 5 karakter kabul edilmelidir.
- 6 karakter kabul edilmelidir.
- 99 karakter kabul edilmelidir.
- 100 karakter kabul edilmelidir.
- 101 karakter reddedilmelidir.

#### Sahiplik Açıklaması

- 19 karakter reddedilmelidir.
- 20 karakter kabul edilmelidir.
- 21 karakter kabul edilmelidir.
- 999 karakter kabul edilmelidir.
- 1000 karakter kabul edilmelidir.
- 1001 karakter reddedilmelidir.

#### Fotoğraf Sayısı

- 0 fotoğraf kabul edilmelidir.
- 1 fotoğraf kabul edilmelidir.
- 2 fotoğraf kabul edilmelidir.
- 3 fotoğraf kabul edilmelidir.
- 4 fotoğraf reddedilmelidir.

#### Olay Tarihi

- Geçmiş tarih kabul edilmelidir.
- Güncel tarih kabul edilmelidir.
- Gelecek tarih reddedilmelidir.

Sınır değer testlerinde JUnit 5 tarafından
sağlanan parametreli test özelliklerinden
yararlanılacaktır.

### 6.3. Karar Tablosu Testi

Decision Table Testing tekniği birden fazla
koşulun birlikte değerlendirilmesi gereken
işlemlerde kullanılacaktır.

#### Örnek İşlem

Teslim talebi oluşturma.

#### Koşullar

- Kullanıcı kimliği doğrulanmış mı?
- Kullanıcı STUDENT rolünde mi?
- Kullanıcı hesabı aktif mi?
- İlan türü FOUND mı?
- İlan durumu RECEIVED mı?
- Kullanıcı ilan sahibi mi?
- Kullanıcının aktif talebi var mı?
- Sahiplik açıklaması geçerli mi?

#### Kural 1 – Başarılı Talep

Tüm gerekli koşullar sağlanmaktadır.

Kullanıcı ilan sahibi değildir ve mevcut aktif
talebi bulunmamaktadır.

Beklenen sonuç teslim talebinin oluşturulmasıdır.

#### Kural 2 – Kimlik Doğrulaması Eksik

Kullanıcının geçerli bir oturumu bulunmamaktadır.

Beklenen sonuç HTTP 401 yanıtıdır.

#### Kural 3 – Yetkisiz Kullanıcı

Kimliği doğrulanmış kullanıcı öğrenci rolünde
değildir.

Beklenen sonuç HTTP 403 yanıtıdır.

#### Kural 4 – Geçersiz İlan Türü

İlan LOST türündedir.

Beklenen sonuç HTTP 409 yanıtıdır.

#### Kural 5 – Geçersiz İlan Durumu

İlan teslim talebi oluşturmaya uygun durumda
değildir.

Beklenen sonuç HTTP 409 yanıtıdır.

#### Kural 6 – İlan Sahipliği İhlali

Talep oluşturan öğrenci aynı zamanda ilan sahibidir.

Beklenen sonuç HTTP 409 yanıtıdır.

#### Kural 7 – Mükerrer Talep

Öğrencinin aynı ilan için aktif talebi bulunmaktadır.

Beklenen sonuç HTTP 409 yanıtıdır.

#### Kural 8 – Geçersiz Sahiplik Açıklaması

Sahiplik açıklaması belirlenen uzunluk veya
zorunluluk koşullarını sağlamamaktadır.

Beklenen sonuç HTTP 400 yanıtıdır.

#### Kural 9 – Pasif Kullanıcı

Geçerli bir belirtece sahip kullanıcının hesabı
pasif duruma getirilmiştir.

Beklenen sonuç erişimin reddedilmesidir.

Her olumsuz senaryoda diğer koşullar mümkün
olduğu ölçüde geçerli tutulacaktır.

Birden fazla koşulun aynı anda sağlanmadığı
durumlar ayrıca değerlendirilecektir.

### 6.4. Durum Geçiş Testi

State Transition Testing tekniği ilan ve teslim
taleplerinin durum değişikliklerini doğrulamak
amacıyla kullanılacaktır.

#### Geçerli İlan Geçişleri

- ACTIVE durumundan RECEIVED durumuna geçiş
- ACTIVE durumundan CLOSED durumuna geçiş
- ACTIVE durumundan REMOVED durumuna geçiş
- RECEIVED durumundan RESERVED durumuna geçiş
- RECEIVED durumundan REMOVED durumuna geçiş
- RESERVED durumundan DELIVERED durumuna geçiş

Geçişler ilgili ilan türünün izin verdiği
koşullarda gerçekleştirilecektir.

#### Geçersiz İlan Geçişleri

- ACTIVE durumundan DELIVERED durumuna geçiş
- ACTIVE durumundan RESERVED durumuna geçiş
- DELIVERED durumundan ACTIVE durumuna geçiş
- DELIVERED durumundan RECEIVED durumuna geçiş
- REMOVED durumundan DELIVERED durumuna geçiş
- CLOSED durumundan ACTIVE durumuna geçiş

#### Geçerli Teslim Talebi Geçişleri

- PENDING durumundan APPROVED durumuna geçiş
- PENDING durumundan REJECTED durumuna geçiş
- PENDING durumundan CANCELLED durumuna geçiş
- APPROVED durumundan COMPLETED durumuna geçiş

#### Geçersiz Teslim Talebi Geçişleri

- PENDING durumundan COMPLETED durumuna geçiş
- REJECTED durumundan APPROVED durumuna geçiş
- CANCELLED durumundan APPROVED durumuna geçiş
- COMPLETED durumundan PENDING durumuna geçiş
- APPROVED durumundan PENDING durumuna geçiş

Geçersiz geçişlerde mevcut kayıtların
değişmediği doğrulanacaktır.

### 6.5. Hata Tahmini

Error Guessing tekniği kullanılarak geçmiş
deneyimler ve olası kullanıcı hataları
doğrultusunda testler hazırlanacaktır.

Örnek senaryolar aşağıda belirtilmiştir.

- Aynı butona art arda tıklanması
- Formun birden fazla kez gönderilmesi
- İşlem sırasında sayfanın yenilenmesi
- Oturum süresinin işlem sırasında dolması
- Yalnızca boşluk içeren açıklama gönderilmesi
- Mevcut olmayan ilan numarasının kullanılması
- Aynı hesabın farklı tarayıcılarda kullanılması
- Aynı eşyanın iki görevli tarafından işlenmesi

### 6.6. Beyaz Kutu Testi

White Box Testing yaklaşımı kaynak kodun iç
yapısının ve kontrol akışının değerlendirilmesi
amacıyla kullanılacaktır.

Aşağıdaki yapısal kapsam ölçütleri
değerlendirilecektir.

- Satır kapsamı (Line Coverage)
- Dal kapsamı (Branch Coverage)
- Metot kapsamı (Method Coverage)
- Komut kapsamı (Instruction Coverage)

Özellikle koşullu ifadeler, döngüler, istisna
durumları ve erken dönüş noktaları incelenecektir.

Kod kapsama ölçümleri JaCoCo ile gerçekleştirilecektir.

## 7. Test Doubles Kullanımı

Birim testlerinde bağımlılıkları izole etmek ve
belirli davranışları doğrulamak amacıyla test
doubles kullanılacaktır.

### 7.1. Dummy

Test sırasında doğrudan kullanılmayan ancak
metot veya constructor parametresi olarak
gerekli olan nesneler için kullanılacaktır.

### 7.2. Stub

Bağımlılıkların önceden belirlenmiş sonuçlar
döndürmesini sağlamak amacıyla kullanılacaktır.

Örneğin ItemRepository bileşeninin belirli bir
ilanı döndürmesi sağlanacaktır.

### 7.3. Fake

Gerçek bileşenin basitleştirilmiş ve çalışan
bir uygulamasının gerekli olduğu durumlarda
kullanılacaktır.

Örneğin bellek içerisinde çalışan bir repository
veya dosya depolama bileşeni oluşturulabilecektir.

### 7.4. Mock

Bağımlılıklar arasındaki etkileşimlerin ve metot
çağrılarının doğrulanması amacıyla kullanılacaktır.

Örneğin geçersiz bir teslim talebi oluşturulduğunda
repository save metodunun çağrılmadığı
doğrulanacaktır.

### 7.5. Spy

Gerçek nesne davranışının korunması ve belirli
metot çağrılarının izlenmesi gereken durumlarda
kullanılacaktır.

Test doubles seçimi testin doğrulamak istediği
davranışa göre yapılacaktır.

## 8. JUnit ve Mockito Kullanım Stratejisi

### 8.1. JUnit Anotasyonları

Test senaryolarının ihtiyaçlarına göre aşağıdaki
anotasyonlardan yararlanılacaktır.

- @Test
- @BeforeEach
- @AfterEach
- @BeforeAll
- @AfterAll
- @DisplayName
- @Nested
- @ParameterizedTest
- @ValueSource
- @CsvSource
- @MethodSource
- @NullSource
- @EmptySource
- @Tag
- @Timeout

### 8.2. JUnit Doğrulama Metotları

- assertEquals()
- assertNotEquals()
- assertTrue()
- assertFalse()
- assertNull()
- assertNotNull()
- assertThrows()
- assertDoesNotThrow()
- assertAll()
- assertTimeout()

### 8.3. Mockito Bileşenleri

- @Mock
- @InjectMocks
- @Spy
- @Captor
- MockitoExtension
- when()
- thenReturn()
- thenThrow()
- verify()
- times()
- never()
- doThrow()
- ArgumentCaptor

### 8.4. AssertJ Doğrulamaları

- assertThat()
- isEqualTo()
- isNotNull()
- isTrue()
- isFalse()
- hasSize()
- contains()
- containsExactly()
- extracting()
- assertThatThrownBy()

Doğrulama araçları testin amacına ve
okunabilirliğine göre seçilecektir.

## 9. Test Yazım Standartları

### 9.1. Arrange – Act – Assert

Birim testlerinde AAA yaklaşımı kullanılacaktır.

#### Arrange

Test için gerekli nesneler, bağımlılıklar ve
başlangıç verileri hazırlanır.

#### Act

Test edilen metot çalıştırılır.

#### Assert

Gerçekleşen sonuç ile beklenen sonuç
karşılaştırılır.

### 9.2. Given – When – Then

Entegrasyon ve kullanıcı senaryolarında
Given – When – Then yaklaşımından
yararlanılacaktır.

#### Given

İşlem öncesindeki sistem durumu tanımlanır.

#### When

Kullanıcı veya sistem işlemi gerçekleştirilir.

#### Then

Beklenen davranış ve sonuçlar doğrulanır.

### 9.3. Test Metodu Adlandırma

Test metotları gerçekleştirilen işlemi ve
beklenen davranışı açıklayacak şekilde
adlandırılacaktır.

Örnek metot isimleri aşağıda belirtilmiştir.

- shouldCreateItemWhenRequestIsValid()
- shouldRejectItemWhenTitleIsTooShort()
- shouldRejectFutureEventDate()
- shouldRejectDuplicateEmail()
- shouldRejectClaimForOwnItem()
- shouldRejectDuplicateClaim()
- shouldApprovePendingClaim()
- shouldRejectDeliveryWithoutApproval()
- shouldPreventDuplicateDelivery()
- shouldRollbackWhenDeliveryFails()

### 9.4. Test Sınıfı Adlandırma

Birim testi sınıfları Test son ekiyle
adlandırılacaktır.

Örnek:

ItemServiceTest.java

Entegrasyon testi sınıfları IT son ekiyle
adlandırılacaktır.

Örnek:

ItemControllerIT.java

Uçtan uca test sınıfları E2ETest son ekiyle
adlandırılacaktır.

Örnek:

CreateItemE2ETest.java

E2E sınıfları Maven yapılandırmasında birim
testi çalıştırmalarından hariç tutulacaktır.

## 10. REST API Test Stratejisi

REST API endpoint'leri MockMvc kullanılarak
test edilecektir.

Testlerde aşağıdaki özellikler doğrulanacaktır.

- HTTP durum kodları
- JSON yanıt gövdeleri
- Yanıt içerik türleri
- Zorunlu alan kontrolleri
- Kimlik doğrulama
- Rol tabanlı yetkilendirme
- Hata mesajları
- Veritabanına yansıyan değişiklikler

### 10.1. Başarılı API Senaryoları

- Geçerli kullanıcı kaydı
- Başarılı kullanıcı girişi
- İlan oluşturma
- İlan listeleme
- İlan güncelleme
- Teslim talebi oluşturma
- Teslim talebi onaylama
- Fiziksel teslim işlemi

### 10.2. Başarısız API Senaryoları

- Eksik zorunlu alan
- Geçersiz veri formatı
- Geçersiz erişim belirteci
- Yetkisiz işlem
- Mevcut olmayan kayıt
- Mükerrer kayıt
- Geçersiz durum geçişi
- Desteklenmeyen dosya formatı
- Maksimum dosya boyutunun aşılması

### 10.3. HTTP Durum Kodu Kontrolleri

- 200 OK
- 201 Created
- 204 No Content
- 400 Bad Request
- 401 Unauthorized
- 403 Forbidden
- 404 Not Found
- 409 Conflict
- 413 Payload Too Large
- 415 Unsupported Media Type
- 500 Internal Server Error

Beklenen HTTP durum kodunun yanı sıra yanıt
içeriği ve işlemin sistem üzerindeki etkileri
de doğrulanacaktır.

## 11. Veritabanı Test Stratejisi

Veritabanı testleri Testcontainers aracılığıyla
oluşturulan PostgreSQL ortamında yürütülecektir.

### 11.1. Repository Testleri

- Kayıt oluşturma
- Kayıt sorgulama
- Kayıt güncelleme
- Benzersiz alan doğrulama
- Yabancı anahtar doğrulama
- Filtreleme
- Sayfalama
- Sıralama
- Özel sorguların doğrulanması

### 11.2. Transaction Testleri

Birden fazla veritabanı işlemini etkileyen
süreçlerde veri bütünlüğü doğrulanacaktır.

Örnek olarak teslim talebi onaylama sırasında
kontrollü bir hata oluşturulacaktır.

Hata sonrasında aşağıdaki koşullar
doğrulanacaktır.

- Talep durumu değişmemiş olmalıdır.
- Diğer talepler reddedilmemiş olmalıdır.
- İlan durumu değişmemiş olmalıdır.
- Başarılı işlem denetim kaydı oluşmamalıdır.

Veritabanının son durumu ayrı bir transaction
üzerinden kontrol edilecektir.

### 11.3. Eş Zamanlılık Testleri

Farklı transaction ve bağlantılar kullanılarak
aynı kaynak üzerinde eş zamanlı işlemler
gerçekleştirilecektir.

Aşağıdaki senaryolar test edilecektir.

- İki görevlinin farklı talepleri aynı anda onaylaması
- İki görevlinin aynı eşyayı teslim etmeye çalışması
- Aynı öğrencinin eş zamanlı iki talep göndermesi
- Aynı ilanın farklı kullanıcı işlemleriyle güncellenmesi
- Güncel olmayan kayıt sürümünün kaydedilmesi

İşlemler tamamlandıktan sonra başarılı işlem
sayısı ve veritabanındaki nihai kayıtlar
doğrulanacaktır.

## 12. Selenium Test Stratejisi

### 12.1. Page Object Model

Selenium testlerinde Page Object Model tasarım
yaklaşımı kullanılacaktır.

Her web sayfasına ait elementler ve kullanıcı
işlemleri ilgili Page Object sınıfı içerisinde
tanımlanacaktır.

Planlanan Page Object sınıfları aşağıda
belirtilmiştir.

- LoginPage.java
- RegisterPage.java
- DashboardPage.java
- ItemListPage.java
- ItemDetailPage.java
- CreateItemPage.java
- MyClaimsPage.java
- StaffDashboardPage.java
- ClaimManagementPage.java
- DeliveryManagementPage.java
- AdminDashboardPage.java

### 12.2. Element Seçimi

Web elementlerinin bulunmasında öncelikli olarak
kararlı ve benzersiz seçiciler kullanılacaktır.

- id
- name
- data-testid
- CSS Selector

Kırılgan ve sayfa yerleşimine bağımlı uzun
XPath ifadelerinden kaçınılacaktır.

### 12.3. Bekleme Yönetimi

Dinamik sayfa işlemlerinde WebDriverWait ve
ExpectedConditions kullanılacaktır.

Aşağıdaki durumlarda koşula bağlı bekleme
uygulanacaktır.

- Elementin görünür hale gelmesi
- Butonun tıklanabilir hale gelmesi
- Sayfa yönlendirmesinin tamamlanması
- Başarı mesajının görüntülenmesi
- Hata mesajının görüntülenmesi
- API sonucunun arayüze yansıması

### 12.4. Başarısız Test Kanıtları

Başarısız Selenium testlerinde aşağıdaki bilgiler
toplanacaktır.

- Test adı
- Ekran görüntüsü
- Hata mesajı
- Test zamanı
- İlgili sayfa bilgisi
- Hata ayrıntıları

Hassas bilgiler test raporlarına dahil
edilmeyecektir.

## 13. Güvenlik ve Yetkilendirme Testleri

Uygulamanın tanımlanan erişim kurallarına
uygunluğu kontrollü test ortamında
doğrulanacaktır.

- Kimlik doğrulaması yapılmadan korumalı sayfaya erişim
- Öğrencinin görevli işlemlerine erişmesi
- Öğrencinin yönetici işlemlerine erişmesi
- Görevlinin yönetici işlemlerine erişmesi
- Başka öğrenciye ait ilanı güncelleme
- Başka öğrenciye ait teslim talebini görüntüleme
- Kullanıcının kendi rolünü değiştirmesi
- Pasif hesapla işlem gerçekleştirme
- Süresi dolmuş JWT kullanılması
- Çıkış yapılmış oturumun tekrar kullanılması
- API yanıtlarında hassas bilgi bulunmaması

Yetkisiz işlemlerin reddedilmesinin yanı sıra
veritabanında değişiklik oluşmadığı da
doğrulanacaktır.

## 14. Performans Testleri

Performans testleri Apache JMeter kullanılarak
gerçekleştirilecektir.

### 14.1. Test Ortamı

- En az 1.000 örnek ilan
- 20 eş zamanlı sanal kullanıcı
- 1 dakika hazırlık süresi
- 5 dakika ölçüm süresi
- İzole test ortamı

### 14.2. Test Edilecek İşlemler

- İlan listeleme
- İlan detaylarını görüntüleme
- Anahtar kelime ile arama
- Kategori filtreleme
- Konum filtreleme
- Çoklu filtreleme
- Kullanıcı girişi

### 14.3. Performans Ölçütleri

- Ortalama yanıt süresi
- Minimum yanıt süresi
- Maksimum yanıt süresi
- 95. yüzdelik yanıt süresi
- Hata oranı
- Saniye başına tamamlanan istek sayısı

### 14.4. Başarı Kriterleri

Temel API isteklerinin en az %95'i 2 saniye
içerisinde tamamlanmalıdır.

Arama ve filtreleme isteklerinin en az %95'i
3 saniye içerisinde tamamlanmalıdır.

Tanımlanan yük altında beklenmeyen sunucu
hatası oluşmamalıdır.

Performans testleri ayrı ve kontrollü bir
çalışma olarak yürütülecektir.

## 15. Regresyon Testleri

Uygulamaya eklenen yeni özelliklerin veya yapılan
değişikliklerin mevcut çalışan işlevleri olumsuz
etkilemediği doğrulanacaktır.

Regresyon testleri aşağıdaki durumlarda
gerçekleştirilecektir.

- Yeni özellik eklenmesi
- Hata giderilmesi
- Mevcut iş kurallarının değiştirilmesi
- Veritabanı şemasının değiştirilmesi
- Bağımlılıkların güncellenmesi
- Refactoring işlemleri
- Main dalına yeni kod gönderilmesi

Tespit edilen her önemli hata için hatanın
tekrarlanmasını önleyecek bir regresyon testi
hazırlanması hedeflenmektedir.

## 16. Yapay Zekâ Destekli Test Stratejisi

AI Agent mevcut test süreçlerini desteklemek
ve eksik test durumlarını belirlemek amacıyla
kullanılacaktır.

### 16.1. Gereksinim Analizi

AI Agent aşağıdaki belgelerden yararlanacaktır.

- Fonksiyonel gereksinimler
- Fonksiyonel olmayan gereksinimler
- İş kuralları
- Test stratejisi
- Mevcut test senaryoları
- Gereksinim izlenebilirlik matrisi

### 16.2. Eksik Test Analizi

Mevcut gereksinim ve test ilişkileri incelenerek
aşağıdaki eksiklikler araştırılacaktır.

- Testi bulunmayan gereksinimler
- Eksik negatif testler
- Eksik sınır değer testleri
- Eksik durum geçiş testleri
- Eksik yetkilendirme testleri

### 16.3. Test Senaryosu Üretimi

LLM tarafından yapılandırılmış test senaryoları
oluşturulacaktır.

Her senaryoda aşağıdaki bilgiler bulunacaktır.

- Senaryo kimliği
- İlgili gereksinim kodu
- İlgili iş kuralı kodu
- Senaryo açıklaması
- Ön koşullar
- Kullanıcı rolü
- Test verileri
- Gerçekleştirilecek işlem
- Beklenen sonuç

### 16.4. Testlerin Yürütülmesi

Üretilen senaryolar doğrulama aşamasından
geçirilecektir.

Yalnızca önceden tanımlanmış işlemler izole
test ortamında yürütülecektir.

LLM tarafından üretilen kaynak kod veya terminal
komutları doğrudan çalıştırılmayacaktır.

### 16.5. Sonuçların Değerlendirilmesi

Gerçekleşen sonuçlar önceden tanımlanmış
doğrulama kurallarıyla karşılaştırılacaktır.

LLM tarafından önerilen beklenen sonuçların
ilgili gereksinimlerle tutarlılığı kontrol
edilecektir.

### 16.6. Raporlama

AI Agent raporunda aşağıdaki bilgiler bulunacaktır.

- Analiz edilen gereksinim sayısı
- Mevcut test sayısı
- Belirlenen eksik test durumları
- Üretilen test senaryoları
- Çalıştırılan testler
- Başarılı testler
- Başarısız testler
- Geçersiz senaryolar
- Servis ve altyapı hataları
- Olası hata nedenleri
- İyileştirme önerileri

## 17. Kod Kapsama Stratejisi

Kod kapsama ölçümleri JaCoCo kullanılarak
gerçekleştirilecektir.

### 17.1. Satır Kapsamı

Kritik servis sınıflarında en az %80 satır
kapsama oranı hedeflenmektedir.

### 17.2. Dal Kapsamı

Kritik servis sınıflarında en az %70 dal
kapsama oranı hedeflenmektedir.

### 17.3. Kritik Servis Sınıfları

- AuthService
- TokenService
- UserService
- ItemService
- ClaimService
- DeliveryService
- FileValidationService

### 17.4. Kapsama Raporları

JaCoCo raporları HTML ve XML formatlarında
oluşturulacaktır.

Düşük kapsama oranına sahip sınıflar
incelenecek ve eksik senaryolar için yeni
testler hazırlanacaktır.

Kod kapsama oranı test kalitesinin değerlendirilmesinde
diğer test ölçütleriyle birlikte kullanılacaktır.

## 18. Test Senaryosu Kodlama Standardı

Test senaryolarının benzersiz olarak tanımlanması
amacıyla aşağıdaki kodlama standardı kullanılacaktır.

### UT – Unit Test

Birim testlerini ifade eder.

Örnek kod UT-001

### IT – Integration Test

Entegrasyon testlerini ifade eder.

Örnek kod IT-001

### E2E – End-to-End Test

Uçtan uca kullanıcı testlerini ifade eder.

Örnek kod E2E-001

### AI – AI Agent Test

Yapay zekâ destekli testleri ifade eder.

Örnek kod AI-001

### PT – Performance Test

Performans testlerini ifade eder.

Örnek kod PT-001

### AT – Acceptance Test

Kabul testlerini ifade eder.

Örnek kod AT-001

Her test kodu kendi test grubu içerisinde
benzersiz olacaktır.

Bir gereksinim birden fazla test senaryosuyla
ilişkilendirilebilecektir.

## 19. Örnek Test Senaryoları

### UT-001 – Geçerli İlan Oluşturma

İlgili gereksinimler FR-19 ve FR-21

İlgili iş kuralları BR-18 ve BR-19

Test seviyesi birim testidir.

Ön koşullar:

- Kullanıcı aktif bir öğrencidir.
- Kategori geçerlidir.
- Konum geçerlidir.

Test adımları:

1. Geçerli ilan bilgileri hazırlanır.
2. Repository bağımlılıkları yapılandırılır.
3. İlan oluşturma metodu çağrılır.
4. Döndürülen sonuç doğrulanır.

Beklenen sonuç:

- İlanın başarıyla oluşturulması
- İlan durumunun ACTIVE olması
- Kaydetme metodunun bir kez çağrılması

### UT-002 – Gelecek Tarihli İlan Oluşturma

İlgili gereksinim FR-34

İlgili iş kuralı BR-23

Test seviyesi birim testidir.

Test adımları:

1. Test için sabit bir sistem saati hazırlanır.
2. Olay tarihi yarın olarak belirlenir.
3. İlan oluşturma metodu çağrılır.

Beklenen sonuç:

- Doğrulama hatası oluşması
- İlanın kaydedilmemesi
- Repository save metodunun çağrılmaması

### UT-003 – Kendi İlanına Teslim Talebi Oluşturma

İlgili gereksinim FR-47

İlgili iş kuralı BR-55

Test seviyesi birim testidir.

Ön koşullar:

- İlan FOUND türündedir.
- İlan RECEIVED durumundadır.
- İlan sahibi ve talep sahibi aynı kullanıcıdır.

Test adımları:

1. İlan bilgileri hazırlanır.
2. Talep sahibi kullanıcı belirlenir.
3. Teslim talebi oluşturma metodu çağrılır.

Beklenen sonuç:

- ConflictException oluşması
- Teslim talebinin kaydedilmemesi

### IT-001 – Mükerrer Kullanıcı Kaydı

İlgili gereksinim FR-02

İlgili iş kuralı BR-04

Test seviyesi entegrasyon testidir.

Test adımları:

1. Test veritabanında kullanıcı oluşturulur.
2. Aynı e-posta adresiyle kayıt isteği gönderilir.
3. HTTP yanıtı kontrol edilir.
4. Veritabanındaki kullanıcı sayısı sorgulanır.

Beklenen sonuç:

- HTTP 409 yanıtının alınması
- Aynı e-posta adresine sahip yalnızca bir kayıt
  bulunması

### IT-002 – Talep Onaylama

İlgili gereksinimler FR-55, FR-59 ve FR-60

İlgili iş kuralları BR-65, BR-66, BR-67 ve BR-68

Test seviyesi entegrasyon testidir.

Ön koşullar:

- Bir bulunan eşya ilanı mevcuttur.
- Eşya görevli tarafından teslim alınmıştır.
- Üç farklı öğrencinin bekleyen talebi bulunmaktadır.

Test adımları:

1. Görevli hesabıyla kimlik doğrulaması yapılır.
2. İlk teslim talebi onaylanır.
3. Tüm teslim talepleri sorgulanır.
4. İlanın güncel durumu kontrol edilir.
5. Denetim kayıtları sorgulanır.

Beklenen sonuç:

- Bir talep APPROVED durumunda olmalıdır.
- İki talep REJECTED durumunda olmalıdır.
- İlan RESERVED durumunda olmalıdır.
- İlgili denetim kayıtları oluşturulmalıdır.

### IT-003 – Eş Zamanlı Fiziksel Teslim

İlgili gereksinimler FR-74 ve FR-77

İlgili iş kuralları BR-80 ve BR-86

Test seviyesi entegrasyon testidir.

Ön koşullar:

- Onaylanmış bir teslim talebi bulunmaktadır.
- İlan RESERVED durumundadır.
- İki farklı görevli hesabı bulunmaktadır.

Test adımları:

1. İki bağımsız işlem hazırlanır.
2. İşlemlerin eş zamanlı başlatılması sağlanır.
3. Aynı eşya için fiziksel teslim isteği gönderilir.
4. İşlem sonuçları kontrol edilir.
5. Veritabanındaki teslim kayıtları sorgulanır.

Beklenen sonuç:

- Yalnızca bir işlem başarılı olmalıdır.
- Diğer işlem reddedilmelidir.
- Yalnızca bir fiziksel teslim kaydı oluşmalıdır.
- İlan DELIVERED durumunda olmalıdır.
- Talep COMPLETED durumunda olmalıdır.

### E2E-001 – Eşyanın Sahibine Teslim Edilmesi

Test seviyesi uçtan uca testtir.

Ön koşullar:

- İki farklı öğrenci hesabı bulunmaktadır.
- Bir görevli hesabı bulunmaktadır.
- Geçerli kategori ve konum kayıtları bulunmaktadır.

Test adımları:

1. Birinci öğrenci sisteme giriş yapar.
2. Bulunan cüzdan ilanı oluşturur.
3. Öğrenci sistemden çıkış yapar.
4. Görevli sisteme giriş yapar.
5. Eşyanın teslim alındığını kaydeder.
6. Görevli sistemden çıkış yapar.
7. İkinci öğrenci sisteme giriş yapar.
8. Cüzdan ilanını arar.
9. İlan detaylarını görüntüler.
10. Sahiplik açıklaması girer.
11. Teslim talebi oluşturur.
12. Öğrenci sistemden çıkış yapar.
13. Görevli sisteme giriş yapar.
14. Teslim talebini onaylar.
15. Fiziksel teslim işlemini tamamlar.
16. Teslim geçmişini görüntüler.

Beklenen sonuç:

- İlan başarıyla oluşturulmalıdır.
- Teslim talebi oluşturulabilmelidir.
- Görevli talebi onaylayabilmelidir.
- Fiziksel teslim tamamlanabilmelidir.
- Teslim geçmişinde ilgili kayıt bulunmalıdır.
- Aynı eşya için yeni talep oluşturulamamalıdır.

## 20. Test Ortamları

### 20.1. Yerel Test Ortamı

Geliştirici bilgisayarında gerçekleştirilen
testlerdir.

- Java 17
- Maven
- IntelliJ IDEA
- Docker
- PostgreSQL
- Google Chrome

### 20.2. CI/CD Test Ortamı

GitHub Actions üzerinden otomatik olarak
oluşturulacak test ortamıdır.

- Linux tabanlı runner
- Java 17
- Maven Wrapper
- Docker
- Testcontainers
- Chrome Headless
- Python

### 20.3. İzole AI Agent Test Ortamı

Yapay zekâ destekli testler için kullanılan
ayrı çalışma ortamıdır.

Bu ortamda sentetik kullanıcılar ve kontrollü
test verileri kullanılacaktır.

Üretim veritabanına erişim sağlanmayacaktır.

## 21. Test Verisi Yönetimi

Testlerin tutarlı ve tekrar çalıştırılabilir
olması amacıyla kontrollü test verileri
kullanılacaktır.

### 21.1. Test Kullanıcıları

- Aktif öğrenci
- İkinci aktif öğrenci
- Pasif öğrenci
- Birinci görevli
- İkinci görevli
- Yönetici

### 21.2. Test İlanları

- Aktif kayıp ilanı
- Aktif bulunan eşya ilanı
- Görevliye bırakılmış eşya
- Teslim talebi onaylanmış eşya
- Teslim edilmiş eşya
- Yayından kaldırılmış ilan
- Kapatılmış kayıp ilanı

### 21.3. Test Talepleri

- Bekleyen talep
- Onaylanmış talep
- Reddedilmiş talep
- İptal edilmiş talep
- Tamamlanmış talep

Test verilerinin hazırlanmasında TestDataFactory
gibi ortak yardımcı sınıflardan yararlanılacaktır.

Gerçek kullanıcı bilgileri test ortamlarında
kullanılmayacaktır.

## 22. Test Otomasyonu ve Pipeline Entegrasyonu

Test aşamaları GitHub Actions içerisinde
birbirine bağımlı olarak yapılandırılacaktır.

Planlanan çalışma sırası aşağıda belirtilmiştir.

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

Başarısız bir test sonrasında dağıtım işlemi
gerçekleştirilmeyecektir.

Test raporları başarısızlık durumlarında da
saklanacaktır.

## 23. Test Raporlama

Aşağıdaki raporlar oluşturulacaktır.

- Maven Surefire birim testi raporları
- Maven Failsafe entegrasyon testi raporları
- Selenium test sonuçları
- Başarısız test ekran görüntüleri
- JaCoCo kod kapsama raporları
- JMeter performans raporları
- AI Agent test raporları
- GitHub Actions çalışma kayıtları
- Gereksinim izlenebilirlik matrisi

Test raporlarında aşağıdaki bilgiler
bulunacaktır.

- Toplam test sayısı
- Başarılı test sayısı
- Başarısız test sayısı
- Hata ile sonuçlanan test sayısı
- Atlanan test sayısı
- Test çalışma süresi
- Hata mesajları
- İlgili test sınıfları
- İlgili gereksinim kodları

## 24. Test Metrikleri

### 24.1. Test Başarı Oranı

Başarı oranı, başarılı test sayısının çalıştırılan
test sayısına bölünmesi ve 100 ile çarpılmasıyla
hesaplanacaktır.

Atlanan testler ayrıca raporlanacaktır.

### 24.2. Gereksinim Kapsama Oranı

En az bir test senaryosuyla ilişkilendirilen
gereksinim sayısının kapsamdaki toplam gereksinim
sayısına bölünmesi ve 100 ile çarpılmasıyla
hesaplanacaktır.

### 24.3. Kod Kapsama Oranı

JaCoCo tarafından ölçülen satır ve dal kapsama
oranları üzerinden değerlendirilecektir.

### 24.4. Test Çalışma Süresi

Birim, entegrasyon, E2E ve AI Agent aşamalarının
çalışma süreleri ayrı ayrı ölçülecektir.

### 24.5. Hata Sayısı

Tespit edilen hatalar önem derecelerine göre
sınıflandırılacaktır.

- Critical
- High
- Medium
- Low

## 25. Kaçınılacak Test Anti-Pattern'leri

### 25.1. Test Bağımlılığı

Bir testin başarılı olması başka bir testin
önceden çalıştırılmasına bağlı olmamalıdır.

### 25.2. Gereksiz Mock Kullanımı

Test edilen davranışla ilişkisi bulunmayan
bileşenler gereksiz şekilde mock edilmemelidir.

### 25.3. Aşırı Kapsamlı Testler

Birbirinden bağımsız davranışlar tek bir birim
testi içerisinde birleştirilmemelidir.

### 25.4. Kırılgan Testler

Uygulamanın davranışını değiştirmeyen küçük
uygulama ayrıntıları testlerin gereksiz yere
başarısız olmasına neden olmamalıdır.

### 25.5. Sabit Bekleme Süreleri

Selenium testlerinde kontrolsüz Thread.sleep()
kullanımından kaçınılmalıdır.

### 25.6. Doğrulama İçermeyen Testler

Testler beklenen davranışı doğrulayan anlamlı
assertion veya etkileşim kontrolleri içermelidir.

### 25.7. Kontrolsüz Test Verileri

Testlerin sonuçları önceden bilinmeyen veritabanı
kayıtlarına bağımlı olmamalıdır.

### 25.8. Başarısızlıkların Gizlenmesi

Test sırasında oluşan beklenmeyen hatalar
yakalanarak görmezden gelinmemelidir.

## 26. Test Başlangıç Kriterleri

- İlgili gereksinimler tanımlanmış olmalıdır.
- İş kuralları belirlenmiş olmalıdır.
- Test edilecek bileşen hazır olmalıdır.
- Test ortamı yapılandırılmış olmalıdır.
- Gerekli bağımlılıklar erişilebilir olmalıdır.
- Test verileri hazırlanmış olmalıdır.

## 27. Test Tamamlama Kriterleri

- Zorunlu birim testleri başarılı olmalıdır.
- Zorunlu entegrasyon testleri başarılı olmalıdır.
- Kritik kullanıcı senaryoları doğrulanmalıdır.
- Selenium testleri başarılı olmalıdır.
- AI Agent aşaması başarıyla tamamlanmalıdır.
- Kritik servislerde kod kapsama hedefleri
  değerlendirilmelidir.
- Zorunlu testlerin atlanmadığı doğrulanmalıdır.
- Açık kritik hata bulunmamalıdır.
- Test raporları oluşturulmalıdır.
- Başarısız testlerin deployment işlemini
  engellediği gösterilmelidir.
- Dağıtılan uygulamanın sağlık kontrolü
  başarılı olmalıdır.

## 28. Gereksinim İzlenebilirliği

Test senaryoları ilgili fonksiyonel gereksinimler,
fonksiyonel olmayan gereksinimler ve iş kurallarıyla
ilişkilendirilecektir.

Gereksinim izlenebilirlik matrisi geliştirme süreci
boyunca güncellenecektir.

Bu matris aşağıdaki amaçlarla kullanılacaktır.

- Test edilmeyen gereksinimlerin belirlenmesi
- Gereksinim değişikliklerinin etkisinin incelenmesi
- Regresyon testlerinin seçilmesi
- AI Agent analizlerinin desteklenmesi
- Test kapsamının değerlendirilmesi

## 29. Test Stratejisinin Değerlendirilmesi

Test stratejisi geliştirme süreci boyunca elde edilen
sonuçlara göre değerlendirilecektir.

Yeni gereksinimler, tespit edilen hatalar ve değişen
iş kuralları doğrultusunda test senaryoları
güncellenecektir.

Gerçekleştirilen testlerin sonuçları proje sonunda
hazırlanacak test sonuç raporunda sunulacaktır.