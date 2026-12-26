# 04 – Teknik Mimari

## 1. Amaç

Bu belge, BulTeslim uygulamasının geliştirilmesinde
kullanılacak teknolojileri, yazılım mimarisini,
uygulama katmanlarını, paket yapısını ve bileşenler
arasındaki etkileşimleri tanımlamaktadır.

Uygulama mimarisi test edilebilirlik, sürdürülebilirlik,
güvenlik, veri bütünlüğü ve CI/CD süreçlerine uygunluk
ilkeleri doğrultusunda tasarlanmıştır.

## 2. Mimari Yaklaşım

BulTeslim uygulamasında modüler monolitik mimari
(Modular Monolith) kullanılacaktır.

Uygulama tek bir dağıtılabilir Spring Boot uygulaması
olarak geliştirilecek ve işlevsel sorumluluklarına göre
bağımsız paketler halinde düzenlenecektir.

Paket organizasyonunda özellik bazlı paketleme
(Package by Feature) yaklaşımı uygulanacaktır.

Her işlevsel modül kendi sorumluluğu kapsamında
controller, service, repository, entity ve DTO
sınıflarını barındıracaktır.

Bu mimari yaklaşımın tercih edilme nedenleri aşağıda
belirtilmiştir.

- İşlevsel sorumlulukların birbirinden ayrılması
- Kod okunabilirliğinin artırılması
- Modüllerin bağımsız test edilebilmesi
- Bağımlılıkların yönetilebilir olması
- Yeni özelliklerin kolayca eklenebilmesi
- Hata kaynaklarının daha kolay belirlenebilmesi
- Tek bir uygulama üzerinden dağıtım yapılabilmesi
- CI/CD süreçlerinin sadeleştirilmesi

## 3. Kullanılacak Teknolojiler

### 3.1. Java 17

Uygulamanın sunucu tarafındaki geliştirme işlemlerinde
Java 17 kullanılacaktır.

Java 17 uzun süreli destek sürümü olması, nesne yönelimli
programlamayı desteklemesi ve Spring Boot ekosistemiyle
uyumluluğu nedeniyle tercih edilmiştir.

### 3.2. Spring Boot

Uygulamanın backend altyapısı Spring Boot kullanılarak
geliştirilecektir.

Spring Boot aşağıdaki amaçlarla kullanılacaktır.

- REST API geliştirme
- HTTP isteklerinin yönetilmesi
- Bağımlılıkların yönetilmesi
- Uygulama yapılandırmalarının gerçekleştirilmesi
- Servis katmanının oluşturulması
- Veritabanı entegrasyonu
- Güvenlik yapılandırmaları
- Test ortamlarının hazırlanması

### 3.3. Maven

Projenin bağımlılık yönetimi, derleme, test ve paketleme
işlemleri Maven üzerinden gerçekleştirilecektir.

Proje bağımlılıkları ve build eklentileri pom.xml
dosyası içerisinde tanımlanacaktır.

Maven aşağıdaki işlemler için kullanılacaktır.

- Bağımlılıkların indirilmesi
- Kaynak kodun derlenmesi
- Birim testlerinin çalıştırılması
- Entegrasyon testlerinin çalıştırılması
- Uçtan uca testlerin çalıştırılması
- Kod kapsama raporlarının oluşturulması
- JAR dosyasının oluşturulması

Maven Wrapper kullanılarak farklı geliştirme
ortamlarında tutarlı Maven sürümleriyle çalışılması
sağlanacaktır.

### 3.4. PostgreSQL

Uygulamanın ilişkisel veritabanı olarak PostgreSQL
kullanılacaktır.

PostgreSQL aşağıdaki özellikleri nedeniyle tercih
edilmiştir.

- İlişkisel veri modeli desteği
- ACID özellikleri
- Transaction yönetimi
- Referans bütünlüğü
- Benzersizlik kısıtlamaları
- Eş zamanlı işlem yönetimi
- İndeksleme desteği
- Spring Data JPA uyumluluğu

### 3.5. Spring Data JPA ve Hibernate

Java nesneleri ile ilişkisel veritabanı arasındaki
eşleştirme işlemleri JPA üzerinden gerçekleştirilecektir.

Hibernate, ORM sağlayıcısı olarak kullanılacaktır.

Spring Data JPA aşağıdaki işlemleri destekleyecektir.

- Veri ekleme
- Veri güncelleme
- Veri sorgulama
- İlişkili kayıtların yönetilmesi
- Sayfalama
- Sıralama
- Filtreleme
- Özel sorguların oluşturulması
- Eş zamanlı işlemlerin yönetilmesi

### 3.6. Flyway

Veritabanı şemasının sürümlendirilmesi ve yönetilmesi
amacıyla Flyway kullanılacaktır.

Tablo oluşturma, alan ekleme, kısıtlama tanımlama ve
indeks oluşturma işlemleri sürümlendirilmiş SQL
dosyaları aracılığıyla gerçekleştirilecektir.

Migration dosyaları aşağıdaki dizinde tutulacaktır.

`src/main/resources/db/migration/`

Örnek migration dosyaları aşağıda verilmiştir.

- V1__create_users.sql
- V2__create_categories_and_locations.sql
- V3__create_items.sql
- V3_1__insert_categories_and_locations.sql
- V3_2__create_item_photos.sql
- V3_3__create_item_receipts.sql
- V4__create_claims.sql
- V5__create_deliveries.sql
- V2_3__create_audit_logs.sql

