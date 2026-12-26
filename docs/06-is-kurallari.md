# 06 – İş Kuralları

## 1. Amaç

Bu belge, BulTeslim uygulamasında gerçekleştirilen
işlemlerin hangi koşullarda kabul edileceğini veya
reddedileceğini belirleyen iş kurallarını tanımlamaktadır.

Her iş kuralı benzersiz bir BR (Business Rule) kodu
ile tanımlanmıştır.

İş kuralları uygulama geliştirme, veri doğrulama,
test senaryosu oluşturma ve gereksinim izlenebilirliği
süreçlerinde kullanılacaktır.

İş kurallarının uygulanmasından temel olarak servis
katmanı sorumlu olacaktır.

Gerekli durumlarda veritabanı kısıtlamaları ve
güvenlik mekanizmalarıyla ek kontroller sağlanacaktır.

## 2. Kullanıcı Kayıt Kuralları

### BR-01 – Zorunlu Kayıt Bilgileri

Kullanıcı kayıt işleminde aşağıdaki bilgileri
eksiksiz olarak girmelidir.

- Ad
- Soyad
- E-posta
- Parola

Zorunlu alanlardan herhangi birinin boş bırakılması
durumunda kayıt işlemi reddedilmelidir.

Yalnızca boşluk karakterlerinden oluşan ifadeler
geçerli kabul edilmemelidir.

### BR-02 – Ad ve Soyad Uzunluğu

Ad ve soyad alanları ayrı ayrı en az 2 ve en fazla
50 karakter uzunluğunda olmalıdır.

Başlangıç ve bitiş boşlukları temizlendikten sonra
uzunluk kontrolü gerçekleştirilmelidir.

### BR-03 – E-posta Formatı

Kullanıcı tarafından girilen e-posta adresi geçerli
bir e-posta formatına sahip olmalıdır.

E-posta adresi en fazla 150 karakterden oluşmalıdır.

### BR-04 – E-posta Benzersizliği

Aynı e-posta adresiyle birden fazla kullanıcı hesabı
oluşturulamaz.

Benzersizlik kontrolünden önce e-posta adresinin
başlangıç ve bitiş boşlukları temizlenmeli ve adres
küçük harfe dönüştürülmelidir.

### BR-05 – Parola Kuralları

Kullanıcı parolası aşağıdaki koşulları sağlamalıdır.

- En az 8 karakter içermelidir.
- En az bir büyük harf içermelidir.
- En az bir küçük harf içermelidir.
- En az bir rakam içermelidir.
- UTF-8 kodlamasında 72 baytı aşmamalıdır.

Geçersiz parolalarla kayıt oluşturulmamalıdır.

### BR-06 – Varsayılan Kullanıcı Rolü

Sisteme kayıt olan kullanıcıya otomatik olarak
STUDENT rolü atanmalıdır.

Kullanıcı kayıt sırasında kendi rolünü belirleyemez.

### BR-07 – Varsayılan Hesap Durumu

Yeni oluşturulan kullanıcı hesapları aktif durumda
olmalıdır.

## 3. Kimlik Doğrulama ve Yetkilendirme Kuralları

### BR-08 – Giriş Bilgilerinin Doğruluğu

Kullanıcı yalnızca kayıtlı e-posta adresi ve doğru
parola ile giriş yapabilmelidir.

### BR-09 – Hatalı Giriş

E-posta veya parola bilgisinin hatalı olması
durumunda giriş işlemi reddedilmelidir.

Hangi bilginin hatalı olduğu kullanıcıya ayrı
ayrı açıklanmamalıdır.

### BR-10 – Pasif Hesap Kontrolü

Pasif kullanıcı hesaplarıyla sisteme giriş
yapılamamalıdır.

Daha önce giriş yapmış bir kullanıcı pasif duruma
getirildiğinde korumalı işlemlere erişememelidir.

### BR-11 – JWT Geçerlilik Süresi

JWT erişim belirteçlerinin geçerlilik süresi
60 dakika olarak belirlenmiştir.

Geçerlilik süresi dolan belirteçler reddedilmelidir.

### BR-12 – Geçersiz Belirteç Kontrolü

Eksik, geçersiz, değiştirilmiş veya geçersiz
kılınmış erişim belirteçleriyle korumalı
işlemler gerçekleştirilememelidir.

