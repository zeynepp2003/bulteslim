# 09 – Yapay Zekâ Destekli Test Ajanı

## 1. Amaç

Bu belge, BulTeslim uygulamasının yazılım doğrulama
ve geçerleme süreçlerinde kullanılacak yapay zekâ
destekli test ajanının mimarisini, çalışma prensibini,
sorumluluklarını ve CI/CD entegrasyonunu tanımlamaktadır.

AI Agent, uygulamanın gereksinimlerini analiz ederek
mevcut test kapsamını değerlendirecek, eksik test
durumlarını belirleyecek ve yeni test senaryolarının
oluşturulmasını sağlayacaktır.

Oluşturulan senaryolar kontrollü bir test ortamında
çalıştırılacak ve sonuçları raporlanacaktır.

## 2. AI Agent Hedefleri

- Fonksiyonel gereksinimleri analiz etmek
- Fonksiyonel olmayan gereksinimleri incelemek
- İş kurallarını değerlendirmek
- Mevcut test senaryolarını analiz etmek
- Test kapsamındaki eksiklikleri belirlemek
- Yeni test senaryoları üretmek
- Sınır değer testleri önermek
- Negatif test senaryoları oluşturmak
- Geçersiz durum geçişlerini tespit etmek
- Üretilen senaryoları otomatik olarak çalıştırmak
- Beklenen ve gerçekleşen sonuçları karşılaştırmak
- Başarısız testlerin olası nedenlerini değerlendirmek
- Test sonuçlarını raporlamak
- CI/CD sürecine doğrulama sonucu sağlamak

## 3. Kullanılacak Teknolojiler

### 3.1. Python

AI Agent bileşenlerinin geliştirilmesi, veri işleme,
LLM entegrasyonu ve test senaryolarının yürütülmesi
amacıyla kullanılacaktır.

### 3.2. Large Language Model (LLM)

Doğal dil ile hazırlanmış gereksinimlerin analiz
edilmesi ve test senaryolarının oluşturulması
amacıyla kullanılacaktır.

LLM aşağıdaki işlemlerde görev alacaktır.

- Gereksinim analizi
- İş kuralı analizi
- Eksik test durumlarının belirlenmesi
- Test verisi önerileri
- Test senaryosu oluşturma
- Hata sonuçlarının yorumlanması
- İyileştirme önerilerinin hazırlanması

### 3.3. Requests

Python üzerinden BulTeslim REST API endpoint'lerine
HTTP istekleri gönderilmesi amacıyla kullanılacaktır.

### 3.4. Pydantic

LLM tarafından oluşturulan yapılandırılmış test
senaryolarının veri tiplerini ve zorunlu alanlarını
doğrulamak amacıyla kullanılacaktır.

### 3.5. JSON

AI Agent bileşenleri arasındaki veri aktarımında,
test senaryolarının saklanmasında ve makine tarafından
okunabilir raporların oluşturulmasında kullanılacaktır.

### 3.6. Markdown

Gereksinim belgelerinin okunması ve kullanıcı
tarafından incelenebilir test raporlarının
oluşturulması amacıyla kullanılacaktır.

### 3.7. Pytest

AI Agent bileşenlerinin kendi işlevlerinin
doğrulanması amacıyla kullanılacaktır.

### 3.8. GitHub Actions

AI Agent'ın CI/CD pipeline içerisinde otomatik
olarak çalıştırılması ve sonuçlarının saklanması
amacıyla kullanılacaktır.

## 4. LLM Sağlayıcısı Seçimi

AI Agent farklı LLM sağlayıcılarıyla çalışabilecek
şekilde tasarlanacaktır.

Değerlendirilecek seçenekler aşağıda belirtilmiştir.

- Google Gemini API
- Groq API
- Ollama üzerinden yerel modeller

Model seçiminde aşağıdaki kriterler dikkate
alınacaktır.

- Ücretsiz kullanım imkânı
- API kullanım limitleri
- Türkçe gereksinimleri anlayabilme
- Yapılandırılmış JSON çıktısı oluşturabilme
- Test senaryosu üretme başarısı
- Yanıt süresi
- CI/CD ortamına entegrasyon kolaylığı
- Donanım gereksinimleri
- Veri gizliliği

LLM sağlayıcısı geliştirme aşamasında yapılacak
denemeler sonucunda kesinleştirilecektir.

Sağlayıcı değişikliklerinin diğer AI Agent
bileşenlerini etkilememesi için ortak bir istemci
arayüzü kullanılacaktır.

## 5. AI Agent Mimarisi

AI Agent birbirinden farklı sorumluluklara sahip
modüler bileşenlerden oluşacaktır.

### 5.1. Requirement Reader

Gereksinim belgelerinin okunmasından ve
yapılandırılmış verilere dönüştürülmesinden
sorumlu olacaktır.

Okunacak belgeler aşağıda belirtilmiştir.

- 01-proje-kapsami.md
- 02-fonksiyonel-gereksinimler.md
- 03-fonksiyonel-olmayan-gereksinimler.md
- 06-is-kurallari.md
- 07-test-stratejisi.md

Gereksinimlerden aşağıdaki bilgiler çıkarılacaktır.

