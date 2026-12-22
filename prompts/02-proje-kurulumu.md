# 02 – Proje Kurulumu ve Altyapı Promptları

Bu belgede BulTeslim uygulamasının başlangıç
altyapısının oluşturulması sırasında gerçekleştirilen
çalışmalar geriye dönük olarak yeniden kullanılabilir
promptlar şeklinde düzenlenmiştir.

## P-2.1 – Geliştirme Ortamının Hazırlanması

BulTeslim isimli Java tabanlı web uygulaması için
macOS işletim sistemi üzerinde bir geliştirme
ortamı hazırla.

Uygulama Apple Silicon işlemcili bir bilgisayar
üzerinde geliştirilecektir.

Aşağıdaki araçların kurulu olup olmadığını kontrol
etmek için gerekli terminal komutlarını açıkla.

- Java 17
- Apache Maven
- Git
- Docker Desktop
- Docker Compose
- PostgreSQL

Java ve Maven tarafından kullanılan Java sürümlerini
karşılaştır.

Farklı Java sürümlerinin kullanılması durumunda
JAVA_HOME ve PATH ortam değişkenlerini Java 17
kullanılacak şekilde yapılandır.

Docker servisinin çalışıp çalışmadığını kontrol et.

Mevcut Java projelerini ve sistem yapılandırmalarını
koruyarak geliştirme ortamını hazırla.

### Beklenen Çıktılar

- Java 17 geliştirme ortamı
- Java 17 ile çalışan Maven
- Çalışır durumda Docker Desktop
- Kullanılabilir Docker Compose
- Doğrulanmış Git kurulumu

## P-2.2 – GitHub Deposunun Hazırlanması

BulTeslim uygulaması için oluşturulmuş mevcut
GitHub deposunu yerel geliştirme ortamına aktar.

GitHub deposu

https://github.com/zeynepp2003/bulteslim

Proje klasörünü masaüstünde konumlandır.

Mevcut README.md dosyasını, proje dokümantasyonunu
ve Git geçmişini koru.

Aşağıdaki işlemler için gerekli Git komutlarını oluştur.

- Repository klonlama
- Yerel çalışma dizinine geçiş
- Git durumunu kontrol etme
- Uzak depo bağlantısını kontrol etme
- Commit geçmişini görüntüleme
- Git kullanıcı kimliğini kontrol etme
- Değişiklikleri sürümlendirme
- GitHub deposuna gönderme

Geliştirme sürecinde doğrudan main dalı üzerinden
ilerlenecek şekilde sürüm kontrol yaklaşımını düzenle.

Her geliştirme aşaması için anlamlı ve açıklayıcı
commit mesajları kullanılmasını sağla.

### Beklenen Çıktılar

- Yerel Git deposu
- GitHub bağlantısı
- Korunmuş proje dokümantasyonu
- Kullanıma hazır main dalı

## P-2.3 – Spring Boot Projesinin Oluşturulması

BulTeslim isimli kampüs kayıp ve bulunan eşya
yönetim sistemi için Spring Initializr kullanarak
bir Spring Boot projesi oluştur.

Aşağıdaki proje yapılandırmasını kullan.

- Project: Maven
- Language: Java
- Spring Boot: 4.2.1
- Group: com.bulteslim
- Artifact: bulteslim
- Name: BulTeslim
- Packaging: Jar
- Configuration: Properties
- Java: 17
- Package Name: com.bulteslim

Proje açıklamasını Kampüs Kayıp ve Bulunan Eşya
Yönetim Sistemi olarak belirle.

Aşağıdaki bağımlılıkları projeye dahil et.

### Spring Web

REST API geliştirme, HTTP isteklerini karşılama
ve web servislerinin oluşturulması için kullan.

### Spring Data JPA

Veritabanı işlemlerinin yönetilmesi ve Java
nesnelerinin ilişkisel veritabanı tablolarıyla
eşleştirilmesi için kullan.

### PostgreSQL Driver

Spring Boot uygulamasının PostgreSQL veritabanına
bağlanabilmesi için kullan.

### Spring Security

Kimlik doğrulama, rol bazlı yetkilendirme ve
korumalı API işlemleri için kullan.

### Validation

Kullanıcı girdilerinin ve API isteklerinin
doğrulanması için kullan.

### Flyway Migration

Veritabanı şema değişikliklerinin sürümlendirilmesi
ve yönetilmesi için kullan.

### Spring Boot Actuator

Uygulamanın sağlık durumunun kontrol edilmesi
ve dağıtım sonrası doğrulama işlemleri için kullan.

### Testcontainers

Docker üzerinden izole PostgreSQL test ortamlarının
oluşturulması için kullan.

Frontend geliştirmesinde HTML, CSS ve JavaScript
kullanılacağı için Thymeleaf bağımlılığı ekleme.

Lombok kullanma.

Maven Wrapper dosyalarının oluşturulmasını sağla.

### Beklenen Çıktılar

- pom.xml
- mvnw
- mvnw.cmd
- .mvn/wrapper/maven-wrapper.properties
- .gitignore
- .gitattributes
- src/main/java
- src/main/resources
- src/test/java

