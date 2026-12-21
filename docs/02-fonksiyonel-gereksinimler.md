# 02 – Fonksiyonel Gereksinimler

## 1. Amaç

Bu belge, BulTeslim uygulamasının gerçekleştirmesi gereken
fonksiyonları ve kullanıcı rollerine göre sistem davranışlarını
tanımlamaktadır.

Her gereksinim benzersiz bir FR (Functional Requirement)
kodu ile tanımlanmıştır.

Bu kodlar gereksinimlerin geliştirme, test ve doğrulama
süreçlerinde izlenebilirliğini sağlamak amacıyla kullanılacaktır.

## 2. Öncelik Seviyeleri

### Yüksek Öncelik

Sistemin temel işleyişi için gerekli özellikleri ifade eder.

### Orta Öncelik

Sistemin kullanımını ve yönetimini destekleyen özellikleri
ifade eder.

### Düşük Öncelik

İlerleyen sürümlerde değerlendirilebilecek özellikleri
ifade eder.

## 3. Kimlik Doğrulama ve Yetkilendirme

### FR-01 – Kullanıcı Kaydı

Sistem, öğrencilerin ad, soyad, e-posta ve parola
bilgileriyle kayıt olmasını sağlamalıdır.

**Öncelik:** Yüksek

### FR-02 – E-posta Benzersizliği

Sistem, aynı e-posta adresiyle birden fazla kullanıcı
kaydı oluşturulmasını engellemelidir.

**Öncelik:** Yüksek

### FR-03 – Varsayılan Kullanıcı Rolü

Sistem, kayıt sırasında kullanıcılara varsayılan olarak
STUDENT rolü atamalıdır.

**Öncelik:** Yüksek

### FR-04 – Kullanıcı Girişi

Sistem, kullanıcıların e-posta ve parola ile giriş
yapmasını sağlamalıdır.

**Öncelik:** Yüksek

### FR-05 – Hatalı Giriş Kontrolü

Sistem, hatalı giriş bilgilerinde erişimi reddetmelidir.

**Öncelik:** Yüksek

### FR-06 – Erişim Belirteci Oluşturma

Sistem, başarılı giriş sonrasında geçerli bir erişim
belirteci (JWT) oluşturmalıdır.

**Öncelik:** Yüksek

### FR-07 – Oturum Sonlandırma

Sistem, kullanıcıların oturumlarını sonlandırabilmesini
sağlamalıdır.

**Öncelik:** Yüksek

### FR-08 – Kimlik Doğrulama Kontrolü

Sistem, kimliği doğrulanmamış kullanıcıların korumalı
işlemlere erişmesini engellemelidir.

**Öncelik:** Yüksek

### FR-09 – Rol Tabanlı Yetkilendirme

Sistem, kullanıcıların yalnızca rollerine tanımlanan
işlemleri gerçekleştirmesine izin vermelidir.

**Öncelik:** Yüksek

### FR-10 – Pasif Hesap Kontrolü

Sistem, pasif kullanıcı hesaplarının giriş yapmasını
ve korumalı işlemlere erişmesini engellemelidir.

**Öncelik:** Yüksek

## 4. Kullanıcı Yönetimi

### FR-11 – Profil Görüntüleme

Kullanıcı kendi profil bilgilerini görüntüleyebilmelidir.

**Öncelik:** Yüksek

### FR-12 – Profil Güncelleme

Kullanıcı kendi ad ve soyad bilgilerini
güncelleyebilmelidir.

**Öncelik:** Orta

### FR-13 – Parola Değiştirme

Kullanıcı mevcut parolasını doğrulayarak parolasını
değiştirebilmelidir.

**Öncelik:** Orta

### FR-14 – Kullanıcı Listeleme

Yönetici sistemde kayıtlı kullanıcıları
listeleyebilmelidir.

**Öncelik:** Yüksek

### FR-15 – Kullanıcı Rolü Atama

Yönetici kullanıcılara STUDENT veya STAFF rolü
atayabilmelidir.

**Öncelik:** Yüksek

### FR-16 – Hesap Durumu Yönetimi

Yönetici kullanıcı hesaplarını aktif veya pasif
duruma getirebilmelidir.

**Öncelik:** Yüksek

### FR-17 – Kendi Rolünü Değiştirme Kısıtlaması

Sistem, kullanıcının kendi rolünü değiştirmesini
engellemelidir.

**Öncelik:** Yüksek

### FR-18 – Yönetici Hesabının Korunması

Sistem, yöneticinin kendi hesabını pasif duruma
getirmesini engellemelidir.

**Öncelik:** Yüksek

## 5. Eşya ve İlan Yönetimi