### BR-13 – Oturum Sonlandırma

Kullanıcı çıkış yaptığında mevcut erişim
belirteci geçersiz kılınmalıdır.

Aynı belirteç tekrar kullanılamamalıdır.

### BR-14 – Rol Tabanlı Erişim

Her kullanıcı yalnızca kendisine tanımlanan rolün
izin verdiği işlemleri gerçekleştirebilmelidir.

Yetki kontrolleri sunucu tarafında uygulanmalıdır.

### BR-15 – Parola Değiştirme

Kullanıcının parola değiştirebilmesi için mevcut
parolasını doğru şekilde girmesi gerekmektedir.

Yeni parola BR-05 kapsamında belirtilen
koşulları sağlamalıdır.

### BR-16 – Rol Değiştirme Yetkisi

Kullanıcı rollerini yalnızca yönetici değiştirebilir.

Yönetici diğer öğrenci ve görevli hesaplarına
STUDENT veya STAFF rolü atayabilir.

### BR-17 – Yönetici Hesabının Korunması

Yönetici kendi rolünü değiştiremez.

Yönetici kendi hesabını pasif duruma getiremez.

Yönetici rolü kullanıcı kayıt ekranı üzerinden
elde edilemez.

## 4. İlan Oluşturma Kuralları

### BR-18 – İlan Oluşturma Yetkisi

Yalnızca aktif ve kimliği doğrulanmış STUDENT
rolündeki kullanıcılar ilan oluşturabilir.

### BR-19 – Zorunlu İlan Bilgileri

İlan oluşturulurken aşağıdaki bilgiler zorunludur.

- İlan başlığı
- İlan açıklaması
- Eşya kategorisi
- Kampüs konumu
- Olay tarihi
- İlan türü

Eksik bilgilerle ilan oluşturulmamalıdır.

### BR-20 – İlan Başlığı Uzunluğu

İlan başlığı en az 5 ve en fazla 100 karakter
uzunluğunda olmalıdır.

Başlangıç ve bitiş boşlukları temizlendikten
sonra uzunluk kontrolü gerçekleştirilmelidir.

### BR-21 – İlan Açıklaması Uzunluğu

İlan açıklaması en az 10 ve en fazla 1000 karakter
uzunluğunda olmalıdır.

### BR-22 – Geçerli İlan Türü

İlan türü yalnızca aşağıdaki değerlerden
birini alabilir.

- LOST
- FOUND

Tanımlanmamış ilan türleri reddedilmelidir.

### BR-23 – Olay Tarihi Kontrolü

Kayıp veya bulunma tarihi sistemin güncel
tarihinden ileri bir tarih olamaz.

Güncel tarih ve geçmiş tarihler kabul edilebilir.

Tarih karşılaştırmaları Europe/Istanbul zaman
dilimine göre gerçekleştirilecektir.

### BR-24 – Kategori Kontrolü

İlan oluşturulurken sistemde kayıtlı ve aktif
bir kategori seçilmelidir.

Mevcut olmayan veya pasif bir kategoriyle
ilan oluşturulamaz.

### BR-25 – Konum Kontrolü

İlan oluşturulurken sistemde kayıtlı ve aktif
bir kampüs konumu seçilmelidir.

Mevcut olmayan veya pasif bir konumla
ilan oluşturulamaz.

### BR-26 – İlan Numarası Oluşturma

Her ilan için sistem tarafından benzersiz bir
ilan numarası oluşturulmalıdır.

İlan numarası kullanıcı tarafından belirlenemez
ve sonradan değiştirilemez.

### BR-27 – İlan Sahipliği

İlan sahibi, işlemi gerçekleştiren kimliği
doğrulanmış kullanıcı olmalıdır.

İstemci tarafından gönderilen kullanıcı kimliği
üzerinden ilan sahipliği belirlenmemelidir.

### BR-28 – Başlangıç İlan Durumu

Yeni oluşturulan kayıp ve bulunan eşya ilanları
ACTIVE durumunda kaydedilmelidir.

## 5. Fotoğraf Yükleme Kuralları

### BR-29 – İsteğe Bağlı Fotoğraf

İlan oluşturmak için fotoğraf yüklenmesi
zorunlu değildir.

