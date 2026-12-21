# 01 – Proje Kapsamı

## 1. Projenin Adı

BulTeslim – Kampüs Kayıp Eşya ve Teslim Yönetim Sistemi

## 2. Projenin Tanımı

BulTeslim, üniversite kampüslerinde kaybolan ve bulunan
eşyaların kayıt altına alınmasını, ilgili ilanların
yayınlanmasını, sahiplik taleplerinin değerlendirilmesini
ve eşyaların sahiplerine teslim edilmesini sağlayan
Java tabanlı bir web uygulamasıdır.

Sistem, öğrenciler ile yetkili görevliler arasındaki
kayıp eşya yönetim sürecini merkezi bir platform
üzerinden yürütmektedir.

Proje, Yazılım Doğrulama ve Geçerleme dersi kapsamında
geliştirilecek olup yazılım test otomasyonu, sürekli
entegrasyon, sürekli dağıtım ve yapay zekâ destekli
test süreçlerini kapsamaktadır.

## 3. Problem Tanımı

Üniversite kampüslerinde kaybolan eşyaların sahiplerine
ulaştırılması sürecinde çeşitli problemler yaşanmaktadır.

- Kayıp ve bulunan eşya bilgilerinin farklı kanallarda
  paylaşılması
- İlanların düzenli olarak takip edilememesi
- Eşyanın gerçek sahibinin doğrulanmasında yaşanan zorluklar
- Aynı eşya için birden fazla kişinin talepte bulunabilmesi
- Teslim işlemlerinin kayıt altına alınmaması
- Teslim sürecinin takip edilememesi
- Kişisel bilgilerin kontrolsüz şekilde paylaşılması

BulTeslim, bu problemlerin çözümüne yönelik merkezi,
izlenebilir ve yetkilendirme mekanizmalarına sahip
bir sistem sunmayı amaçlamaktadır.

## 4. Projenin Amaçları

### 4.1. Uygulama Amaçları

- Kayıp ve bulunan eşya ilanlarını merkezi bir sistemde toplamak
- Öğrencilerin ilgili eşyalara kolayca ulaşmasını sağlamak
- Eşyaların sahiplik doğrulama sürecini desteklemek
- Teslim taleplerinin yetkili görevliler tarafından
  değerlendirilmesini sağlamak
- Hatalı ve mükerrer teslim işlemlerini önlemek
- Teslim süreçlerinin izlenebilirliğini sağlamak
- Kullanıcıların kişisel bilgilerinin korunmasını sağlamak

### 4.2. Teknik ve Akademik Amaçlar

- Java tabanlı bir web uygulaması geliştirmek
- Katmanlı ve modüler bir yazılım mimarisi oluşturmak
- Gereksinimler ile test senaryoları arasında
  izlenebilirlik sağlamak
- JUnit ile birim testleri geliştirmek
- Servis, API ve veritabanı entegrasyonlarını test etmek
- Selenium ile kullanıcı senaryolarını otomatikleştirmek
- Kod kapsama oranlarını ölçmek
- Yapay zekâ destekli bir test ajanı geliştirmek
- CI/CD süreçlerini otomatikleştirmek
- Başarısız testlerin dağıtım sürecini engellemesini sağlamak
- Test sonuçlarını raporlamak
- Başarılı sürümlerin otomatik olarak dağıtılmasını sağlamak

## 5. Hedef Kullanıcılar

Sistem üç temel kullanıcı rolünden oluşacaktır.

### 5.1. Öğrenci (STUDENT)

Kampüs içerisinde eşya kaybeden veya eşya bulan
kullanıcıları temsil eder.

Öğrenciler aşağıdaki işlemleri gerçekleştirebilir.

- Sisteme kayıt olma ve giriş yapma
- Profil bilgilerini görüntüleme ve güncelleme
- Kayıp eşya ilanı oluşturma
- Bulunan eşya ilanı oluşturma
- İlanları listeleme ve filtreleme
- İlan detaylarını görüntüleme
- Kendi ilanlarını yönetme
- Bulunan eşya için teslim talebi oluşturma
- Sahiplik doğrulaması için açıklama sunma
- Teslim taleplerinin durumunu takip etme
- Bekleyen teslim taleplerini iptal etme