### FR-19 – Kayıp Eşya İlanı Oluşturma

Öğrenci kayıp eşya ilanı oluşturabilmelidir.

**Öncelik:** Yüksek

### FR-20 – Bulunan Eşya İlanı Oluşturma

Öğrenci bulunan eşya ilanı oluşturabilmelidir.

**Öncelik:** Yüksek

### FR-21 – İlan Bilgilerinin Alınması

Sistem ilan oluşturulurken başlık, açıklama, kategori,
konum, olay tarihi ve ilan türü bilgilerini almalıdır.

**Öncelik:** Yüksek

### FR-22 – Eşya Fotoğrafı Ekleme

Öğrenci ilana isteğe bağlı olarak eşya fotoğrafı
ekleyebilmelidir.

**Öncelik:** Orta

### FR-23 – Benzersiz İlan Numarası

Sistem her ilan için benzersiz bir ilan numarası
oluşturmalıdır.

**Öncelik:** Yüksek

### FR-24 – İlan Oluşturma Bilgilerinin Kaydedilmesi

Sistem ilanı oluşturan kullanıcıyı ve oluşturulma
zamanını otomatik olarak kaydetmelidir.

**Öncelik:** Yüksek

### FR-25 – İlan Listeleme

Kullanıcı erişimine açık ilanları listeleyebilmelidir.

**Öncelik:** Yüksek

### FR-26 – İlan Detaylarını Görüntüleme

Kullanıcı ilan detaylarını görüntüleyebilmelidir.

**Öncelik:** Yüksek

### FR-27 – Kişisel İlanları Görüntüleme

Öğrenci oluşturduğu ilanları ayrı bir sayfada
görüntüleyebilmelidir.

**Öncelik:** Yüksek

### FR-28 – İlan Güncelleme

Öğrenci iş kurallarının izin verdiği durumlarda
kendi ilanını güncelleyebilmelidir.

**Öncelik:** Yüksek

### FR-29 – İlan Kaldırma

Öğrenci iş kurallarının izin verdiği durumlarda
kendi ilanını kaldırabilmelidir.

**Öncelik:** Yüksek

### FR-30 – İlan Sahipliği Kontrolü

Sistem öğrencilerin başka kullanıcılara ait ilanları
değiştirmesini veya kaldırmasını engellemelidir.

**Öncelik:** Yüksek

### FR-31 – Uygunsuz İlanların Kaldırılması

Görevli uygunsuz ilanları gerekçe belirterek
yayından kaldırabilmelidir.

**Öncelik:** Yüksek

### FR-32 – İlan Durum Değişikliklerinin Kaydedilmesi

Sistem ilan durumundaki değişiklikleri kaydetmelidir.

**Öncelik:** Yüksek

### FR-33 – Zorunlu Alan Kontrolü

Sistem zorunlu alanları eksik olan ilanların
oluşturulmasını engellemelidir.

**Öncelik:** Yüksek

### FR-34 – Olay Tarihi Doğrulaması

Sistem gelecek tarihli kayıp veya bulunan eşya
ilanlarının oluşturulmasını engellemelidir.

**Öncelik:** Yüksek

### FR-35 – Kayıp Eşya İlanını Kapatma

Öğrenci kendisine ait kayıp eşya ilanını eşyanın
bulunduğunu belirterek kapatabilmelidir.

**Öncelik:** Orta

## 6. Arama ve Filtreleme

### FR-36 – Anahtar Kelime ile Arama

Kullanıcı ilan başlığı ve açıklaması üzerinden
anahtar kelime ile arama yapabilmelidir.

**Öncelik:** Yüksek

### FR-37 – Kategoriye Göre Filtreleme

Kullanıcı ilanları kategoriye göre filtreleyebilmelidir.

**Öncelik:** Yüksek

### FR-38 – Konuma Göre Filtreleme

Kullanıcı ilanları kampüs konumuna göre
filtreleyebilmelidir.

**Öncelik:** Yüksek

### FR-39 – Tarih Aralığına Göre Filtreleme

Kullanıcı ilanları olay tarihine göre belirli bir
tarih aralığında filtreleyebilmelidir.

**Öncelik:** Orta

### FR-40 – İlan Türüne Göre Filtreleme

Kullanıcı ilanları kayıp veya bulunan eşya türüne
göre filtreleyebilmelidir.

**Öncelik:** Yüksek

### FR-41 – İlan Durumuna Göre Filtreleme

Kullanıcı ilanları erişebildiği ilan durumlarına
göre filtreleyebilmelidir.

**Öncelik:** Orta

### FR-42 – Çoklu Filtreleme