- Gereksinim kodu
- Gereksinim başlığı
- Gereksinim açıklaması
- Öncelik seviyesi
- İlgili iş kuralları
- Test edilebilir koşullar

### 5.2. Test Analyzer

Mevcut testlerin incelenmesinden ve hangi
gereksinimlerin test edildiğinin belirlenmesinden
sorumlu olacaktır.

Aşağıdaki kaynaklardan yararlanılacaktır.

- JUnit test sınıfları
- Test senaryosu tanımları
- Gereksinim izlenebilirlik matrisi
- Surefire test raporları
- Failsafe test raporları
- Selenium test sonuçları
- JaCoCo XML raporları

Test sınıflarında kullanılan gereksinim kodları
ve test sonuçları analiz edilecektir.

Kod kapsama oranları ile gereksinim kapsamı
ayrı ölçütler olarak değerlendirilecektir.

### 5.3. Coverage Analyzer

Gereksinimler ile mevcut testlerin karşılaştırılması
sonucunda eksik test durumlarını belirleyecektir.

Aşağıdaki eksiklikler araştırılacaktır.

- Hiç test edilmemiş gereksinimler
- Yalnızca başarılı senaryosu test edilmiş işlemler
- Eksik negatif testler
- Eksik sınır değer testleri
- Eksik yetkilendirme kontrolleri
- Eksik durum geçiş testleri
- Eksik istisna kontrolleri
- Eksik veri bütünlüğü kontrolleri

### 5.4. Scenario Generator

Gereksinim ve eksik test analizlerinin sonuçlarını
kullanarak LLM aracılığıyla yeni test senaryoları
oluşturacaktır.

Üretilecek senaryolar aşağıdaki kategorilere
ayrılacaktır.

- Positive Test
- Negative Test
- Boundary Value Test
- Equivalence Partitioning Test
- Authorization Test
- State Transition Test
- Data Integrity Test

### 5.5. Scenario Validator

LLM tarafından oluşturulan test senaryolarının
çalıştırılmadan önce doğrulanmasından sorumludur.

Aşağıdaki kontroller gerçekleştirilecektir.

- JSON formatının doğruluğu
- Zorunlu alanların bulunması
- Veri tiplerinin uygunluğu
- Gereksinim kodunun geçerliliği
- İş kuralı kodunun geçerliliği
- İzin verilen işlemlerin kullanılması
- Test verilerinin sınırlandırılması
- Beklenen sonucun iş kurallarıyla tutarlılığı
- Tekrarlanan senaryoların belirlenmesi

Geçersiz senaryolar çalıştırılmayacak ve
raporda ayrıca belirtilecektir.

### 5.6. Test Executor

Doğrulama aşamasını başarıyla tamamlayan
senaryoları izole test ortamında çalıştıracaktır.

Test Executor aşağıdaki sorumluluklara sahiptir.

- Test verilerinin hazırlanması
- Test kullanıcılarının oluşturulması
- Gerekli kullanıcı oturumlarının açılması
- İzin verilen API işlemlerinin çalıştırılması
- HTTP yanıtlarının alınması
- İşlem sonrası sistem durumunun sorgulanması
- Test verilerinin temizlenmesi

### 5.7. Result Evaluator

Gerçekleşen test sonuçlarını önceden tanımlanmış
doğrulama kurallarıyla karşılaştıracaktır.

Aşağıdaki sonuçlar değerlendirilecektir.

- HTTP durum kodu
- API yanıt içeriği
- Hata kodu
- İşlem sonrası kayıt durumu
- Beklenen kayıt sayısı
- Beklenmeyen veri değişiklikleri
- İş kuralı ihlalleri

Testin başarılı veya başarısız olduğuna ilişkin
nihai karar programatik doğrulamalar üzerinden
verilecektir.

### 5.8. Failure Analyzer

Başarısız testlere ilişkin sonuçların analiz
edilmesinden sorumludur.

LLM aracılığıyla aşağıdaki değerlendirmeler
yapılabilecektir.

- Olası hata nedeni
- İhlal edilen gereksinim
- İlgili iş kuralı
- Hatanın oluştuğu tahmini uygulama katmanı
- Hatanın önem derecesi
- İyileştirme önerisi

LLM tarafından oluşturulan değerlendirmeler
olası nedenler olarak raporlanacaktır.

### 5.9. Report Generator

AI Agent tarafından gerçekleştirilen analizlerin
ve test sonuçlarının raporlanmasından sorumludur.

Raporlar JSON ve Markdown formatlarında
oluşturulacaktır.

## 6. AI Agent Çalışma Akışı

AI Agent aşağıdaki adımlarla çalışacaktır.

1. Gereksinim belgeleri okunur.
2. İş kuralları çıkarılır.
3. Mevcut testler incelenir.
4. Test sonuçları analiz edilir.
5. Gereksinim kapsamı hesaplanır.
6. Eksik test durumları belirlenir.
7. LLM için uygun prompt hazırlanır.
8. Yeni test senaryoları oluşturulur.
9. Senaryolar veri şeması üzerinden doğrulanır.
10. İzin verilen senaryolar seçilir.
11. Test ortamı hazırlanır.
12. Senaryolar REST API üzerinden çalıştırılır.
13. Gerçekleşen sonuçlar kaydedilir.
14. Beklenen sonuçlarla karşılaştırma yapılır.
15. Başarısız testlerin olası nedenleri incelenir.
16. Test raporları oluşturulur.
17. Pipeline sonucu belirlenir.