Veritabanı şemasının oluşturulması ve güncellenmesi
Flyway tarafından yönetilecektir.

Hibernate mevcut şemanın entity sınıflarıyla
uyumluluğunu doğrulamak amacıyla kullanılacaktır.

### 3.7. Spring Security

Kimlik doğrulama ve yetkilendirme işlemleri
Spring Security aracılığıyla gerçekleştirilecektir.

Spring Security aşağıdaki sorumlulukları üstlenecektir.

- Kullanıcı kimlik doğrulaması
- Rol tabanlı erişim kontrolü
- Korumalı API erişimlerinin yönetilmesi
- Yetkisiz erişimlerin engellenmesi
- Parola doğrulama
- Güvenlik filtrelerinin yönetilmesi

### 3.8. JSON Web Token (JWT)

Başarılı kimlik doğrulama işlemlerinin ardından
kullanıcılara JWT erişim belirteci oluşturulacaktır.

JWT aşağıdaki bilgileri içerebilecektir.

- Kullanıcı kimliği
- Kullanıcı rolü
- Oluşturulma zamanı
- Geçerlilik süresi
- Benzersiz belirteç kimliği

JWT içerisinde parola veya hassas kişisel bilgiler
tutulmayacaktır.

Korumalı işlemlerde belirtecin geçerliliği, kullanıcı
hesabının aktiflik durumu ve güncel erişim yetkileri
kontrol edilecektir.

Oturum sonlandırma ve belirteç geçersiz kılma
işlemleri desteklenecektir.

### 3.9. BCrypt

Kullanıcı parolalarının güvenli biçimde saklanması
amacıyla BCrypt kullanılacaktır.

Parolalar tek yönlü olarak özetlenecek ve veritabanında
parola özeti saklanacaktır.

Giriş işlemlerinde kullanıcının girdiği parola mevcut
parola özeti üzerinden doğrulanacaktır.

### 3.10. HTML ve CSS

Uygulamanın kullanıcı arayüzü HTML ve CSS kullanılarak
geliştirilecektir.

HTML sayfa yapısının oluşturulmasında kullanılacaktır.

CSS aşağıdaki amaçlarla kullanılacaktır.

- Görsel tasarım
- Renk ve tipografi yönetimi
- Sayfa düzenlerinin oluşturulması
- Mobil uyumlu tasarım
- Form ve tablo tasarımları
- Kullanıcı paneli tasarımları
- Durum göstergeleri
- Görsel geri bildirimler

Responsive tasarım için CSS Grid, Flexbox ve
Media Queries kullanılacaktır.

### 3.11. JavaScript (Vanilla JS)

Uygulamanın istemci tarafındaki dinamik işlemleri
JavaScript kullanılarak gerçekleştirilecektir.

Backend ile iletişim Fetch API üzerinden sağlanacaktır.

JavaScript aşağıdaki amaçlarla kullanılacaktır.

- REST API isteklerinin gönderilmesi
- JSON verilerinin işlenmesi
- Dinamik içerik oluşturulması
- Kullanıcı etkileşimlerinin yönetilmesi
- Form doğrulama
- Arama ve filtreleme
- Sayfalama
- Oturum işlemlerinin yönetilmesi
- Modal pencereler
- Başarı ve hata mesajlarının gösterilmesi
- Kullanıcı rollerine uygun ekranların oluşturulması

JavaScript kodları sorumluluklarına göre ayrı
dosyalarda düzenlenecek ve ES Modules yaklaşımı
kullanılacaktır.

Web arayüzü Spring Boot uygulaması tarafından
statik kaynaklar üzerinden sunulacaktır.

### 3.12. Bean Validation

Kullanıcıdan alınan verilerin doğrulanması amacıyla
Jakarta Bean Validation kullanılacaktır.

Aşağıdaki doğrulama türleri uygulanacaktır.

- Zorunlu alan kontrolü
- Minimum ve maksimum karakter uzunluğu
- E-posta formatı kontrolü
- Tarih doğrulaması
- Geçerli değer aralığı kontrolü

Doğrulama işlemleri özellikle request DTO sınıflarında
gerçekleştirilecektir.

### 3.13. Spring Boot Actuator

Uygulamanın çalışma durumunun kontrol edilmesi
amacıyla Spring Boot Actuator kullanılacaktır.

Dağıtım sonrasında uygulamanın sağlık durumu
aşağıdaki endpoint üzerinden doğrulanacaktır.

`GET /actuator/health`

Sağlık kontrolü CI/CD sürecinin son aşamasında
kullanılacaktır.

## 4. Uygulama Katmanları

### 4.1. Presentation Layer

Sunum katmanı kullanıcıların uygulama ile etkileşime
geçtiği katmandır.

Bu katmanda aşağıdaki bileşenler yer almaktadır.

- HTML sayfaları
- CSS dosyaları
- JavaScript modülleri
- Formlar
- İlan kartları
- Filtreleme bileşenleri
- Kullanıcı panelleri
- Bildirim mesajları

Sunum katmanı REST API ile Fetch API üzerinden
iletişim kuracaktır.

Sunucu tarafından döndürülen JSON verileri
JavaScript kullanılarak işlenecek ve ilgili
arayüz bileşenlerine aktarılacaktır.

### 4.2. Controller Layer

Controller katmanı istemciden gelen HTTP isteklerini
karşılamakla sorumludur.

Temel sorumlulukları aşağıda belirtilmiştir.