## P-2.4 – Spring Boot Projesinin Mevcut Depoya Aktarılması

Spring Initializr üzerinden oluşturulan Spring Boot
projesini mevcut GitHub deposuna aktar.

İndirilen proje klasörü

~/Downloads/bulteslim

Mevcut Git deposu

~/Desktop/bulteslim

İki klasörün aynı isme sahip olduğunu dikkate al.

Mevcut Git deposunun içerisine ikinci bir bulteslim
klasörü oluşturma.

Spring Boot projesinin içeriğini doğrudan mevcut
proje kök dizinine aktar.

macOS terminalinde rsync komutunu kullan.

Gizli dosya ve klasörlerin de aktarılmasını sağla.

Mevcut dosyaların üzerine yazılmasını engelle.

Aşağıdaki dosya ve klasörleri koru.

- .git
- README.md
- docs

Aktarım sonrasında proje dizinini ve Git durumunu
kontrol etmek için gerekli komutları oluştur.

### Beklenen Çıktılar

- Korunmuş Git geçmişi
- Korunmuş proje belgeleri
- Aktarılmış Maven Wrapper
- Aktarılmış Spring Boot kaynak kodları
- Tek bir proje kök dizini

## P-2.5 – Maven Yapılandırmasının Düzenlenmesi

BulTeslim uygulamasının Spring Initializr tarafından
oluşturulan pom.xml dosyasını incele.

Proje bilgilerini aşağıdaki şekilde düzenle.

- Name: BulTeslim
- Description: Kampüs Kayıp ve Bulunan Eşya Yönetim Sistemi
- URL: https://github.com/zeynepp2003/bulteslim
- Java Version: 17

Kullanılmayan boş proje metadata alanlarını kaldır.

Spring Boot tarafından yönetilen bağımlılık
sürümlerini koru.

Aşağıdaki bağımlılıkların mevcut olduğunu doğrula.

- spring-boot-starter-actuator
- spring-boot-starter-data-jpa
- spring-boot-starter-flyway
- spring-boot-starter-security
- spring-boot-starter-validation
- spring-boot-starter-webmvc
- flyway-database-postgresql
- postgresql
- spring-boot-testcontainers
- testcontainers-junit-jupiter
- testcontainers-postgresql

Spring Boot tarafından oluşturulan test
bağımlılıklarını koru.

Test amaçlı bağımlılıkların test scope içerisinde
tanımlanmasını sağla.

Spring Boot Maven Plugin yapılandırmasını doğrula.

### Beklenen Çıktılar

- Düzenlenmiş pom.xml
- Java 17 uyumlu proje yapılandırması
- Maven tarafından yönetilen bağımlılıklar
- Korunmuş test bağımlılıkları

## P-2.6 – Uygulama Başlangıç Yapısının Hazırlanması

BulTeslim uygulamasının ana başlangıç sınıfını
com.bulteslim paketi içerisinde oluştur.

Ana sınıfın adı BulteslimApplication olmalıdır.

Spring Boot uygulamasının başlatılması için
@SpringBootApplication anotasyonunu kullan.

main metodu içerisinde SpringApplication.run
metodunu çağır.

Uygulama yapılandırma dosyasını aşağıdaki
konumda oluştur.

src/main/resources/application.properties

Başlangıç aşamasında uygulama adını bulteslim
olarak tanımla.

Veritabanı bağlantı bilgilerini ve hassas
yapılandırma değerlerini kaynak kod içerisine
sabit olarak ekleme.

### Beklenen Çıktılar

- BulteslimApplication.java
- application.properties
- Çalıştırılabilir Spring Boot başlangıç yapısı

## P-2.7 – Maven Wrapper ve İlk Derleme

BulTeslim uygulamasında Maven Wrapper kullanarak
projenin derlenmesini sağla.

Yerel bilgisayarda kurulu Maven sürümünden
bağımsız olarak proje içerisinde tanımlanan
Maven Wrapper sürümünü kullan.

Aşağıdaki işlemleri gerçekleştir.

- Maven Wrapper sürümünü kontrol et.
- Kullanılan Java sürümünü doğrula.
- Maven bağımlılıklarını indir.
- Önceki derleme çıktılarını temizle.
- Java kaynak kodlarını derle.
- Derleme sonucunu kontrol et.

Sürüm kontrolü için aşağıdaki komutu kullan.

    ./mvnw -version

Derleme işlemi için aşağıdaki komutu kullan.

    ./mvnw clean compile

Derleme sırasında oluşabilecek bağımlılık ve
Java sürümü hatalarının nedenlerini açıkla.

### Beklenen Çıktılar

- Java 17 ile çalışan Maven Wrapper
- İndirilmiş Maven bağımlılıkları
- Derlenmiş Java kaynak kodları
- BUILD SUCCESS sonucu

## P-2.8 – PostgreSQL Testcontainers Yapılandırması

BulTeslim uygulamasının entegrasyon testlerinde
kullanılmak üzere Testcontainers yapılandırması
oluştur.

Gerçek geliştirme ve üretim veritabanlarından
bağımsız bir PostgreSQL test ortamı hazırla.