### 5.2. Görevli (STAFF)

Kayıp eşya ve teslim süreçlerini yöneten yetkili
kullanıcıları temsil eder.

Görevliler aşağıdaki işlemleri gerçekleştirebilir.

- Sisteme giriş yapma
- İlanları görüntüleme ve denetleme
- Bulunan eşyaların teslim alınmasını kaydetme
- Teslim taleplerini inceleme
- Sahiplik açıklamalarını değerlendirme
- Teslim taleplerini onaylama veya reddetme
- Ret gerekçesi oluşturma
- Fiziksel teslim işlemini tamamlama
- Teslim geçmişini görüntüleme

### 5.3. Yönetici (ADMIN)

Sistemin kullanıcı ve yetki yönetiminden sorumlu
kullanıcıları temsil eder.

Yöneticiler aşağıdaki işlemleri gerçekleştirebilir.

- Kullanıcıları görüntüleme
- Kullanıcı rollerini yönetme
- Görevli yetkisi tanımlama
- Kullanıcı hesaplarını aktif veya pasif duruma getirme
- Sistem kayıtlarını görüntüleme

## 6. Proje Kapsamındaki Modüller

### 6.1. Kimlik Doğrulama ve Yetkilendirme

- Kullanıcı kaydı
- Kullanıcı girişi
- Güvenli parola saklama
- Rol tabanlı erişim kontrolü
- Yetkisiz erişimlerin engellenmesi

### 6.2. Kullanıcı Yönetimi

- Profil görüntüleme
- Profil güncelleme
- Kullanıcı listeleme
- Rol yönetimi
- Hesap durumu yönetimi

### 6.3. Eşya ve İlan Yönetimi

- Kayıp eşya ilanı oluşturma
- Bulunan eşya ilanı oluşturma
- İlan güncelleme
- İlan kaldırma
- İlan detaylarını görüntüleme
- İlan durumlarını yönetme
- Eşya fotoğrafı ekleme

### 6.4. Arama ve Filtreleme

- Anahtar kelime ile arama
- Kategoriye göre filtreleme
- Konuma göre filtreleme
- Tarih aralığına göre filtreleme
- İlan türüne göre filtreleme
- İlan durumuna göre filtreleme

### 6.5. Teslim Talebi Yönetimi

- Teslim talebi oluşturma
- Sahiplik açıklaması ekleme
- Talep durumunu görüntüleme
- Bekleyen talebi iptal etme
- Talep inceleme
- Talep onaylama
- Talep reddetme
- Mükerrer talepleri önleme

### 6.6. Fiziksel Teslim Yönetimi

- Bulunan eşyanın görevliye bırakılmasını kaydetme
- Onaylanan teslim taleplerini görüntüleme
- Teslim işlemini doğrulama
- Teslim tarihini kaydetme
- Teslim işlemini gerçekleştiren görevliyi kaydetme
- Aynı eşyanın birden fazla kez teslim edilmesini önleme
- Teslim geçmişini görüntüleme

### 6.7. Test Otomasyonu ve CI/CD

- Birim testleri
- Entegrasyon testleri
- REST API testleri
- Uçtan uca kullanıcı testleri
- Kod kapsama analizi
- Otomatik test raporlama
- Otomatik build ve deployment işlemleri
- Dağıtım sonrası uygulama doğrulaması

### 6.8. Yapay Zekâ Destekli Test Ajanı

- Fonksiyonel gereksinimlerin analiz edilmesi
- Mevcut test senaryolarının incelenmesi
- Eksik test durumlarının belirlenmesi
- Yeni test senaryolarının oluşturulması
- Belirlenen senaryoların kontrollü şekilde çalıştırılması
- Beklenen ve gerçekleşen sonuçların karşılaştırılması
- Test hatalarının analiz edilmesi
- Test sonuçlarının raporlanması

## 7. Temel Kullanım Senaryosu