### 6.1. Çalışma Akış Diyagramı

```mermaid
flowchart TD
    A[Gereksinim Belgeleri] --> D[Gereksinim Analizi]
    B[Mevcut Testler] --> E[Test Analizi]
    C[Test Raporları] --> E
    D --> F[Eksik Test Analizi]
    E --> F
    F --> G[LLM Senaryo Üretimi]
    G --> H[Senaryo Doğrulama]
    H --> I{Senaryo geçerli mi?}
    I -->|Hayır| J[Geçersiz Senaryo Kaydı]
    I -->|Evet| K[Test Executor]
    K --> L[BulTeslim REST API]
    L --> M[Sonuç Değerlendirme]
    M --> N{Test başarılı mı?}
    N -->|Hayır| O[Hata Analizi]
    N -->|Evet| P[Başarılı Test Kaydı]
    O --> R[Rapor Oluşturma]
    P --> R
    J --> R
    R --> S[CI/CD Sonucu]
```

## 7. AI Agent Dizin Yapısı

AI Agent proje ana dizini altında bulunan
ai-agent klasöründe geliştirilecektir.

### 7.1. Ana Dosyalar

- main.py
- config.py
- requirements.txt
- README.md

### 7.2. analyzers

Gereksinimlerin ve mevcut testlerin analiz
edilmesini sağlayacaktır.

- requirement_reader.py
- test_analyzer.py
- coverage_analyzer.py
- failure_analyzer.py

### 7.3. llm

LLM sağlayıcılarıyla iletişim işlemlerini
yönetecektir.

- base_client.py
- llm_client.py
- prompt_builder.py

Seçilen sağlayıcıya ait istemci sınıfı bu
paket içerisinde oluşturulacaktır.

### 7.4. generators

Yeni test senaryolarının oluşturulmasını
sağlayacaktır.

- scenario_generator.py
- test_data_generator.py

### 7.5. validators

Üretilen senaryoların kontrol edilmesini
sağlayacaktır.

- scenario_validator.py
- rule_validator.py
- permission_validator.py

### 7.6. executors

Test senaryolarının kontrollü şekilde
çalıştırılmasını sağlayacaktır.

- test_executor.py
- api_client.py
- test_environment.py
- result_evaluator.py

### 7.7. models

AI Agent içerisinde kullanılacak yapılandırılmış
veri modellerini içerecektir.

- requirement.py
- test_scenario.py
- test_result.py
- analysis_result.py

### 7.8. prompts

LLM tarafından kullanılacak prompt
şablonlarını içerecektir.

- requirement_analysis.txt
- missing_test_analysis.txt
- scenario_generation.txt
- failure_analysis.txt

### 7.9. reporting

Test raporlarının hazırlanmasını sağlayacaktır.

- report_generator.py
- json_reporter.py
- markdown_reporter.py

### 7.10. reports

Çalışma sırasında oluşturulan analiz ve
test raporlarını içerecektir.

- requirements-analysis.json
- missing-tests.json
- generated-scenarios.json
- execution-results.json
- ai-test-report.json
- ai-test-report.md

Otomatik üretilen raporlar GitHub Actions
artifact mekanizması üzerinden saklanacaktır.

### 7.11. tests

AI Agent bileşenlerinin kendi testlerini
içerecektir.

- test_requirement_reader.py
- test_coverage_analyzer.py
- test_scenario_validator.py
- test_result_evaluator.py
- test_report_generator.py

## 8. Gereksinim Analizi

AI Agent gereksinim belgelerinde tanımlanan
kodları kullanarak gereksinimleri yapılandırılmış
verilere dönüştürecektir.

Aşağıdaki gereksinim türleri desteklenecektir.

- FR – Functional Requirement
- NFR – Non-Functional Requirement
- BR – Business Rule

### 8.1. Örnek Gereksinim

FR-47

Sistem öğrencinin kendi oluşturduğu ilana
teslim talebi göndermesini engellemelidir.

### 8.2. İlgili İş Kuralı

BR-55

Öğrenci kendi oluşturduğu bulunan eşya ilanına
teslim talebi oluşturamaz.

### 8.3. Yapılandırılmış Gereksinim Örneği

```json
{
  "requirement_id": "FR-47",
  "business_rule_id": "BR-55",
  "module": "claim",
  "priority": "HIGH",
  "description": "Öğrenci kendi ilanına teslim talebi oluşturamaz.",
  "testable": true,
  "test_categories": [
    "NEGATIVE",
    "BUSINESS_RULE",
    "DATA_INTEGRITY"
  ]
}
```

## 9. Eksik Test Durumlarının Belirlenmesi

AI Agent mevcut testler ile gereksinimler
arasındaki ilişkileri değerlendirecektir.