Test yapılandırmasını aşağıdaki konumda oluştur.

src/test/java/com/bulteslim/TestcontainersConfiguration.java

Aşağıdaki Spring Boot bileşenlerini kullan.

- @TestConfiguration
- @Bean
- @ServiceConnection
- PostgreSQLContainer
- DockerImageName

PostgreSQL Docker imajını postgres:17 olarak belirle.

Sürüm değişikliklerinden kaynaklanabilecek
uyumsuzlukları azaltmak için latest etiketi kullanma.

Test ortamının bağlantı bilgilerinin Spring Boot
tarafından otomatik olarak alınmasını sağla.

Testlerin tamamlanmasının ardından geçici
container kaynaklarının temizlenmesini sağla.

### Beklenen Çıktılar

- TestcontainersConfiguration.java
- PostgreSQL 17 test container yapılandırması
- İzole test veritabanı
- Otomatik bağlantı yönetimi

## P-2.9 – Spring Boot Başlangıç Testinin Oluşturulması

BulTeslim uygulamasının Spring Boot application
context yapısının başarıyla yüklenebildiğini
doğrulayan bir entegrasyon testi oluştur.

Test sınıfını aşağıdaki konumda oluştur.

src/test/java/com/bulteslim/BulteslimApplicationTests.java

Aşağıdaki anotasyonları kullan.

- @SpringBootTest
- @Import
- @Test

TestcontainersConfiguration sınıfını test ortamına
dahil et.

contextLoads isimli bir test metodu oluştur.

Spring Boot uygulama bağlamının yüklenmesi sırasında
hata oluşması durumunda testin başarısız olmasını sağla.

Test ortamını kullanarak uygulamanın başlatılabilmesi
için TestBulteslimApplication.java sınıfını oluştur.

### Beklenen Çıktılar

- BulteslimApplicationTests.java
- TestBulteslimApplication.java
- Çalıştırılabilir entegrasyon testi

## P-2.10 – İlk Test Çalıştırmasının Gerçekleştirilmesi

BulTeslim uygulamasının başlangıç entegrasyon
testini Maven Wrapper üzerinden çalıştır.

Docker servisinin çalışır durumda olduğunu doğrula.

Testcontainers tarafından PostgreSQL test
ortamının oluşturulmasını sağla.

Aşağıdaki komutla testleri çalıştır.

    ./mvnw clean test

Test sonuçlarında aşağıdaki bilgileri incele.

- Çalıştırılan test sayısı
- Başarısız test sayısı
- Hata sayısı
- Atlanan test sayısı
- Toplam çalışma süresi
- Maven çalışma sonucu

Başarısızlık durumunda hata kayıtlarını analiz et
ve olası çözüm yollarını açıkla.

### Beklenen Çıktılar

- Test ortamının oluşturulması
- Spring Boot uygulama bağlamının yüklenmesi
- Entegrasyon testinin başarılı olması
- Maven test raporlarının oluşturulması

## P-2.11 – İlk Altyapı Değişikliklerinin Sürümlendirilmesi

BulTeslim uygulamasının başlangıç altyapısını
Git üzerinden sürümlendir.

Aşağıdaki dosya ve klasörlerin Git tarafından
takip edilmesini sağla.

- .gitattributes
- .gitignore
- .mvn
- mvnw
- mvnw.cmd
- pom.xml
- src

Derleme sonucunda oluşan target klasörünü
Git deposuna dahil etme.

IDE yapılandırmalarını, geçici dosyaları ve
hassas bilgileri Git deposu dışında tut.

Commit öncesinde Git durumunu kontrol et.

Anlamlı bir commit mesajı oluştur ve değişiklikleri
GitHub deposuna aktar.

Başlangıç altyapısının geliştirilmesi sırasında
feature/project-setup dalı kullanılmıştır.

İlk derleme ve entegrasyon testinin başarılı
olmasının ardından bu dal main dalıyla
birleştirilmiştir.

Sonraki geliştirme çalışmalarının doğrudan main
dalı üzerinden yürütülmesi kararlaştırılmıştır.

### Beklenen Çıktılar

- Sürümlendirilmiş Spring Boot altyapısı
- GitHub deposuna aktarılmış kaynak kodlar
- Korunmuş proje dokümantasyonu
- Güncel main dalı

## 3. Gerçekleştirilen Doğrulama Sonuçları

### Geliştirme Ortamı

- İşletim sistemi: macOS
- İşlemci mimarisi: Apple Silicon
- Java: 17.0.19
- Maven Wrapper: 3.10.2
- Spring Boot: 4.2.1
- PostgreSQL test imajı hedefi: postgres:17

### İlk Derleme Sonucu

- Komut: ./mvnw clean compile
- Sonuç: BUILD SUCCESS
- Toplam süre: 11.263 saniye

### İlk Entegrasyon Testi Sonucu

- Komut: ./mvnw clean test
- Çalıştırılan test sayısı: 1
- Başarısız test sayısı: 0
- Hata sayısı: 0
- Atlanan test sayısı: 0
- Toplam süre: 31.783 saniye
- Sonuç: BUILD SUCCESS