1. Bir öğrenci kampüs içerisinde bir cüzdan bulur.
2. Sisteme giriş yapar.
3. Bulunan eşya ilanı oluşturur.
4. Cüzdanı kampüs kayıp eşya birimine teslim eder.
5. Görevli eşyanın teslim alındığını sisteme kaydeder.
6. Cüzdanını kaybeden öğrenci sisteme giriş yapar.
7. İlanları kategori ve konum bilgilerine göre filtreler.
8. İlgili ilanı görüntüler.
9. Cüzdanın kendisine ait olduğunu doğrulayabilecek
   bilgileri girerek teslim talebi oluşturur.
10. Görevli teslim talebini inceler.
11. Sahiplik bilgilerini yeterli bulursa talebi onaylar.
12. Öğrenci kayıp eşya birimine başvurur.
13. Görevli gerekli doğrulamaları gerçekleştirir.
14. Cüzdan öğrenciye teslim edilir.
15. Teslim işlemi sisteme kaydedilir.
16. İlgili ilan teslim edildi durumuna getirilir.
17. Aynı eşya için yeni teslim talebi oluşturulması engellenir.

## 8. Alternatif ve Hatalı Senaryolar

- Kullanıcının hatalı bilgilerle giriş yapması
- Zorunlu alanların boş bırakılması
- Geçersiz tarih bilgisi girilmesi
- Kullanıcının başka bir kullanıcıya ait ilanı değiştirmesi
- Kullanıcının kendi ilanına teslim talebi oluşturması
- Aynı kullanıcının aynı ilana birden fazla aktif
  teslim talebi oluşturması
- Görevliye bırakılmamış eşya için teslim işlemi yapılması
- Yetersiz sahiplik bilgisi nedeniyle talebin reddedilmesi
- Öğrencinin görevli yetkisi gerektiren işlemlere erişmesi
- Aynı eşya için birden fazla talebin onaylanması
- Teslim edilmiş eşya için yeni talep oluşturulması
- Aynı eşyanın eş zamanlı işlemlerle iki kişiye
  teslim edilmeye çalışılması

## 9. Proje Kapsamı Dışında Kalan Özellikler

Projenin test otomasyonu ve CI/CD hedeflerine
odaklanabilmesi amacıyla aşağıdaki özellikler
kapsam dışında tutulmuştur.

- Mobil uygulama
- Gerçek zamanlı mesajlaşma
- Harita ve canlı konum takibi
- SMS gönderimi
- Ödeme ve ödül sistemi
- Üniversitenin mevcut öğrenci bilgi sistemiyle entegrasyon
- Görüntü işleme ile eşya tanıma
- Yapay zekâ ile otomatik eşya eşleştirme
- Biyometrik kimlik doğrulama
- Çoklu üniversite desteği

## 10. Test ve CI/CD Süreci

Proje kapsamında aşağıdaki aşamalardan oluşan
otomatik bir CI/CD süreci uygulanacaktır.

1. Code Commit ve Push
2. Build
3. Unit Test
4. Integration Test
5. E2E Test
6. AI Agent Test
7. Deploy
8. Deployment Verification

Her aşama, kendisinden önceki aşamanın başarıyla
tamamlanmasına bağlı olacaktır.

Herhangi bir zorunlu test aşamasının başarısız olması
durumunda sonraki aşamalara geçilmeyecek ve uygulamanın
dağıtımı gerçekleştirilmeyecektir.

Test sonuçları ve hata raporları incelenebilir şekilde
saklanacaktır.

## 11. Başarı Kriterleri

- Tanımlanan temel kullanıcı senaryolarının çalışması
- Rol tabanlı yetkilendirmenin doğru uygulanması
- Geçersiz işlemlerin engellenmesi
- Veri bütünlüğünün korunması
- Gereksinimler ile test senaryolarının ilişkilendirilmesi
- Birim testlerinin başarıyla tamamlanması
- Entegrasyon testlerinin başarıyla tamamlanması
- Selenium testlerinin başarıyla tamamlanması
- Kod kapsama raporlarının oluşturulması
- AI test ajanının çalışması ve rapor üretmesi
- CI/CD sürecinin otomatik olarak tetiklenmesi
- Başarısız test durumunda dağıtımın engellenmesi
- Başarılı sürümün otomatik olarak dağıtılması
- Dağıtım sonrasında uygulamanın erişilebilirliğinin
  doğrulanması