Örneğin ilan başlığı uzunluğu için aşağıdaki
iş kuralı tanımlanmıştır.

BR-20 – İlan başlığı 5 ile 100 karakter arasında
olmalıdır.

Mevcut testlerde aşağıdaki değerlerin kontrol
edildiği varsayılmaktadır.

- 5 karakter
- 50 karakter
- 100 karakter

AI Agent aşağıdaki eksik sınır değerlerinin
test edilmesini önerebilecektir.

- 4 karakter
- 6 karakter
- 99 karakter
- 101 karakter

Bu şekilde mevcut test senaryolarının kapsamının
genişletilmesi hedeflenmektedir.

## 10. Test Senaryosu Üretimi

LLM tarafından üretilen test senaryoları
yapılandırılmış JSON formatında olacaktır.

Her senaryo aşağıdaki bilgileri içerecektir.

- Senaryo kodu
- Senaryo adı
- İlgili gereksinim kodları
- İlgili iş kuralı kodları
- Test kategorisi
- Öncelik
- Kullanıcı rolü
- Ön koşullar
- Test verileri
- Gerçekleştirilecek işlem
- Beklenen sonuç

### 10.1. Negatif Test Senaryosu Örneği

```json
{
  "scenario_id": "AI-001",
  "title": "Kendi ilanına teslim talebi oluşturma",
  "requirement_ids": [
    "FR-47"
  ],
  "business_rule_ids": [
    "BR-55"
  ],
  "category": "NEGATIVE",
  "priority": "HIGH",
  "role": "STUDENT",
  "preconditions": {
    "item_type": "FOUND",
    "item_status": "RECEIVED",
    "same_owner": true
  },
  "action": "CREATE_CLAIM",
  "test_data": {
    "ownership_description": "Cüzdanın içerisinde mavi renkli bir kart bulunmaktadır."
  },
  "expected_result": {
    "http_status": 409,
    "claim_created": false
  }
}
```

### 10.2. Sınır Değer Testi Örneği

```json
{
  "scenario_id": "AI-002",
  "title": "Minimum karakter sınırının altında ilan başlığı",
  "requirement_ids": [
    "FR-19",
    "FR-21"
  ],
  "business_rule_ids": [
    "BR-20"
  ],
  "category": "BOUNDARY",
  "priority": "HIGH",
  "role": "STUDENT",
  "preconditions": {
    "active_user": true,
    "valid_category": true,
    "valid_location": true
  },
  "action": "CREATE_ITEM",
  "test_data": {
    "title": "Kart",
    "description": "Kampüs içerisinde kartımı kaybettim.",
    "item_type": "LOST",
    "event_date": "TODAY"
  },
  "expected_result": {
    "http_status": 400,
    "item_created": false
  }
}
```

### 10.3. Yetkilendirme Testi Örneği

```json
{
  "scenario_id": "AI-003",
  "title": "Öğrencinin teslim talebi onaylaması",
  "requirement_ids": [
    "FR-09",
    "FR-55"
  ],
  "business_rule_ids": [
    "BR-14",
    "BR-63"
  ],
  "category": "AUTHORIZATION",
  "priority": "CRITICAL",
  "role": "STUDENT",
  "preconditions": {
    "claim_status": "PENDING",
    "item_status": "RECEIVED"
  },
  "action": "APPROVE_CLAIM",
  "test_data": {},
  "expected_result": {
    "http_status": 403,
    "claim_status": "PENDING"
  }
}
```

### 10.4. Durum Geçiş Testi Örneği

```json
{
  "scenario_id": "AI-004",
  "title": "Onaylanmamış talep için fiziksel teslim",
  "requirement_ids": [
    "FR-70"
  ],
  "business_rule_ids": [
    "BR-76"
  ],
  "category": "STATE_TRANSITION",
  "priority": "CRITICAL",
  "role": "STAFF",
  "preconditions": {
    "claim_status": "PENDING",
    "item_status": "RECEIVED"
  },
  "action": "COMPLETE_DELIVERY",
  "test_data": {},
  "expected_result": {
    "http_status": 409,
    "delivery_created": false,
    "claim_status": "PENDING"
  }
}
```

Bu senaryolar tasarım aşamasında hazırlanmış
örneklerdir.

Gerçek AI Agent çalıştırmalarında üretilen
senaryolar ayrıca raporlanacaktır.

## 11. Prompt Yönetimi

LLM ile gerçekleştirilen işlemlerde görev bazlı
prompt şablonları kullanılacaktır.

### 11.1. Gereksinim Analizi Promptu

Gereksinimlerin test edilebilir koşullara
ayrılması amacıyla kullanılacaktır.

### 11.2. Eksik Test Analizi Promptu

Mevcut test kapsamının gereksinimler ve iş
kuralları ile karşılaştırılması amacıyla
kullanılacaktır.

### 11.3. Senaryo Üretim Promptu

Yeni pozitif, negatif ve sınır değer test
senaryolarının oluşturulması amacıyla
kullanılacaktır.

### 11.4. Hata Analizi Promptu

Başarısız testlerin beklenen ve gerçekleşen
sonuçlarının değerlendirilmesi amacıyla
kullanılacaktır.