Kullanıcı birden fazla filtreyi aynı anda
uygulayabilmelidir.

**Öncelik:** Yüksek

### FR-43 – Filtreleri Temizleme

Kullanıcı uyguladığı filtreleri temizleyebilmelidir.

**Öncelik:** Orta

### FR-44 – Arama Sonucu Bilgilendirmesi

Sistem arama kriterlerine uygun ilan bulunamadığında
kullanıcıya bilgilendirme mesajı göstermelidir.

**Öncelik:** Orta

## 7. Teslim Talebi Yönetimi

### FR-45 – Teslim Talebi Oluşturma

Öğrenci teslim talebine açık bulunan eşya ilanları
için teslim talebi oluşturabilmelidir.

**Öncelik:** Yüksek

### FR-46 – Sahiplik Açıklaması

Sistem teslim talebi oluşturulurken sahiplik
doğrulamasına yönelik açıklama alınmasını
zorunlu tutmalıdır.

**Öncelik:** Yüksek

### FR-47 – Kendi İlanına Talep Gönderme Kısıtlaması

Sistem öğrencinin kendi oluşturduğu ilana teslim
talebi göndermesini engellemelidir.

**Öncelik:** Yüksek

### FR-48 – Kayıp İlanlarına Talep Kısıtlaması

Sistem kayıp eşya ilanlarına teslim talebi
oluşturulmasını engellemelidir.

**Öncelik:** Yüksek

### FR-49 – Mükerrer Talep Kontrolü

Sistem aynı öğrencinin aynı ilana birden fazla
aktif teslim talebi oluşturmasını engellemelidir.

**Öncelik:** Yüksek

### FR-50 – Başlangıç Talep Durumu

Sistem yeni oluşturulan teslim taleplerini
beklemede durumunda kaydetmelidir.

**Öncelik:** Yüksek

### FR-51 – Teslim Taleplerini Görüntüleme

Öğrenci kendi teslim taleplerini ve durumlarını
görüntüleyebilmelidir.

**Öncelik:** Yüksek

### FR-52 – Teslim Talebini İptal Etme

Öğrenci beklemede durumundaki teslim talebini
iptal edebilmelidir.

**Öncelik:** Yüksek

### FR-53 – Teslim Taleplerini Listeleme

Görevli teslim taleplerini listeleyebilmelidir.

**Öncelik:** Yüksek

### FR-54 – Teslim Talebi Detaylarını İnceleme

Görevli teslim talebinin detaylarını ve sahiplik
açıklamasını görüntüleyebilmelidir.

**Öncelik:** Yüksek

### FR-55 – Teslim Talebini Onaylama

Görevli uygun teslim talebini onaylayabilmelidir.

**Öncelik:** Yüksek

### FR-56 – Teslim Talebini Reddetme

Görevli teslim talebini gerekçe belirterek
reddedebilmelidir.

**Öncelik:** Yüksek

### FR-57 – Ret Gerekçesi Kontrolü

Sistem gerekçe girilmeden teslim talebinin
reddedilmesini engellemelidir.

**Öncelik:** Yüksek

### FR-58 – Ret Gerekçesini Görüntüleme

Öğrenci kendi reddedilen talebinin ret gerekçesini
görüntüleyebilmelidir.

**Öncelik:** Orta

### FR-59 – Tekil Talep Onayı

Sistem aynı eşya için birden fazla talebin
onaylanmasını engellemelidir.

**Öncelik:** Yüksek

### FR-60 – Diğer Taleplerin Otomatik Reddedilmesi

Sistem bir talep onaylandığında aynı ilana ait
diğer bekleyen talepleri otomatik olarak gerekçeli
biçimde reddetmelidir.

**Öncelik:** Yüksek

### FR-61 – Talep Değerlendirme Bilgilerinin Kaydedilmesi

Sistem talebi değerlendiren görevliyi ve
değerlendirme zamanını kaydetmelidir.

**Öncelik:** Yüksek

### FR-62 – Tekrar Değerlendirme Kontrolü

Sistem onaylanmış, reddedilmiş veya iptal edilmiş
taleplerin tekrar değerlendirilmesini engellemelidir.

**Öncelik:** Yüksek

### FR-63 – Teslim Talebi Gizliliği

Sistem öğrencilerin başka öğrencilere ait teslim
taleplerini ve sahiplik açıklamalarını
görüntülemesini engellemelidir.

**Öncelik:** Yüksek

### FR-64 – Kapalı İlanlara Talep Kısıtlaması

Sistem teslim edilmiş veya yayından kaldırılmış
eşyalara yeni teslim talebi oluşturulmasını
engellemelidir.

**Öncelik:** Yüksek