- HTTP isteklerini karşılama
- İstek parametrelerini alma
- İstek verilerini doğrulama
- İlgili servis metodunu çağırma
- HTTP durum kodlarını yönetme
- API yanıtlarını oluşturma

Controller sınıflarında iş kurallarının uygulanmasından
kaçınılacaktır.

### 4.3. Service Layer

Servis katmanı uygulamanın iş kurallarını ve iş
süreçlerini yönetmektedir.

Temel sorumlulukları aşağıda belirtilmiştir.

- İlan sahipliği kontrolü
- Teslim talebi doğrulama
- Mükerrer işlem kontrolü
- Talep onaylama ve reddetme
- Durum geçişlerinin yönetilmesi
- Fiziksel teslim işlemleri
- Transaction yönetimi
- Kullanıcı yetkilerinin iş kuralları kapsamında kontrolü

Birim testlerinin önemli bir bölümü servis katmanı
üzerinde gerçekleştirilecektir.

### 4.4. Repository Layer

Repository katmanı uygulama ile veritabanı arasındaki
veri erişim işlemlerini yönetmektedir.

Temel sorumlulukları aşağıda belirtilmiştir.

- Kayıt oluşturma
- Kayıt sorgulama
- Kayıt güncelleme
- İlişkili verileri getirme
- Filtreleme
- Sayfalama
- Veri varlığını kontrol etme
- Gerekli durumlarda kayıt kilitleme

Repository bileşenleri Spring Data JPA kullanılarak
oluşturulacaktır.

### 4.5. Entity Layer

Entity sınıfları veritabanındaki tabloların Java
tarafındaki karşılıklarını temsil etmektedir.

Entity sınıflarında aşağıdaki bilgiler tanımlanacaktır.

- Tablo adı
- Birincil anahtarlar
- Alanlar
- Veri tipleri
- Tablo ilişkileri
- Benzersizlik kısıtlamaları
- Zorunlu alanlar
- Oluşturulma ve güncellenme zamanları

### 4.6. DTO Layer

DTO (Data Transfer Object) sınıfları istemci ile
sunucu arasında veri aktarımını sağlayacaktır.

Request DTO sınıfları istemciden alınan verileri
temsil edecektir.

Response DTO sınıfları istemciye döndürülen verileri
temsil edecektir.

DTO kullanımının amaçları aşağıda belirtilmiştir.

- Hassas verilerin istemciye aktarılmasını önlemek
- API veri yapısını kontrol etmek
- Girdi doğrulamalarını gerçekleştirmek
- Entity sınıfları ile API bağımlılığını azaltmak
- İstek ve yanıt modellerini birbirinden ayırmak

## 5. Özellik Bazlı Paket Yapısı

Uygulamanın temel Java paket adı aşağıdaki şekilde
belirlenmiştir.

`com.bulteslim`

Her modül kendi sorumluluğuyla ilgili sınıfları
aynı paket içerisinde barındıracaktır.

### 5.1. Auth Paketi

Kimlik doğrulama, kullanıcı kaydı, oturum yönetimi
ve erişim belirteci işlemlerini yönetmektedir.

Planlanan sınıflar aşağıda belirtilmiştir.

- AuthController.java
- AuthService.java
- LoginRequest.java
- RegisterRequest.java
- TokenResponse.java
- TokenService.java
- TokenRevocationService.java

### 5.2. User Paketi

Kullanıcı bilgileri, kullanıcı rolleri, profil
işlemleri ve yönetici işlemlerini yönetmektedir.

Planlanan sınıflar aşağıda belirtilmiştir.

- AppUser.java
- Role.java
- UserController.java
- AdminController.java
- UserService.java
- UserRepository.java
- UserResponse.java
- UpdateProfileRequest.java
- ChangePasswordRequest.java
- ChangeRoleRequest.java
- DbUserDetailsService.java

### 5.3. Item Paketi

Kayıp ve bulunan eşya ilanlarına ilişkin işlemleri
yönetmektedir.

Planlanan sınıflar aşağıda belirtilmiştir.

- Item.java
- ItemType.java
- ItemStatus.java
- ItemController.java
- ItemService.java
- ItemRepository.java
- ItemRequest.java
- ItemResponse.java
- ItemFilterRequest.java
- ItemSpecification.java
- ItemPhoto.java
- ItemPhotoRepository.java
- ItemPhotoService.java
- ItemPhotoController.java
- ItemPhotoResponse.java
- ItemPhotoQueryService.java
- ItemPhotoContent.java

### 5.4. Category Paketi

Eşya kategorilerinin saklanması ve listelenmesi
işlemlerini yönetmektedir.

Planlanan sınıflar aşağıda belirtilmiştir.

- Category.java
- CategoryRepository.java
- CategoryService.java
- CategoryController.java
- CategoryResponse.java

### 5.5. Location Paketi

Kampüs içerisinde bulunan konumların saklanması
ve listelenmesi işlemlerini yönetmektedir.

Planlanan sınıflar aşağıda belirtilmiştir.

- Location.java
- LocationRepository.java
- LocationService.java
- LocationController.java
- LocationResponse.java

### 5.6. Claim Paketi

Teslim taleplerinin oluşturulması, incelenmesi,
onaylanması, reddedilmesi ve iptal edilmesi
işlemlerini yönetmektedir.

Planlanan sınıflar aşağıda belirtilmiştir.