### 11.5. Örnek Senaryo Üretim Promptu

```text
BulTeslim uygulamasının yazılım test süreçlerinde
görev alan bir test analiz uzmanı olarak çalış.

Verilen fonksiyonel gereksinimleri, iş kurallarını
ve mevcut test senaryolarını incele.

Mevcut testlerde kapsanmayan durumları belirle.

Özellikle aşağıdaki test tekniklerini dikkate al.

- Sınır değer analizi
- Eşdeğerlik sınıflarına ayırma
- Negatif testler
- Durum geçiş testleri
- Rol tabanlı yetkilendirme testleri

Her senaryoyu ilgili gereksinim ve iş kuralı
kodlarıyla ilişkilendir.

Tanımlanmamış gereksinimler oluşturma.

Yalnızca izin verilen işlem listesini kullan.

Kaynak kod, SQL sorgusu veya terminal komutu üretme.

Mevcut senaryoları gereksiz şekilde tekrarlama.

Çıktıyı verilen JSON şemasına uygun olarak hazırla.
```

## 12. İzin Verilen Test İşlemleri

AI Agent tarafından gerçekleştirilebilecek
işlemler önceden tanımlanacaktır.

Başlangıç aşamasında aşağıdaki işlemlerin
desteklenmesi planlanmaktadır.

- REGISTER_USER
- LOGIN_USER
- LOGOUT_USER
- GET_PROFILE
- CREATE_ITEM
- GET_ITEM
- SEARCH_ITEMS
- UPDATE_ITEM
- REMOVE_ITEM
- RECEIVE_ITEM
- CREATE_CLAIM
- CANCEL_CLAIM
- APPROVE_CLAIM
- REJECT_CLAIM
- COMPLETE_DELIVERY
- GET_DELIVERY_HISTORY

Her işlem Python tarafında önceden tanımlanmış
bir metoda karşılık gelecektir.

LLM tarafından serbest biçimde oluşturulan
endpoint adresleri veya komutlar doğrudan
çalıştırılmayacaktır.

## 13. Test Senaryolarının Doğrulanması

AI Agent tarafından üretilen her senaryo test
yürütme aşamasından önce doğrulanacaktır.

### 13.1. Şema Doğrulaması

- Zorunlu alanlar bulunmalıdır.
- Veri tipleri geçerli olmalıdır.
- Tanımlanmamış alanlar reddedilmelidir.
- Senaryo kimliği benzersiz olmalıdır.

### 13.2. Gereksinim Doğrulaması

- Gereksinim kodları mevcut olmalıdır.
- İş kuralı kodları mevcut olmalıdır.
- Senaryo ilgili gereksinimle uyumlu olmalıdır.
- Beklenen sonuç doğrulama kurallarıyla
  çelişmemelidir.

### 13.3. İşlem Doğrulaması

- İşlem izin verilen listede bulunmalıdır.
- Hedef ortam test ortamı olmalıdır.
- Test kullanıcıları sentetik olmalıdır.
- Çalıştırılacak senaryo sayısı sınırlandırılmalıdır.
- İstekler belirlenen zaman aşımı koşullarına
  uygun olmalıdır.

Negatif test amacıyla oluşturulan geçersiz
uygulama verileri kontrollü olarak desteklenecektir.

Örneğin dört karakterlik ilan başlığı geçerli
bir negatif test girdisi olarak değerlendirilecektir.

## 14. Test Ortamı Yönetimi

AI Agent testleri izole bir uygulama ve
veritabanı ortamında çalıştırılacaktır.

### 14.1. Test Kullanıcıları

- Aktif öğrenci
- İkinci aktif öğrenci
- Pasif öğrenci
- Görevli
- Yönetici

### 14.2. Test Verileri

- Örnek kategoriler
- Örnek kampüs konumları
- Kayıp eşya ilanları
- Bulunan eşya ilanları
- Teslim alınmış eşyalar
- Bekleyen teslim talepleri
- Onaylanmış teslim talepleri
- Tamamlanmış teslim işlemleri

### 14.3. Test İzolasyonu

Her senaryo için gerekli başlangıç koşulları
kontrollü biçimde hazırlanacaktır.

Senaryoların birbirlerinin sonuçlarından
etkilenmesi engellenecektir.

Test tamamlandığında oluşturulan geçici
veriler temizlenecektir.

Üretim ortamındaki gerçek kullanıcılar veya
veritabanı kayıtları kullanılmayacaktır.

## 15. Sonuç Değerlendirme Mekanizması

Test sonuçlarının değerlendirilmesinde önceden
tanımlanan doğrulama kuralları kullanılacaktır.

LLM tarafından önerilen beklenen sonuçlar
ilgili iş kurallarıyla karşılaştırılacaktır.

Beklenen sonucu bağımsız olarak doğrulanamayan
senaryolar inceleme gerektiren senaryo olarak
işaretlenecektir.

### 15.1. PASS

Test senaryosunun beklenen sonuçlarının tamamı
karşılanmıştır.

### 15.2. FAIL

En az bir doğrulanmış beklenen sonuç ile
gerçekleşen sonuç arasında uyumsuzluk bulunmaktadır.