### BR-30 – Maksimum Fotoğraf Sayısı

Bir ilana en fazla 3 fotoğraf eklenebilir.

Dördüncü fotoğrafın yüklenmesi engellenmelidir.

### BR-31 – Maksimum Dosya Boyutu

Her fotoğrafın boyutu sıfırdan büyük ve en fazla
5 MB olmalıdır.

Uygulamada bu sınır 5.242.880 bayt olarak
uygulanacaktır.

### BR-32 – Desteklenen Dosya Türleri

Yalnızca aşağıdaki fotoğraf formatları
kabul edilmelidir.

- JPEG
- PNG
- WEBP

Dosya uzantısı, MIME türü ve gerçek dosya
içeriği doğrulanmalıdır.
Dosya uzantıları büyük ve küçük harf ayrımı
yapılmadan değerlendirilmelidir.

JPEG dosyaları jpg veya jpeg uzantısıyla
yüklenebilmelidir.

Depolama sırasında JPEG dosyaları jpg uzantısıyla
standartlaştırılmalıdır.

Aşırı bellek kullanımının önlenmesi amacıyla
görüntü çözünürlüğü en fazla 25.000.000 piksel
olmalıdır.

Görüntü içeriği uygun bir görüntü okuyucusu
aracılığıyla açılarak doğrulanmalıdır.

### BR-33 – Fotoğraf Yönetim Yetkisi

Öğrenciler yalnızca kendilerine ait ve düzenlenebilir
durumdaki ilanların fotoğraflarını yönetebilmelidir.

## 6. İlan Güncelleme ve Kaldırma Kuralları

### BR-34 – İlan Güncelleme Yetkisi

Öğrenciler yalnızca kendi oluşturdukları ilanları
güncelleyebilir.

### BR-35 – İlan Güncelleme Durumu

Öğrenci yalnızca ACTIVE durumundaki ilanını
güncelleyebilir.

Aşağıdaki durumlara sahip ilanlar öğrenci
tarafından güncellenemez.

- RECEIVED
- RESERVED
- DELIVERED
- CLOSED
- REMOVED

### BR-36 – Değiştirilemeyen İlan Bilgileri

İlan oluşturulduktan sonra aşağıdaki bilgiler
öğrenci tarafından değiştirilemez.

- İlan numarası
- İlan sahibi
- İlan türü
- Oluşturulma zamanı
- İlan durumu

İlan durumu yalnızca tanımlanan iş süreçleri
üzerinden değiştirilebilir.

### BR-37 – İlan Sahibi Tarafından Kaldırma

Öğrenci yalnızca kendisine ait ACTIVE durumundaki
ilanları kaldırabilir.

Kaldırma işlemi sonrasında ilan REMOVED durumuna
getirilmelidir.

### BR-38 – Görevli Tarafından İlan Kaldırma

Görevli ACTIVE veya RECEIVED durumundaki uygunsuz
ilanları gerekçe belirterek kaldırabilir.

İlana ait bekleyen teslim talepleri varsa
gerekçeli olarak reddedilmelidir.

Eşyanın fiziksel olarak teslim alınmasına ilişkin
geçmiş kayıtlar korunmalıdır.

### BR-39 – İlan Kaldırma Gerekçesi

Görevli tarafından gerçekleştirilen ilan kaldırma
işlemlerinde gerekçe belirtilmesi zorunludur.

Gerekçe en az 10 ve en fazla 500 karakter
uzunluğunda olmalıdır.

### BR-40 – Kayıp İlanını Kapatma

Öğrenci kendisine ait ACTIVE durumundaki kayıp
eşya ilanını eşyanın bulunduğunu belirterek
kapatabilir.

İlan CLOSED durumuna getirilmelidir.

### BR-41 – Mantıksal Silme

İlan kaldırma işlemleri fiziksel silme şeklinde
gerçekleştirilmemelidir.

İlan bilgileri geçmiş işlemlerin korunması
amacıyla veritabanında saklanmalıdır.

## 7. Arama ve Filtreleme Kuralları

### BR-42 – Anahtar Kelime Araması

Arama işlemi ilan başlığı ve açıklaması
üzerinden gerçekleştirilmelidir.

Büyük ve küçük harf farklılıkları arama
sonuçlarını etkilememelidir.