- Claim.java
- ClaimStatus.java
- ClaimController.java
- ClaimService.java
- ClaimRepository.java
- ClaimRequest.java
- ClaimResponse.java
- RejectClaimRequest.java

### 5.7. Delivery Paketi

Bulunan eşyaların görevli tarafından teslim alınması
ve hak sahibine fiziksel olarak teslim edilmesi
işlemlerini yönetmektedir.

Planlanan sınıflar aşağıda belirtilmiştir.

- Delivery.java
- DeliveryController.java
- DeliveryService.java
- DeliveryRepository.java
- DeliveryRequest.java
- DeliveryResponse.java
- ItemReceiptRequest.java
- ItemReceipt.java
- ItemReceiptRepository.java
- ItemReceiptResponse.java
- ItemReceiptService.java
- ItemReceiptController.java

### 5.8. Audit Paketi

Sistem içerisinde gerçekleştirilen kritik işlemlerin
kayıt altına alınmasını ve incelenmesini sağlamaktadır.

Planlanan sınıflar aşağıda belirtilmiştir.

- AuditLog.java
- AuditAction.java
- AuditLogRepository.java
- AuditLogService.java
- AuditLogController.java
- AuditLogResponse.java

### 5.9. Storage Paketi

Eşya fotoğraflarının yüklenmesi, doğrulanması,
saklanması ve erişim işlemlerini yönetmektedir.

Planlanan sınıflar aşağıda belirtilmiştir.

- FileStorageService.java
- FileValidationService.java
- FileStorageProperties.java
- FileStorageException.java
- ValidatedPhoto.java
- StoredPhoto.java
- InvalidPhotoException.java
### 5.10. Common Paketi

Uygulamanın farklı modülleri tarafından kullanılan
ortak sınıfları ve hata yönetimi bileşenlerini
barındırmaktadır.

Planlanan sınıflar aşağıda belirtilmiştir.

- GlobalExceptionHandler.java
- NotFoundException.java
- ConflictException.java
- BadRequestException.java
- ForbiddenException.java
- ApiErrorResponse.java

### 5.11. Config Paketi

Uygulamanın güvenlik ve çalışma ortamı
yapılandırmalarını yönetmektedir.

Planlanan sınıflar aşağıda belirtilmiştir.

- SecurityConfig.java
- JwtProperties.java
- AdminProperties.java
- DataInitializer.java
- WebConfig.java
- ClockConfig.java

### 5.12. Web Arayüzü

Web arayüzü Spring Boot uygulamasının statik
kaynak dizini içerisinde oluşturulacaktır.

Temel kaynak dizini aşağıdaki şekilde belirlenmiştir.

`src/main/resources/static/`

Planlanan HTML dosyaları aşağıda belirtilmiştir.

- index.html
- login.html
- register.html
- dashboard.html
- items.html
- item-detail.html
- create-item.html
- edit-item.html
- my-items.html
- my-claims.html
- my-deliveries.html
- profile.html
- staff-dashboard.html
- claim-management.html
- delivery-management.html
- admin-dashboard.html
- user-management.html
- audit-logs.html

Planlanan CSS dosyaları aşağıda belirtilmiştir.

- variables.css
- base.css
- layout.css
- components.css
- auth.css
- dashboard.css
- items.css
- management.css
- responsive.css

Planlanan JavaScript modülleri aşağıda belirtilmiştir.

- api.js
- auth.js
- session.js
- validation.js
- components.js
- dashboard.js
- items.js
- item-detail.js
- claims.js
- deliveries.js
- profile.js
- staff.js
- admin.js

Ortak API işlemleri api.js üzerinden yönetilecektir.

Tekrarlanan kullanıcı arayüzü bileşenleri ortak
JavaScript modülleri içerisinde tanımlanacaktır.

Kullanıcı rollerine göre arayüz içerikleri
düzenlenecek ve tüm yetkilendirme kontrolleri
sunucu tarafında gerçekleştirilecektir.
## 6. Uygulama İçi Veri Akışı

Kullanıcı tarafından gerçekleştirilen işlemler
uygulama katmanları üzerinden yürütülecektir.

Örnek olarak bir teslim talebi oluşturma işlemi
aşağıdaki adımlardan oluşmaktadır.

1. Öğrenci ilan detay sayfasını görüntüler.
2. Sahiplik açıklamasını girer.
3. Teslim talebi oluşturma işlemini başlatır.
4. İstemci ilgili API endpoint'ine HTTP isteği gönderir.
5. Spring Security kullanıcının kimliğini doğrular.
6. ClaimController gelen isteği karşılar.
7. ClaimRequest içerisindeki veriler doğrulanır.
8. ClaimService ilgili iş kurallarını kontrol eder.
9. ItemRepository üzerinden ilan bilgileri alınır.
10. İlanın teslim talebine uygunluğu kontrol edilir.
11. Mükerrer teslim talebi kontrolü gerçekleştirilir.
12. ClaimRepository üzerinden talep kaydedilir.
13. İlgili denetim kaydı oluşturulur.
14. ClaimResponse nesnesi hazırlanır.
15. API başarılı işlem sonucunu istemciye döndürür.
16. Kullanıcıya işlem sonucu gösterilir.

Herhangi bir iş kuralının ihlal edilmesi durumunda
ilgili hata merkezi hata yönetimi mekanizması
tarafından uygun HTTP yanıtına dönüştürülecektir.

## 7. REST API Mimarisi

Uygulamanın istemci ve sunucu arasındaki veri
iletişiminde REST API kullanılacaktır.