### 15.3. ERROR

Test ortamı, bağlantı, LLM servisi veya
altyapı kaynaklı hata oluşmuştur.

### 15.4. INVALID

Üretilen senaryo tanımlanan veri şemasına veya
izin verilen işlem kurallarına uygun değildir.

### 15.5. REVIEW

Senaryonun doğruluğuna ilişkin ek değerlendirme
gerekmektedir.

### 15.6. SKIPPED

Gerekli ön koşulların sağlanamaması nedeniyle
senaryo çalıştırılamamıştır.

Çalıştırılmamış senaryolar başarılı test sayısına
dahil edilmeyecektir.

## 16. Hata Analizi

Başarısız testlerde aşağıdaki bilgiler
değerlendirilecektir.

- Test senaryosu
- İlgili gereksinim
- İlgili iş kuralı
- Test verileri
- Beklenen HTTP durum kodu
- Gerçekleşen HTTP durum kodu
- Beklenen sistem durumu
- Gerçekleşen sistem durumu
- Hassas bilgilerden arındırılmış hata mesajları

### 16.1. Örnek Hata Analizi

Senaryo kodu AI-002

İlgili gereksinim FR-21

İlgili iş kuralı BR-20

İlan başlığı minimum 5 karakter olmalıdır.

Gönderilen başlık 4 karakterden oluşmaktadır.

Beklenen HTTP durum kodu 400'dür.

Gerçekleşen HTTP durum kodunun 201 olduğu
varsayılmaktadır.

Test sonucu FAIL olarak belirlenir.

Olası hata nedenleri aşağıda verilmiştir.

- Minimum karakter doğrulamasının eksik olması
- Doğrulama anotasyonunun hatalı yapılandırılması
- Controller seviyesinde doğrulamanın etkin olmaması
- Servis katmanında uzunluk kontrolünün eksik olması

Önerilen iyileştirmeler aşağıda belirtilmiştir.

- Request DTO doğrulamalarının incelenmesi
- İlan başlığı sınırlarının kontrol edilmesi
- Parametreli sınır değer testlerinin eklenmesi
- Geçersiz verinin kaydedilmediğinin doğrulanması

Bu değerlendirme örnek bir hata senaryosudur.

## 17. Hata Önem Dereceleri

### CRITICAL

Veri bütünlüğü ihlali veya yetkisiz kritik
işlem gerçekleştirilmesi gibi durumları
ifade eder.

Örnek olarak aynı eşyanın iki farklı öğrenciye
teslim edilmesi gösterilebilir.

### HIGH

Temel işlevlerin doğru çalışmasını engelleyen
hataları ifade eder.

Örnek olarak geçersiz teslim taleplerinin
kabul edilmesi gösterilebilir.

### MEDIUM

Belirli işlemlerin beklenmeyen sonuç üretmesine
neden olan hataları ifade eder.

Örnek olarak filtreleme işleminin hatalı sonuç
üretmesi gösterilebilir.

### LOW

Temel iş süreçlerini engellemeyen düşük etkili
hataları ifade eder.

Örnek olarak kullanıcıya gösterilen açıklama
mesajındaki yazım hatası gösterilebilir.

## 18. AI Agent Raporlama

Her çalışma sonucunda yapılandırılmış bir
test raporu oluşturulacaktır.

### 18.1. Rapor İçeriği

- Çalışma kimliği
- Git commit kimliği
- Kullanılan LLM sağlayıcısı
- Kullanılan model
- Çalışma zamanı
- Toplam çalışma süresi
- Analiz edilen gereksinimler
- Mevcut test sayısı
- Eksik test durumları
- Üretilen senaryo sayısı
- Çalıştırılan senaryo sayısı
- Başarılı test sayısı
- Başarısız test sayısı
- Geçersiz senaryo sayısı
- Altyapı hataları
- İnceleme gerektiren senaryolar
- Atlanan testler
- Hata analizleri
- İyileştirme önerileri
- Pipeline sonucu

### 18.2. Örnek JSON Raporu

Aşağıdaki rapor örnek verilerle hazırlanmıştır.

```json
{
  "project": "BulTeslim",
  "run_id": "AI-RUN-001",
  "requirements_analyzed": 105,
  "generated_scenarios": 15,
  "executed_scenarios": 15,
  "passed": 13,
  "failed": 2,
  "errors": 0,
  "invalid": 0,
  "review": 0,
  "skipped": 0,
  "success_rate": 86.67,
  "pipeline_status": "FAILED",
  "failures": [
    {
      "scenario_id": "AI-002",
      "requirement_id": "FR-21",
      "business_rule_id": "BR-20",
      "expected_status": 400,
      "actual_status": 201,
      "severity": "HIGH"
    },
    {
      "scenario_id": "AI-003",
      "requirement_id": "FR-09",
      "business_rule_id": "BR-63",
      "expected_status": 403,
      "actual_status": 200,
      "severity": "CRITICAL"
    }
  ]
}
```

## 19. CI/CD Entegrasyonu

AI Agent, GitHub Actions pipeline içerisinde
Selenium testlerinin ardından ve paketleme
aşamasından önce çalıştırılacaktır.