### BR-43 – Tarih Aralığı Kontrolü

Başlangıç tarihi bitiş tarihinden büyük olamaz.

Başlangıç ve bitiş tarihlerinin eşit olması
durumunda ilgili güne ait ilanlar listelenmelidir.

Tarih aralığının her iki sınırı da sorguya
dahil edilmelidir.

### BR-44 – Çoklu Filtreleme

Birden fazla filtre uygulandığında tüm aktif
filtre koşullarını sağlayan ilanlar
listelenmelidir.

### BR-45 – Varsayılan Sayfalama

İlan listeleme işlemlerinde varsayılan olarak
sayfa başına 20 kayıt gösterilmelidir.

Sayfa boyutu en az 1 ve en fazla 100 olmalıdır.

### BR-46 – İlan Sıralaması

Varsayılan sıralama oluşturulma zamanına göre
yeniden eskiye doğru gerçekleştirilmelidir.

Aynı oluşturulma zamanına sahip ilanlar id
alanına göre azalan sırada listelenmelidir.

### BR-47 – İlan Görünürlüğü

Öğrencilerin genel ilan listesinde ACTIVE ve
RECEIVED durumundaki ilanlar gösterilmelidir.

Öğrenciler kendi ilanlarının geçmiş durumlarını
kişisel ilan sayfasından görüntüleyebilmelidir.

Görevliler görev kapsamındaki ilanları durumlarına
göre inceleyebilmelidir.

## 8. Eşyanın Görevliye Teslim Edilmesi

### BR-48 – Teslim Alma Yetkisi

Bulunan eşyanın kayıp eşya birimine teslim
alındığını yalnızca STAFF rolündeki kullanıcı
kaydedebilir.

### BR-49 – Teslim Alma Koşulları

Bir eşyanın görevli tarafından teslim alınabilmesi
için aşağıdaki koşullar sağlanmalıdır.

- İlan mevcut olmalıdır.
- İlan türü FOUND olmalıdır.
- İlan durumu ACTIVE olmalıdır.
- Daha önce teslim alma kaydı oluşturulmamış olmalıdır.

### BR-50 – Teslim Alma Kaydı

Teslim alma işlemi sırasında aşağıdaki bilgiler
otomatik olarak kaydedilmelidir.

- İlgili eşya
- Teslim alan görevli
- Teslim alma zamanı

### BR-51 – Teslim Alma Sonrası İlan Durumu

Görevlinin teslim alma işlemini tamamlamasının
ardından ilan RECEIVED durumuna getirilmelidir.

### BR-52 – Mükerrer Teslim Alma Kontrolü

Aynı eşya için birden fazla teslim alma kaydı
oluşturulamaz.

## 9. Teslim Talebi Oluşturma Kuralları

### BR-53 – Teslim Talebi Yetkisi

Yalnızca aktif ve kimliği doğrulanmış öğrenciler
teslim talebi oluşturabilir.

### BR-54 – Teslim Talebine Uygun İlan

Bir ilana teslim talebi oluşturulabilmesi için
aşağıdaki koşullar sağlanmalıdır.

- İlan mevcut olmalıdır.
- İlan türü FOUND olmalıdır.
- İlan durumu RECEIVED olmalıdır.
- Talep sahibi ilan sahibi olmamalıdır.
- Aynı öğrenciye ait aktif talep bulunmamalıdır.

### BR-55 – Kendi İlanına Talep Oluşturma

Öğrenci kendi oluşturduğu bulunan eşya ilanına
teslim talebi oluşturamaz.

### BR-56 – Kayıp İlanına Talep Oluşturma

LOST türündeki ilanlara teslim talebi
oluşturulamaz.

### BR-57 – Sahiplik Açıklaması Zorunluluğu

Öğrenci teslim talebi oluştururken eşyanın
kendisine ait olduğunu destekleyen açıklama
girmelidir.

Sahiplik açıklaması en az 20 ve en fazla
1000 karakter uzunluğunda olmalıdır.

### BR-58 – Mükerrer Teslim Talebi

Aynı öğrenci aynı eşya için birden fazla
aktif teslim talebi oluşturamaz.

Aktif talep durumları aşağıda belirtilmiştir.

- PENDING
- APPROVED

### BR-59 – Yeniden Teslim Talebi Oluşturma