## 8. Fiziksel Teslim Yönetimi

### FR-65 – Eşyanın Birime Teslim Alınması

Görevli bulunan eşyanın kayıp eşya birimine
bırakıldığını kaydedebilmelidir.

**Öncelik:** Yüksek

### FR-66 – Teslim Alma Bilgilerinin Kaydedilmesi

Sistem eşyanın teslim alınma tarihini ve teslim
alan görevliyi kaydetmelidir.

**Öncelik:** Yüksek

### FR-67 – Eşyanın Birimde Bulunma Kontrolü

Sistem kayıp eşya birimine bırakılmamış eşyalar
için teslim talebinin onaylanmasını engellemelidir.

**Öncelik:** Yüksek

### FR-68 – Fiziksel Teslim Bekleyen Talepler

Görevli onaylanmış ve fiziksel teslimi bekleyen
talepleri görüntüleyebilmelidir.

**Öncelik:** Yüksek

### FR-69 – Fiziksel Teslim İşlemi

Görevli sahiplik doğrulamasının ardından fiziksel
teslim işlemini tamamlayabilmelidir.

**Öncelik:** Yüksek

### FR-70 – Talep Onayı Kontrolü

Sistem onaylanmamış talepler için fiziksel teslim
işlemini engellemelidir.

**Öncelik:** Yüksek

### FR-71 – Teslim Bilgilerinin Kaydedilmesi

Sistem teslim edilen eşyayı, teslim alan öğrenciyi,
işlemi yapan görevliyi ve teslim zamanını
kaydetmelidir.

**Öncelik:** Yüksek

### FR-72 – İlan Durumunun Güncellenmesi

Sistem fiziksel teslim sonrasında ilgili ilanı
teslim edildi durumuna getirmelidir.

**Öncelik:** Yüksek

### FR-73 – Talep Durumunun Güncellenmesi

Sistem fiziksel teslim sonrasında ilgili talebi
tamamlandı durumuna getirmelidir.

**Öncelik:** Yüksek

### FR-74 – Mükerrer Teslim Kontrolü

Sistem aynı eşyanın birden fazla kez teslim
edilmesini engellemelidir.

**Öncelik:** Yüksek

### FR-75 – Teslim Geçmişini Listeleme

Görevli geçmiş teslim işlemlerini
listeleyebilmelidir.

**Öncelik:** Orta

### FR-76 – Kişisel Teslim Geçmişi

Öğrenci kendisine yapılan teslim işlemlerini
görüntüleyebilmelidir.

**Öncelik:** Orta

### FR-77 – Eş Zamanlı Teslim Kontrolü

Sistem aynı eşya için gerçekleştirilen eş zamanlı
teslim işlemlerinde yalnızca bir işlemin başarılı
olmasını sağlamalıdır.

**Öncelik:** Yüksek

## 9. Sistem Kayıtları ve Denetim

### FR-78 – Rol Değişikliklerinin Kaydedilmesi

Sistem kullanıcı rolü değişikliklerini kaydetmelidir.

**Öncelik:** Orta

### FR-79 – Hesap Durumu Değişikliklerinin Kaydedilmesi

Sistem hesap aktivasyon ve pasifleştirme işlemlerini
kaydetmelidir.

**Öncelik:** Orta

### FR-80 – İlan Kaldırma Kayıtları

Sistem ilan kaldırma işlemlerini ve gerekçelerini
kaydetmelidir.

**Öncelik:** Orta

### FR-81 – Talep Durumu Değişikliklerinin Kaydedilmesi

Sistem teslim taleplerine ilişkin durum
değişikliklerini kaydetmelidir.

**Öncelik:** Yüksek

### FR-82 – Kritik İşlemlerin Kaydedilmesi

Sistem kritik işlemler için işlemi gerçekleştiren
kullanıcıyı ve işlem zamanını kaydetmelidir.

**Öncelik:** Yüksek

### FR-83 – Sistem Kayıtlarını Görüntüleme

Yönetici sistem işlem kayıtlarını
görüntüleyebilmelidir.

**Öncelik:** Orta

### FR-84 – Denetim Kayıtlarının Korunması

Sistem normal kullanıcıların denetim kayıtlarını
değiştirmesini veya silmesini engellemelidir.

**Öncelik:** Yüksek

## 10. Test Otomasyonu ve CI/CD Gereksinimleri

### FR-85 – Otomatik Pipeline Tetikleme

Sistem GitHub deposuna yapılan ilgili kod
gönderimlerinde CI/CD sürecini otomatik olarak
başlatmalıdır.

**Öncelik:** Yüksek

### FR-86 – Otomatik Derleme