### 19.1. Çalıştırma Sırası

1. Python ortamı hazırlanır.
2. Python bağımlılıkları yüklenir.
3. Önceki test raporları indirilir.
4. İzole uygulama ortamı başlatılır.
5. Sağlık kontrolü gerçekleştirilir.
6. AI Agent çalıştırılır.
7. Sonuç raporları oluşturulur.
8. Raporlar artifact olarak saklanır.
9. Çıkış kodu değerlendirilir.

### 19.2. Planlanan Çalıştırma Komutları

```bash
python -m pip install -r ai-agent/requirements.txt
```

```bash
python ai-agent/main.py
```

### 19.3. Pipeline Çıkış Kodları

#### Exit Code 0

Zorunlu testler başarılı şekilde tamamlanmıştır.

#### Exit Code 1

Doğrulanmış uygulama testi başarısızlığı
tespit edilmiştir.

#### Exit Code 2

LLM servisi veya altyapı kaynaklı hata
oluşmuştur.

#### Exit Code 3

Senaryo doğrulama veya zorunlu test kapsamı
koşulları sağlanamamıştır.

Sıfır dışındaki çıkış kodlarında zorunlu AI Agent
aşaması başarısız kabul edilecek ve dağıtım
işlemi engellenecektir.

## 20. Güvenlik ve Gizlilik

AI Agent aşağıdaki güvenlik kurallarına uygun
olarak çalışacaktır.

- Üretim ortamında test işlemi gerçekleştirmemelidir.
- Gerçek kullanıcı bilgilerini LLM servisine göndermemelidir.
- API anahtarlarını kaynak kodda saklamamalıdır.
- JWT belirteçlerini raporlara eklememelidir.
- Veritabanı parolalarını LLM servisine iletmemelidir.
- LLM tarafından oluşturulan terminal komutlarını
  çalıştırmamalıdır.
- LLM tarafından oluşturulan SQL sorgularını
  doğrudan çalıştırmamalıdır.
- Önceden izin verilen API işlemlerini kullanmalıdır.
- Harici servis adreslerine kontrolsüz istek
  göndermemelidir.
- Analiz edilen belgelerdeki içerikleri veri
  olarak değerlendirmelidir.
- Test yürütme yetkileri üzerinde LLM tarafından
  değişiklik yapılmasına izin vermemelidir.

## 21. Tekrarlanabilirlik ve Güvenilirlik

LLM çıktılarının farklı çalıştırmalarda değişebilmesi
nedeniyle test süreçlerinin izlenebilir olması
sağlanacaktır.

Aşağıdaki bilgiler kaydedilecektir.

- Model adı
- Prompt sürümü
- Gereksinim sürümü
- Git commit kimliği
- Üretilen senaryolar
- Test verileri
- Beklenen sonuçlar
- Gerçekleşen sonuçlar

Üretilen senaryolar tekrar çalıştırılabilir
formatta saklanacaktır.

Önemli bir uygulama hatasını ortaya çıkaran
senaryolar kalıcı regresyon testlerine
dönüştürülebilecektir.

Modelin farklı sonuçlar üretmesi nedeniyle
önceden doğrulanmış zorunlu test senaryoları
korunacaktır.

## 22. LLM Servis Hatalarının Yönetimi

LLM servislerinde aşağıdaki durumlar
gerçekleşebilir.

- Bağlantı hatası
- Zaman aşımı
- API kullanım limitinin aşılması
- Geçersiz JSON çıktısı
- Eksik veri üretilmesi
- Servisin geçici olarak kullanılamaması

Geçici servis hatalarında sınırlı sayıda
yeniden deneme gerçekleştirilecektir.

Geçersiz cevaplar doğrulama aşamasında
reddedilecektir.

Servis hatası nedeniyle tamamlanamayan zorunlu
AI Agent çalıştırması başarılı kabul
edilmeyecektir.

Geliştirme ortamında kayıtlı örnek LLM
yanıtları kullanılarak AI Agent bileşenleri
bağımsız olarak test edilebilecektir.

## 23. AI Agent Bileşenlerinin Test Edilmesi

AI Agent'ın kendi bileşenleri Pytest kullanılarak
test edilecektir.

### 23.1. Requirement Reader Testleri

- Geçerli gereksinim kodlarının okunması
- Eksik gereksinim kodlarının belirlenmesi
- Tekrarlanan kodların tespit edilmesi
- Geçersiz belge formatının yönetilmesi

### 23.2. Coverage Analyzer Testleri

- Test edilen gereksinimlerin belirlenmesi
- Test edilmeyen gereksinimlerin belirlenmesi
- Kapsama oranının doğru hesaplanması

### 23.3. Scenario Validator Testleri

- Geçerli JSON senaryosunun kabul edilmesi
- Eksik alanların reddedilmesi
- Geçersiz gereksinim kodunun reddedilmesi
- Tanımsız işlemlerin reddedilmesi
- Tekrarlanan senaryoların tespit edilmesi

### 23.4. Result Evaluator Testleri