API istek ve yanıtlarında JSON veri formatı
kullanılacaktır.

Dosya yükleme işlemlerinde multipart/form-data
formatından yararlanılacaktır.

API endpoint'leri aşağıdaki temel yol üzerinden
tanımlanacaktır.

`/api`

### 7.1. Kimlik Doğrulama Endpoint'leri

- POST /api/auth/register
- POST /api/auth/login
- POST /api/auth/logout

### 7.2. Kullanıcı Endpoint'leri

- GET /api/users/me
- PUT /api/users/me
- PUT /api/users/me/password

### 7.3. Yönetici Endpoint'leri

- GET /api/admin/users
- PATCH /api/admin/users/{id}/role
- PATCH /api/admin/users/{id}/status
- GET /api/admin/audit-logs

### 7.4. İlan Endpoint'leri

- GET /api/items
- GET /api/items/{id}
- POST /api/items
- PUT /api/items/{id}
- DELETE /api/items/{id}
- GET /api/items/my
- GET /api/items/{id}/photos
- GET /api/items/{id}/photos/{photoId}
- PATCH /api/items/{id}/close
- PATCH /api/items/{id}/remove
- POST /api/items/{id}/photo
Fotoğraf yükleme işlemleri multipart/form-data
formatında gerçekleştirilecektir.

Her istekte file isimli alan üzerinden bir adet
fotoğraf kabul edilecektir.

Bir ilana en fazla üç fotoğraf yüklenebilir.

Fotoğraf yükleme sırasında ilgili ilan kaydı
PESSIMISTIC_WRITE mekanizmasıyla kilitlenecektir.
Fotoğrafların görüntülenmesinde ilgili ilanın
görünürlük kuralları uygulanacaktır.

Fotoğraf bilgileri photo_slot alanına göre artan
sırada listelenecektir.

Fotoğraf içeriğine erişim sırasında fotoğrafın
ilgili ilana ait olduğu doğrulanacaktır.

Fiziksel dosya yolları istemciye gönderilmeyecektir.

Fotoğraf içerikleri uygun Content-Type bilgisiyle
ve Cache-Control: no-store başlığıyla döndürülecektir.
Veritabanı işleminin geri alınması durumunda
kaydedilen fiziksel dosyanın temizlenmesi için
transaction synchronization mekanizması
kullanılacaktır.

Fotoğrafların fiziksel depolama yolları API
yanıtlarında paylaşılmayacaktır.

Arama ve filtreleme işlemleri GET /api/items
endpoint'i üzerinden sorgu parametreleri
kullanılarak gerçekleştirilecektir.

### 7.5. Kategori ve Konum Endpoint'leri

- GET /api/categories
- GET /api/locations

### 7.6. Teslim Talebi Endpoint'leri

- POST /api/items/{id}/claims
- GET /api/claims/my
- GET /api/claims
- GET /api/claims/{id}
- PATCH /api/claims/{id}/approve
- PATCH /api/claims/{id}/reject
- PATCH /api/claims/{id}/cancel

### 7.7. Fiziksel Teslim Endpoint'leri

- POST /api/items/{id}/receive
- GET /api/deliveries/pending
- POST /api/claims/{id}/deliver
- GET /api/deliveries
- GET /api/deliveries/my

### 7.8. Sağlık Kontrolü

- GET /actuator/health

## 8. HTTP Durum Kodları

API yanıtlarında standart HTTP durum kodları
kullanılacaktır.

### 200 OK

Başarıyla gerçekleştirilen sorgulama ve sonuç
döndüren güncelleme işlemlerinde kullanılacaktır.

### 201 Created

Yeni bir kaydın başarıyla oluşturulması durumunda
kullanılacaktır.

### 204 No Content

Başarıyla gerçekleştirilen ve yanıt gövdesi
gerektirmeyen işlemlerde kullanılacaktır.

### 400 Bad Request

Eksik alan, hatalı veri formatı veya geçersiz
istek durumlarında kullanılacaktır.

### 401 Unauthorized

Kimlik doğrulaması yapılmamış, hatalı kimlik
bilgileriyle giriş yapılmış veya geçersiz erişim
belirteci gönderilmiş durumlarda kullanılacaktır.

### 403 Forbidden

Kimliği doğrulanmış bir kullanıcının gerçekleştirmek
istediği işlem için gerekli yetkiye sahip olmaması
durumunda kullanılacaktır.

### 404 Not Found

İstenen kaynağın bulunamaması durumunda kullanılacaktır.

### 409 Conflict

Mükerrer kayıt, geçersiz durum geçişi veya mevcut
kaynak durumuyla çelişen işlemlerde kullanılacaktır.

### 413 Payload Too Large

İzin verilen dosya boyutunun aşılması durumunda
kullanılacaktır.

### 415 Unsupported Media Type

Desteklenmeyen istek içerik türlerinin gönderilmesi
durumunda kullanılacaktır.

### 500 Internal Server Error

Beklenmeyen sunucu hatalarında kullanılacaktır.

## 9. Hata Yönetimi

Uygulama genelinde merkezi hata yönetimi yaklaşımı
uygulanacaktır.

GlobalExceptionHandler sınıfı uygulama içerisinde
oluşan istisnaların standart API hata yanıtlarına
dönüştürülmesini sağlayacaktır.

Spring Security tarafından oluşturulan kimlik doğrulama
ve yetkilendirme hataları uygun güvenlik bileşenleri
aracılığıyla aynı yanıt formatına dönüştürülecektir.