Pipeline Maven aracılığıyla projeyi otomatik
olarak derlemelidir.

**Öncelik:** Yüksek

### FR-87 – Birim Testlerinin Çalıştırılması

Pipeline JUnit birim testlerini otomatik olarak
çalıştırmalıdır.

**Öncelik:** Yüksek

### FR-88 – Entegrasyon Testlerinin Çalıştırılması

Pipeline API ve veritabanı entegrasyon testlerini
otomatik olarak çalıştırmalıdır.

**Öncelik:** Yüksek

### FR-89 – Uçtan Uca Testlerin Çalıştırılması

Pipeline Selenium uçtan uca testlerini otomatik
olarak çalıştırmalıdır.

**Öncelik:** Yüksek

### FR-90 – Kod Kapsama Raporlarının Oluşturulması

Pipeline kod kapsama raporlarını oluşturmalıdır.

**Öncelik:** Yüksek

### FR-91 – AI Test Ajanının Çalıştırılması

Pipeline AI test ajanını otomatik olarak
çalıştırmalıdır.

**Öncelik:** Yüksek

### FR-92 – Test Sonuçlarının Saklanması

Pipeline test sonuçlarını ve hata raporlarını
erişilebilir şekilde saklamalıdır.

**Öncelik:** Yüksek

### FR-93 – Başarısız Pipeline Kontrolü

Pipeline zorunlu aşamalardan herhangi biri
başarısız olduğunda sonraki aşamaları
durdurmalıdır.

**Öncelik:** Yüksek

### FR-94 – Otomatik Dağıtım

Pipeline tüm zorunlu kontrolleri başarıyla geçen
ana dal sürümünü otomatik olarak dağıtmalıdır.

**Öncelik:** Yüksek

### FR-95 – Dağıtım Sonrası Doğrulama

Pipeline dağıtım sonrasında uygulamanın
erişilebilirliğini doğrulamalıdır.

**Öncelik:** Yüksek

## 11. Yapay Zekâ Destekli Test Ajanı

### FR-96 – Gereksinim Analizi

AI Agent tanımlanan uygulama gereksinimlerini
analiz edebilmelidir.

**Öncelik:** Yüksek

### FR-97 – Mevcut Testlerin İncelenmesi

AI Agent mevcut test senaryolarını
inceleyebilmelidir.

**Öncelik:** Yüksek

### FR-98 – Eksik Test Durumlarının Belirlenmesi

AI Agent gereksinimler doğrultusunda eksik test
durumlarını belirleyebilmelidir.

**Öncelik:** Yüksek

### FR-99 – Test Senaryosu Oluşturma

AI Agent yeni test senaryoları oluşturabilmelidir.

**Öncelik:** Yüksek

### FR-100 – Test Senaryolarının Çalıştırılması

AI Agent üretilen senaryoları izin verilen işlemler
üzerinden izole test ortamında çalıştırabilmelidir.

**Öncelik:** Yüksek

### FR-101 – Test Sonuçlarının Karşılaştırılması

AI Agent beklenen sonuçlar ile gerçekleşen sonuçları
karşılaştırabilmelidir.

**Öncelik:** Yüksek

### FR-102 – Hata Nedenlerinin Analizi

AI Agent başarısız testler için olası hata
nedenlerini değerlendirebilmelidir.

**Öncelik:** Yüksek

### FR-103 – Yapay Zekâ Test Raporu

AI Agent test sonuçlarını yapılandırılmış bir
rapor halinde sunabilmelidir.

**Öncelik:** Yüksek

### FR-104 – Başarısız Test Sonuçlarının Bildirilmesi

AI Agent doğrulanmış test başarısızlıklarını
pipeline'a başarısız sonuç olarak iletmelidir.

**Öncelik:** Yüksek

### FR-105 – Gereksinim ve Test İlişkilendirmesi

AI Agent oluşturduğu test senaryolarını ilgili
gereksinim kodlarıyla ilişkilendirmelidir.

**Öncelik:** Yüksek

## 12. Gereksinim İzlenebilirliği

Fonksiyonel gereksinimler geliştirme ve test sürecinde
ilgili test senaryolarıyla ilişkilendirilecektir.

Her test senaryosunda mümkün olduğu ölçüde aşağıdaki
bilgilere yer verilecektir.

- Test senaryosu kodu
- İlgili gereksinim kodu
- Test seviyesi
- Ön koşullar
- Test verileri
- Uygulama adımları
- Beklenen sonuç
- Gerçekleşen sonuç
- Test durumu

Gereksinimlerin testlerle karşılanma durumu, gereksinim
izlenebilirlik matrisi üzerinden takip edilecektir.