Önceki talebi REJECTED veya CANCELLED durumunda
olan öğrenci, ilgili ilan halen RECEIVED durumunda
ise yeniden teslim talebi oluşturabilir.

### BR-60 – Birden Fazla Öğrencinin Talebi

Farklı öğrenciler aynı bulunan eşya için teslim
talebi oluşturabilir.

Bir talep onaylanana kadar diğer uygun talepler
değerlendirmeye alınabilir.

### BR-61 – Başlangıç Talep Durumu

Yeni oluşturulan teslim talepleri PENDING
durumunda kaydedilmelidir.

### BR-62 – Teslim Talebi Gizliliği

Sahiplik açıklamalarını yalnızca talep sahibi
öğrenci ve yetkili görevliler görüntüleyebilir.

İlan sahibi olmak, başka öğrencilerin sahiplik
açıklamalarına erişim hakkı sağlamaz.

## 10. Teslim Talebi Değerlendirme Kuralları

### BR-63 – Değerlendirme Yetkisi

Teslim taleplerini yalnızca STAFF rolündeki
kullanıcılar değerlendirebilir.

### BR-64 – Değerlendirilebilir Talep Durumu

Yalnızca PENDING durumundaki talepler
değerlendirilebilir.

### BR-65 – Talep Onaylama Koşulları

Teslim talebinin onaylanabilmesi için aşağıdaki
koşullar sağlanmalıdır.

- İlan türü FOUND olmalıdır.
- İlan durumu RECEIVED olmalıdır.
- Teslim alma kaydı bulunmalıdır.
- Talep durumu PENDING olmalıdır.
- Talep sahibi aktif bir öğrenci olmalıdır.
- Başka bir onaylanmış talep bulunmamalıdır.
- Görevli sahiplik açıklamasını yeterli bulmalıdır.

### BR-66 – Tekil Talep Onayı

Bir eşya için aynı anda yalnızca bir teslim
talebi onaylanabilir.

### BR-67 – Diğer Taleplerin Reddedilmesi

Bir teslim talebi onaylandığında aynı ilana
ait diğer PENDING durumundaki talepler otomatik
olarak REJECTED durumuna getirilmelidir.

Otomatik ret gerekçesi aşağıdaki şekilde
kaydedilmelidir.

"İlgili eşya için başka bir teslim talebi onaylanmıştır."

### BR-68 – Onay Sonrası Durum Güncellemesi

Talep onaylandığında aşağıdaki durum değişiklikleri
gerçekleştirilmelidir.

- Teslim talebi APPROVED durumuna getirilir.
- İlan RESERVED durumuna getirilir.

Onay işlemi fiziksel teslim işleminin tamamlandığı
anlamına gelmez.

### BR-69 – Talep Reddetme

Görevli PENDING durumundaki bir talebi sahiplik
bilgilerinin yetersiz olması gibi gerekçelerle
reddedebilir.

Reddedilen talep REJECTED durumuna getirilmelidir.

### BR-70 – Ret Gerekçesi Zorunluluğu

Teslim talebi reddedilirken gerekçe belirtilmesi
zorunludur.

Ret gerekçesi en az 10 ve en fazla 500 karakter
uzunluğunda olmalıdır.

### BR-71 – Ret Sonrası İlan Durumu

Bir talebin görevli tarafından reddedilmesi
ilgili ilanın RECEIVED durumunu değiştirmemelidir.

Diğer bekleyen talepler değerlendirilmeye
devam edebilmelidir.

### BR-72 – Değerlendirme Bilgileri

Talep değerlendirme işlemlerinde aşağıdaki bilgiler
kaydedilmelidir.

- Değerlendiren görevli
- Değerlendirme zamanı
- Değerlendirme sonucu
- Varsa ret gerekçesi

### BR-73 – Teslim Talebi İptali

Öğrenci yalnızca kendisine ait PENDING durumundaki
teslim taleplerini iptal edebilir.

İptal edilen talep CANCELLED durumuna
getirilmelidir.

### BR-74 – Tekrar Değerlendirme Kısıtlaması

Aşağıdaki durumlara sahip teslim talepleri
yeniden değerlendirilemez.

- APPROVED
- REJECTED
- CANCELLED
- COMPLETED

## 11. Fiziksel Teslim Kuralları

