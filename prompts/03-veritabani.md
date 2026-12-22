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