Standart hata yanıtlarında aşağıdaki bilgiler
bulunacaktır.

- Hatanın oluştuğu zaman
- HTTP durum kodu
- Hata kodu
- Kullanıcıya gösterilecek hata mesajı
- İlgili API yolu
- Varsa alan doğrulama hataları

Teknik hata ayrıntıları ve stack trace bilgileri
istemciye gönderilmeyecektir.

## 10. Transaction ve Eş Zamanlılık Yönetimi

Birden fazla veritabanı işlemini kapsayan kritik
iş süreçlerinde Spring Transaction Management
kullanılacaktır.

Aşağıdaki işlemler transaction kapsamında
gerçekleştirilecektir.

- Kullanıcı kaydı
- Teslim talebi oluşturma
- Teslim talebi onaylama
- Teslim talebi reddetme
- Fiziksel teslim işlemi
- Kullanıcı rolü değiştirme
- İlan durumunu güncelleme
- Kritik işlemlerin denetim kayıtlarını oluşturma

Örneğin bir teslim talebinin onaylanması sırasında
aşağıdaki işlemler birlikte gerçekleştirilecektir.

1. İlgili eşya kaydı kilitlenir.
2. Eşyanın güncel durumu kontrol edilir.
3. Talebin beklemede olduğu doğrulanır.
4. Başka bir onaylanmış talep bulunmadığı doğrulanır.
5. İlgili talep onaylanır.
6. Diğer bekleyen talepler reddedilir.
7. İlan durumu güncellenir.
8. Denetim kaydı oluşturulur.

İşlemlerden herhangi birinin başarısız olması
durumunda yapılan değişiklikler geri alınacaktır.

Eş zamanlı işlemlerde veri bütünlüğünün korunması
amacıyla gerekli durumlarda veritabanı kilitleme
mekanizmaları ve benzersizlik kısıtlamaları
birlikte kullanılacaktır.

## 11. Test Mimarisi

### 11.1. JUnit 5

Java sınıflarının ve metotlarının davranışlarını
doğrulamak amacıyla kullanılacaktır.

### 11.2. Mockito

Birim testlerinde bağımlılıkların izole edilmesi,
belirli davranışların tanımlanması ve metot
çağrılarının doğrulanması amacıyla kullanılacaktır.

### 11.3. AssertJ

Test sonuçlarının anlaşılır ve okunabilir doğrulama
ifadeleriyle kontrol edilmesi amacıyla kullanılacaktır.

### 11.4. Spring Boot Test

Spring uygulama bileşenlerinin birlikte çalışmasını
doğrulamak amacıyla kullanılacaktır.

### 11.5. MockMvc

REST API endpoint'lerinin HTTP istekleri üzerinden
test edilmesi amacıyla kullanılacaktır.

Aşağıdaki kontroller gerçekleştirilecektir.

- HTTP durum kodları
- JSON yanıt içerikleri
- İstek doğrulama kuralları
- Kimlik doğrulama işlemleri
- Rol tabanlı yetkilendirme
- Hata yanıtları

### 11.6. Testcontainers

Entegrasyon testlerinde izole bir PostgreSQL
veritabanı oluşturmak amacıyla kullanılacaktır.

Test ortamının üretim ortamına benzer bir veritabanı
davranışı sunması hedeflenmektedir.

### 11.7. Selenium WebDriver

Kullanıcı arayüzü üzerinden uçtan uca testlerin
gerçekleştirilmesi amacıyla kullanılacaktır.

Testlerde Page Object Model yaklaşımından
yararlanılacaktır.

### 11.8. JaCoCo

Kod kapsama oranlarının ölçülmesi ve raporlanması
amacıyla kullanılacaktır.

Kritik servis sınıfları için aşağıdaki kalite
hedefleri belirlenmiştir.

- En az %80 satır kapsamı
- En az %70 dal kapsamı

### 11.9. Maven Surefire Plugin

Birim testlerinin Maven test aşamasında otomatik
olarak çalıştırılmasını sağlayacaktır.

### 11.10. Maven Failsafe Plugin

Entegrasyon ve uçtan uca testlerin Maven yaşam
döngüsü içerisinde çalıştırılmasını sağlayacaktır.

Test seviyelerinin ayrı pipeline aşamalarında
çalıştırılabilmesi amacıyla Maven profilleri ve
test sınıfı adlandırma kuralları kullanılacaktır.

### 11.11. Apache JMeter

Uygulamanın performans ve yük testlerinin
gerçekleştirilmesi amacıyla kullanılacaktır.

Yanıt süreleri, eş zamanlı kullanıcı davranışları
ve hata oranları ölçülecektir.

## 12. Test Paket Yapısı

Test sınıfları aşağıdaki temel dizin içerisinde
oluşturulacaktır.

`src/test/java/com/bulteslim/`

Test paketlerinin uygulama paketleriyle uyumlu
olması sağlanacaktır.

### 12.1. Birim Testleri

Örnek test sınıfları aşağıda belirtilmiştir.

- AuthServiceTest.java
- TokenServiceTest.java
- UserServiceTest.java
- ItemServiceTest.java
- ClaimServiceTest.java
- DeliveryServiceTest.java
- FileValidationServiceTest.java

### 12.2. Entegrasyon Testleri

Örnek test sınıfları aşağıda belirtilmiştir.