### BR-75 – Fiziksel Teslim Yetkisi

Fiziksel teslim işlemini yalnızca STAFF rolündeki
kullanıcılar gerçekleştirebilir.

### BR-76 – Fiziksel Teslim Koşulları

Bir eşyanın öğrenciye teslim edilebilmesi için
aşağıdaki koşullar sağlanmalıdır.

- İlan RESERVED durumunda olmalıdır.
- Teslim talebi APPROVED durumunda olmalıdır.
- Eşyanın teslim alma kaydı bulunmalıdır.
- Daha önce fiziksel teslim kaydı oluşturulmamış olmalıdır.
- Talep sahibi aktif bir öğrenci olmalıdır.
- Görevli teslim alacak kişinin kimliğini doğrulamalıdır.

### BR-77 – Teslim Alan Kişinin Doğrulanması

Eşya yalnızca onaylanan teslim talebinin
sahibine teslim edilebilir.

Teslim alan öğrencinin kimliği onaylanmış
talep üzerinden belirlenmelidir.

### BR-78 – Fiziksel Teslim Kaydı

Teslim işlemi sırasında aşağıdaki bilgiler
kaydedilmelidir.

- Teslim edilen eşya
- Onaylanmış teslim talebi
- Teslim alan öğrenci
- Teslim işlemini gerçekleştiren görevli
- Teslim tarihi ve saati

### BR-79 – Teslim Sonrası Durum Güncellemesi

Fiziksel teslim işlemi tamamlandığında aşağıdaki
durum değişiklikleri gerçekleştirilmelidir.

- İlan DELIVERED durumuna getirilir.
- Teslim talebi COMPLETED durumuna getirilir.

### BR-80 – Mükerrer Teslim Kontrolü

Aynı eşya birden fazla kez teslim edilemez.

Aynı teslim talebi için birden fazla fiziksel
teslim kaydı oluşturulamaz.

### BR-81 – Teslim Edilen Eşyanın Korunması

DELIVERED durumundaki ilanlar için aşağıdaki
işlemler gerçekleştirilemez.

- Yeni teslim talebi oluşturma
- İlan bilgilerini güncelleme
- Yeniden teslim alma
- Yeniden fiziksel teslim gerçekleştirme
- İlanı yayından kaldırma

### BR-82 – Teslim Geçmişine Erişim

Öğrenci yalnızca kendisine gerçekleştirilen
teslim işlemlerini görüntüleyebilir.

Görevliler teslim geçmişini görev kapsamları
doğrultusunda inceleyebilir.

## 12. Veri Bütünlüğü ve Eş Zamanlılık Kuralları

### BR-83 – Transaction Bütünlüğü

Birden fazla veritabanı kaydını etkileyen kritik
işlemler tek bir transaction içerisinde
gerçekleştirilmelidir.

### BR-84 – Başarısız İşlemlerin Geri Alınması

Kritik bir işlem sırasında hata oluşması durumunda
ilgili transaction içerisindeki tüm değişiklikler
geri alınmalıdır.

### BR-85 – Eş Zamanlı Talep Onayı

İki görevlinin aynı eşya için farklı teslim
taleplerini eş zamanlı olarak onaylamaya
çalışması durumunda yalnızca bir onay işlemi
başarılı olmalıdır.

### BR-86 – Eş Zamanlı Teslim İşlemi

İki görevlinin aynı eşya için eş zamanlı fiziksel
teslim işlemi gerçekleştirmesi durumunda yalnızca
bir teslim kaydı oluşturulmalıdır.

### BR-87 – Eş Zamanlı Mükerrer Talep

Aynı öğrencinin aynı eşya için eş zamanlı birden
fazla talep göndermesi durumunda yalnızca bir
aktif talep oluşturulmalıdır.

### BR-88 – Güncel Olmayan Veri Kontrolü

Başka bir işlem tarafından güncellenmiş kayıtların
eski sürümleri üzerinden yapılan değişiklikler
reddedilmelidir.

### BR-89 – Referans Bütünlüğü

Mevcut olmayan kullanıcı, ilan, kategori, konum
veya teslim talebi üzerinden ilişkili kayıt
oluşturulamaz.

## 13. Denetim ve Kayıt Kuralları

### BR-90 – Kritik İşlemlerin Kaydedilmesi