- Beklenen ve gerçekleşen sonuçların eşleşmesi
- HTTP durum kodu uyumsuzluğu
- Yanıt içeriği uyumsuzluğu
- Beklenmeyen veri değişikliği
- Başarısız test sonucunun doğru belirlenmesi

### 23.5. Report Generator Testleri

- JSON raporunun oluşturulması
- Markdown raporunun oluşturulması
- Başarı oranının doğru hesaplanması
- Hata kategorilerinin doğru gösterilmesi
- Hassas bilgilerin raporlardan çıkarılması

## 24. AI Agent Başarı Metrikleri

AI Agent performansının değerlendirilmesinde
aşağıdaki metrikler kullanılacaktır.

### 24.1. Gereksinim Kapsama Oranı

Testlerle ilişkilendirilen gereksinimlerin
kapsamdaki toplam gereksinimlere oranıdır.

### 24.2. Geçerli Senaryo Oranı

Doğrulama aşamasından geçen senaryoların
üretilen toplam senaryolara oranıdır.

### 24.3. Test Başarı Oranı

Başarılı testlerin çalıştırılan toplam testlere
oranıdır.

### 24.4. Yeni Senaryo Sayısı

Mevcut testlerde bulunmayan ve AI Agent tarafından
üretilen geçerli senaryoların sayısıdır.

### 24.5. Tespit Edilen Hata Sayısı

AI Agent tarafından yürütülen senaryolar
sonucunda doğrulanan uygulama hatalarının
sayısıdır.

### 24.6. Yanlış Pozitif Sayısı

İnceleme sonucunda uygulama hatası olmadığı
belirlenen başarısızlıkların sayısıdır.

### 24.7. Çalışma Süresi

Gereksinim analizinden rapor oluşturulmasına
kadar geçen toplam süredir.

## 25. Yapay Zekâ Katkısının Değerlendirilmesi

AI Agent'ın test süreçlerine sağladığı katkının
ölçülebilmesi amacıyla karşılaştırmalı bir
değerlendirme gerçekleştirilecektir.

### 25.1. AI Agent Öncesi

Mevcut manuel olarak hazırlanmış otomatik testler
çalıştırılacaktır.

Aşağıdaki değerler kaydedilecektir.

- Mevcut test sayısı
- Gereksinim kapsamı
- Mevcut sınır değer testleri
- Mevcut negatif testler
- Tespit edilen hata sayısı

### 25.2. AI Agent Sonrası

AI Agent tarafından oluşturulan geçerli testler
aynı uygulama sürümü ve eşdeğer test koşulları
üzerinde çalıştırılacaktır.

Aşağıdaki değerler kaydedilecektir.

- Yeni test senaryosu sayısı
- Yeni kapsanan gereksinimler
- Yeni sınır değer testleri
- Yeni negatif testler
- Ek olarak tespit edilen doğrulanmış hatalar
- Ek çalışma süresi

### 25.3. Karşılaştırmalı Analiz

İki çalışma sonucunda elde edilen ölçümler
karşılaştırılacaktır.

AI Agent'ın mevcut test kapsamına katkısı,
tespit ettiği yeni hatalar ve oluşturduğu
ek çalışma maliyeti değerlendirilecektir.

Kontrollü hata örnekleri kullanılarak AI Agent'ın
hata tespit yeteneği ayrıca ölçülebilecektir.

## 26. Gereksinim İzlenebilirliği

AI Agent aşağıdaki fonksiyonel gereksinimlerle
doğrudan ilişkilidir.

- FR-91 AI test ajanının çalıştırılması
- FR-96 Gereksinim analizi
- FR-97 Mevcut testlerin incelenmesi
- FR-98 Eksik test durumlarının belirlenmesi
- FR-99 Test senaryosu oluşturma
- FR-100 Test senaryolarının çalıştırılması
- FR-101 Test sonuçlarının karşılaştırılması
- FR-102 Hata nedenlerinin analizi
- FR-103 Yapay zekâ test raporu
- FR-104 Başarısız test sonuçlarının bildirilmesi
- FR-105 Gereksinim ve test ilişkilendirmesi

Fonksiyonel olmayan gereksinimler kapsamında
NFR-64 ile NFR-72 arasındaki gereksinimler
uygulanacaktır.

## 27. Başarı Kriterleri

AI Agent'ın başarılı kabul edilmesi için
aşağıdaki koşullar sağlanmalıdır.

- Gereksinim belgelerini okuyabilmelidir.
- Mevcut testleri analiz edebilmelidir.
- Eksik test durumlarını belirleyebilmelidir.
- LLM aracılığıyla yeni senaryolar üretebilmelidir.
- Üretilen senaryoları doğrulayabilmelidir.
- Geçerli testleri otomatik çalıştırabilmelidir.
- Beklenen ve gerçekleşen sonuçları karşılaştırabilmelidir.
- Uygulama hataları ile altyapı hatalarını ayırabilmelidir.
- Hatalara ilişkin değerlendirme sunabilmelidir.
- JSON ve Markdown raporları oluşturabilmelidir.
- GitHub Actions üzerinden otomatik çalışabilmelidir.
- Başarısızlık durumunda deployment işlemini
  engelleyebilmelidir.