- AuthControllerIT.java
- UserControllerIT.java
- AdminControllerIT.java
- ItemControllerIT.java
- ClaimControllerIT.java
- DeliveryControllerIT.java
- ItemRepositoryIT.java
- ClaimRepositoryIT.java
- DeliveryRepositoryIT.java
- ConcurrentDeliveryIT.java

### 12.3. Uçtan Uca Testler

Uçtan uca testler aşağıdaki paket içerisinde
oluşturulacaktır.

`src/test/java/com/bulteslim/e2e/`

Örnek test sınıfları aşağıda belirtilmiştir.

- RegisterE2ETest.java
- LoginE2ETest.java
- CreateItemE2ETest.java
- SearchItemE2ETest.java
- CreateClaimE2ETest.java
- ApproveClaimE2ETest.java
- RejectClaimE2ETest.java
- CompleteDeliveryE2ETest.java

E2E testleri Surefire birim testi çalıştırmalarından
hariç tutulacak ve ayrı Maven profili üzerinden
çalıştırılacaktır.

### 12.4. Ortak Test Destek Sınıfları

Ortak test işlemlerinin tekrar edilmesini önlemek
amacıyla support paketi oluşturulacaktır.

Planlanan destek sınıfları aşağıda belirtilmiştir.

- ApiTestSupport.java
- IntegrationTestSupport.java
- TestDataFactory.java
- SeleniumTestSupport.java
- PostgreSqlTestContainer.java

## 13. Yapay Zekâ Test Ajanı Mimarisi

Yapay zekâ destekli test ajanı Python kullanılarak
geliştirilecektir.

AI Agent uygulamanın ana Java kaynak kodundan ayrı
bir bileşen olarak proje içerisinde bulunacaktır.

### 13.1. Gereksinim Analizi

Fonksiyonel gereksinim belgeleri okunarak test
edilebilir gereksinimler belirlenecektir.

### 13.2. Mevcut Testlerin Analizi

Mevcut test senaryoları ve gereksinim ilişkileri
incelenecektir.

### 13.3. Test Senaryosu Üretimi

LLM aracılığıyla eksik test durumlarına yönelik
yapılandırılmış test senaryoları üretilecektir.

### 13.4. Senaryo Doğrulama

Üretilen senaryolar tanımlanmış JSON veri şeması
ve izin verilen işlemler açısından doğrulanacaktır.

### 13.5. Test Yürütme

Doğrulanan senaryolar izole test ortamında uygulamanın
API endpoint'leri üzerinden çalıştırılacaktır.

### 13.6. Sonuç Değerlendirme

Beklenen sonuçlar ile gerçekleşen sonuçlar önceden
tanımlanan doğrulama kuralları kullanılarak
karşılaştırılacaktır.

### 13.7. Raporlama

Test sonuçları JSON ve Markdown formatlarında
raporlanacaktır.

### 13.8. LLM Entegrasyonu

LLM sağlayıcısının değiştirilebilmesine uygun bir
istemci yapısı oluşturulacaktır.

Ücretsiz kullanım imkânı bulunan bir LLM servisi
veya yerel olarak çalıştırılabilen bir model
değerlendirilecektir.

Kullanılacak model ve sağlayıcı AI Agent geliştirme
aşamasında kesinleştirilecektir.

## 14. CI/CD Mimarisi

CI/CD platformu olarak GitHub Actions kullanılacaktır.

İş akışı yapılandırmaları aşağıdaki dizinde
saklanacaktır.

`.github/workflows/`

Pipeline aşağıdaki aşamalardan oluşacaktır.

1. GitHub main dalına Push
2. Kaynak kodun alınması
3. Geliştirme ortamının hazırlanması
4. Build
5. Unit Test
6. Integration Test
7. E2E Test
8. AI Agent Test
9. Paketleme
10. Deploy
11. Deployment Verification

Zorunlu aşamalar birbirine bağımlı olarak
yapılandırılacaktır.

Başarısız bir test aşamasından sonra dağıtım
gerçekleştirilmeyecektir.

Test raporlarının ve hata kanıtlarının başarısızlık
durumunda da saklanması sağlanacaktır.

Main dalına yapılan her kod gönderiminde otomatik
doğrulama aşamaları çalıştırılacaktır.

Tüm zorunlu kontrollerin başarılı olması durumunda
uygulama otomatik olarak dağıtılacaktır.

Gizli bilgi gerektiren işlemler yalnızca güvenilir
çalışma ortamlarında yürütülecektir.

## 15. Docker ve Dağıtım Mimarisi

Uygulamanın farklı ortamlarda tutarlı biçimde
çalıştırılabilmesi amacıyla Docker kullanılacaktır.

Dockerfile aracılığıyla uygulamanın Docker image'ı
oluşturulacaktır.

Docker Compose yerel geliştirme ortamındaki
PostgreSQL ve uygulama bileşenlerinin yönetilmesinde
kullanılacaktır.

Dağıtım ortamının aşağıdaki özellikleri desteklemesi
beklenmektedir.

- Docker tabanlı uygulama çalıştırma
- PostgreSQL bağlantısı
- Ortam değişkenlerinin yönetilmesi
- HTTPS desteği
- Otomatik deployment
- Sağlık kontrolü
- Kalıcı veri saklama

Kullanılacak dağıtım platformu geliştirme sürecinde
maliyet ve teknik gereksinimler dikkate alınarak
kesinleştirilecektir.

## 16. Uygulama Profilleri

Farklı çalışma ortamlarının birbirinden ayrılması
amacıyla Spring Profiles kullanılacaktır.