Aşağıdaki işlemler denetim kayıtlarına eklenmelidir.

- Kullanıcı kaydı
- Kullanıcı rolü değişikliği
- Hesap aktivasyonu ve pasifleştirme
- İlan oluşturma
- İlan güncelleme
- İlan kaldırma
- İlan kapatma
- Eşyanın görevliye bırakılması
- Teslim talebi oluşturma
- Teslim talebi onaylama
- Teslim talebi reddetme
- Teslim talebi iptal etme
- Fiziksel teslim işlemi

### BR-91 – Denetim Kaydı İçeriği

Denetim kayıtları aşağıdaki bilgileri içermelidir.

- İşlemi gerçekleştiren kullanıcı veya sistem
- İşlem türü
- İşlem zamanı
- İlgili kayıt türü
- İlgili kayıt kimliği
- Gerekli durumlarda önceki ve yeni değerler

### BR-92 – Hassas Bilgilerin Korunması

Aşağıdaki bilgiler denetim kayıtlarında
saklanmamalıdır.

- Kullanıcı parolaları
- Parola özetleri
- JWT erişim belirteçleri
- API anahtarları
- Sahiplik doğrulama açıklamaları

### BR-93 – Denetim Kayıtlarının Değiştirilememesi

Denetim kayıtları uygulama kullanıcıları
tarafından değiştirilemez veya silinemez.

### BR-94 – Denetim Kayıtlarına Erişim

Denetim kayıtlarını yalnızca ADMIN rolündeki
kullanıcılar görüntüleyebilir.

## 14. İlan Durum Geçişleri

### 14.1. Kayıp Eşya İlanı

Kayıp eşya ilanları aşağıdaki durum geçişlerini
desteklemektedir.

```mermaid
stateDiagram-v2
    [*] --> ACTIVE
    ACTIVE --> CLOSED : Esya bulundu
    ACTIVE --> REMOVED : Ilan kaldirildi
    CLOSED --> [*]
    REMOVED --> [*]
```

### 14.2. Bulunan Eşya İlanı

Bulunan eşya ilanları aşağıdaki durum geçişlerini
desteklemektedir.

```mermaid
stateDiagram-v2
    [*] --> ACTIVE
    ACTIVE --> RECEIVED : Gorevli teslim aldi
    ACTIVE --> REMOVED : Ilan kaldirildi
    RECEIVED --> RESERVED : Talep onaylandi
    RECEIVED --> REMOVED : Gorevli kaldirdi
    RESERVED --> DELIVERED : Fiziksel teslim
    DELIVERED --> [*]
    REMOVED --> [*]
```

Tanımlanan geçişler dışında gerçekleştirilmeye
çalışılan durum değişiklikleri reddedilmelidir.

## 15. Teslim Talebi Durum Geçişleri

Teslim talepleri aşağıdaki durum geçişlerini
desteklemektedir.

```mermaid
stateDiagram-v2
    [*] --> PENDING
    PENDING --> APPROVED : Onaylama
    PENDING --> REJECTED : Reddetme
    PENDING --> CANCELLED : Iptal
    APPROVED --> COMPLETED : Fiziksel teslim
    REJECTED --> [*]
    CANCELLED --> [*]
    COMPLETED --> [*]
```

REJECTED, CANCELLED ve COMPLETED durumları
nihai talep durumlarıdır.

Bu durumlara ulaşan talepler üzerinde yeni bir
durum geçişi gerçekleştirilemez.

## 16. Sınır Değerleri

Aşağıdaki sınır değerleri test senaryolarının
oluşturulmasında kullanılacaktır.

### 16.1. Ad ve Soyad

Minimum uzunluk 2 karakterdir.

Maksimum uzunluk 50 karakterdir.

Test değerleri 1, 2, 3, 49, 50 ve 51 karakterdir.

### 16.2. İlan Başlığı

Minimum uzunluk 5 karakterdir.

Maksimum uzunluk 100 karakterdir.

Test değerleri 4, 5, 6, 99, 100 ve 101 karakterdir.

### 16.3. İlan Açıklaması

Minimum uzunluk 10 karakterdir.

Maksimum uzunluk 1000 karakterdir.

Test değerleri 9, 10, 11, 999, 1000 ve 1001
karakterdir.