### 16.1. Development Profili

Yerel geliştirme ve uygulamanın geliştirici
bilgisayarında çalıştırılması amacıyla kullanılacaktır.

Yapılandırma dosyası:

`application-dev.properties`

### 16.2. Test Profili

Otomatik testlerin izole bir ortamda
gerçekleştirilmesi amacıyla kullanılacaktır.

Yapılandırma dosyası:

`application-test.properties`

### 16.3. Production Profili

Uygulamanın dağıtım ortamında çalıştırılması
amacıyla kullanılacaktır.

Yapılandırma dosyası:

`application-prod.properties`

Ortak yapılandırmalar application.properties
dosyasında tutulacaktır.

Hassas bilgiler yapılandırma dosyalarına doğrudan
yazılmayacaktır.

## 17. Proje Dizin Yapısı

Projenin temel dizinleri aşağıda açıklanmıştır.

### .github/workflows/

GitHub Actions iş akışı dosyalarını içerir.

### docs/

Gereksinim analizi, mimari, veritabanı tasarımı,
iş kuralları ve test dokümantasyonunu içerir.

### src/main/java/

Uygulamanın Java kaynak kodlarını içerir.

### src/main/resources/

Uygulama yapılandırmalarını ve web arayüzüne
ait kaynakları içerir.

### src/main/resources/static/

Uygulamanın HTML sayfalarını, CSS dosyalarını,
JavaScript modüllerini ve sabit görsel kaynaklarını
içerir.

### src/main/resources/static/css/

Kullanıcı arayüzüne ait CSS dosyalarını içerir.

### src/main/resources/static/js/

Kullanıcı arayüzüne ait JavaScript dosyalarını içerir.

### src/main/resources/static/images/

Uygulamanın sabit görsel kaynaklarını içerir.

### src/main/resources/db/migration/

Flyway veritabanı migration dosyalarını içerir.

### src/test/java/

Birim, entegrasyon ve uçtan uca test sınıflarını
içerir.

### src/test/resources/

Test ortamına ait yapılandırmaları ve test
verilerini içerir.

### ai-agent/

Yapay zekâ destekli test ajanının Python kaynak
kodlarını, prompt şablonlarını ve senaryo doğrulama
bileşenlerini içerir.

### performance-tests/

Performans ve yük testi senaryolarını içerir.

### pom.xml

Maven bağımlılıklarını ve build yapılandırmalarını
içerir.

### Dockerfile

Uygulamanın Docker image oluşturma adımlarını içerir.

### docker-compose.yml

Yerel uygulama ve veritabanı servislerinin
yapılandırmalarını içerir.

### .env.example

Kullanılması gereken ortam değişkenlerinin gerçek
gizli değerler içermeyen örneklerini içerir.

### .gitignore

Git tarafından takip edilmemesi gereken dosya ve
dizinleri tanımlar.

### README.md

Projenin tanıtımı, kullanılan teknolojiler, kurulum,
çalıştırma ve test adımlarını içerir.

## 18. Sürüm Kontrolü ve Geliştirme Yaklaşımı

Kaynak kod yönetimi Git ve GitHub üzerinden
gerçekleştirilecektir.

Proje bireysel olarak geliştirileceği için çalışmalar
doğrudan main dalı üzerinden yürütülecektir.

Her geliştirme aşamasında ilgili özellikler
geliştirilecek, testler gerçekleştirilecek ve
değişiklikler Git üzerinden sürümlendirilecektir.

GitHub deposuna yapılan kod gönderimleri otomatik
CI/CD sürecini tetikleyecektir.

Geliştirme sürecinde kullanılan yapay zekâ promptları
prompts klasörü içerisinde saklanacak ve kaynak
kodla birlikte sürümlendirilecektir.

Commit mesajlarında yapılan değişikliğin amacını
belirten standart ifadeler kullanılacaktır.

- feat
- fix
- test
- docs
- refactor
- build
- ci
- chore
- style
Her commit belirli bir geliştirme amacını temsil
edecek şekilde oluşturulacaktır.

## 19. Mimari Tasarım İlkeleri

Projenin geliştirilmesi sırasında aşağıdaki yazılım
tasarım ilkeleri dikkate alınacaktır.

### Single Responsibility Principle (SRP)

Her sınıf belirli bir sorumluluğa sahip olacaktır.

### Dependency Inversion Principle (DIP)

Bileşenler arasındaki bağımlılıklar uygun soyutlamalar
üzerinden yönetilecektir.

### Dependency Injection (DI)

Sınıfların ihtiyaç duyduğu bağımlılıklar constructor
injection yöntemiyle sağlanacaktır.

### Don't Repeat Yourself (DRY)

Tekrarlanan kodlar ortak bileşenler içerisinde
yönetilecektir.

### Keep It Simple (KISS)

Gereksiz mimari karmaşıklıktan kaçınılacaktır.

### Separation of Concerns (SoC)

Sunum, iş mantığı, veri erişimi ve güvenlik
sorumlulukları birbirinden ayrılacaktır.

## 20. Mimari Kararların Değerlendirilmesi

Belirlenen teknik mimari, uygulamanın geliştirilmesi,
test edilmesi ve dağıtılması süreçlerinin birlikte
yönetilmesini destekleyecek şekilde tasarlanmıştır.

Geliştirme sırasında ihtiyaç duyulan mimari
değişiklikler ilgili proje belgelerine yansıtılacaktır.