### 16.4. Sahiplik Açıklaması

Minimum uzunluk 20 karakterdir.

Maksimum uzunluk 1000 karakterdir.

Test değerleri 19, 20, 21, 999, 1000 ve 1001
karakterdir.

### 16.5. Ret Gerekçesi

Minimum uzunluk 10 karakterdir.

Maksimum uzunluk 500 karakterdir.

Test değerleri 9, 10, 11, 499, 500 ve 501
karakterdir.

### 16.6. Fotoğraf Sayısı

Minimum fotoğraf sayısı 0'dır.

Maksimum fotoğraf sayısı 3'tür.

Test değerleri 0, 1, 2, 3 ve 4'tür.

### 16.7. Fotoğraf Boyutu

Minimum dosya boyutu 1 bayttır.

Maksimum dosya boyutu 5.242.880 bayttır.

Test değerleri aşağıda belirtilmiştir.

- 0 bayt
- 1 bayt
- 2 bayt
- 5.242.879 bayt
- 5.242.880 bayt
- 5.242.881 bayt

Dosya boyutu kontrolü, dosya formatı ve içerik
doğrulamalarından bağımsız olarak da test edilecektir.

### 16.8. Olay Tarihi

İzin verilen maksimum tarih güncel tarihtir.

Test değerleri aşağıda belirtilmiştir.

- Dün
- Bugün
- Yarın

### 16.9. Sayfalama

Minimum sayfa boyutu 1 kayıttır.

Maksimum sayfa boyutu 100 kayıttır.

Test değerleri 0, 1, 2, 99, 100 ve 101'dir.

### 16.10. JWT Geçerlilik Süresi

Erişim belirtecinin geçerlilik süresi 60 dakikadır.

Test değerleri aşağıda belirtilmiştir.

- 59 dakika 59 saniye
- 60 dakika
- 60 dakika 1 saniye

Geçerlilik süresinin dolduğu anda belirteç
geçersiz kabul edilecektir.

## 17. İş Kurallarının Test Edilmesi

İş kurallarının doğrulanmasında aşağıdaki test
tekniklerinden yararlanılacaktır.

### 17.1. Eşdeğerlik Sınıflarına Ayırma

Girdi değerleri geçerli ve geçersiz sınıflara
ayrılarak her sınıftan temsil edici test verileri
seçilecektir.

### 17.2. Sınır Değer Analizi

Minimum ve maksimum değerlerin altındaki, üzerindeki
ve sınır noktalarındaki değerler test edilecektir.

### 17.3. Karar Tablosu Testi

Birden fazla koşula bağlı işlemlerin farklı koşul
kombinasyonları test edilecektir.

Özellikle aşağıdaki işlemlerde kullanılacaktır.

- Kullanıcı girişi
- Teslim talebi oluşturma
- Teslim talebi onaylama
- Fiziksel teslim işlemi
- Rol tabanlı yetkilendirme

### 17.4. Durum Geçiş Testi

İlan ve teslim taleplerinin geçerli ve geçersiz
durum geçişleri doğrulanacaktır.

### 17.5. Negatif Testler

Geçersiz girdiler, yetkisiz işlemler ve iş kuralı
ihlalleri sonucunda sistemin beklenen hata
yanıtlarını üretmesi kontrol edilecektir.

### 17.6. Eş Zamanlılık Testleri

Aynı kaynak üzerinde eş zamanlı gerçekleştirilen
işlemlerde veri bütünlüğünün korunması
doğrulanacaktır.

### 17.7. Transaction Testleri

Kritik işlem adımlarından herhangi birinde hata
oluşturularak önceki veritabanı değişikliklerinin
geri alınıp alınmadığı kontrol edilecektir.

## 18. İş Kurallarının İzlenebilirliği

İş kuralları ilgili fonksiyonel gereksinimler
ve test senaryolarıyla ilişkilendirilecektir.

Her kritik iş kuralı için uygun test seviyelerinde
doğrulama senaryoları hazırlanacaktır.

Test sonuçları gereksinim izlenebilirlik matrisi
üzerinden takip edilecektir.

Yapay zekâ destekli test ajanı, iş kurallarını
ve mevcut test senaryolarını inceleyerek eksik
test durumlarının belirlenmesine katkı sağlayacaktır.