# Geliver Java SDK

[![Maven Central](https://img.shields.io/maven-central/v/io.geliver/geliver-java.svg)](https://central.sonatype.com/artifact/io.geliver/geliver-java)

Resmi Java istemcisi (framework bağımsız). Java 17+ gerektirir. HTTP isteklerinde Java 11 `HttpClient` kullanır ve JSON için Jackson ile çalışır.

- Dokümantasyon: https://docs.geliver.io
- Değişiklik geçmişi: `CHANGELOG.md`
- Maven ile kullanın ya da bu repo altındaki `java/` modülünü derleyin.

## Kurulum (yerel)

```bash
mvn -q -DskipTests package
```

## Hızlı Başlangıç (TR)

```java
import io.geliver.sdk.*;
import io.geliver.sdk.models.*;

public class QuickStart {
  public static void main(String[] args) throws Exception {
    var token = System.getenv().getOrDefault("GELIVER_TOKEN", "YOUR_TOKEN");
    var client = new GeliverClient(token);

    // Gönderici adresi oluşturma (tek seferlik). ID'yi saklayıp tekrar kullanın.
    var sender = client.addresses().createSender(new java.util.HashMap<>() {{
      put("name", "ACME Inc."); put("email", "ops@acme.test"); put("phone", "+905051234567"); put("address1", "Hasan Mahallesi");
      put("countryCode", "TR"); put("cityName", "Istanbul"); put("cityCode", "34");
      put("districtName", "Esenyurt"); put("zip", "34020");
    }});

    // Inline alıcı bilgileriyle test gönderisi oluşturma. Canlı ortam için createTest yerine create fonksiyonunu kullanın.
    var shipment = client.shipments().createTest(new java.util.HashMap<>() {{
      put("sourceCode", "SDK"); put("senderAddressID", sender.get("id"));
      put("recipientAddress", new java.util.HashMap<>() {{
        put("name", "John Doe"); put("email", "john@example.com"); put("phone", "+905051234568");
        put("address1", "Atatürk Mahallesi"); put("countryCode", "TR");
        put("cityName", "Istanbul"); put("cityCode", "34");
        put("districtName", "Esenyurt"); put("zip", "34020");
      }});
      // İstek alanları string olmalıdır
      put("length", "10.0"); put("width", "10.0"); put("height", "10.0");
      put("distanceUnit", "cm"); put("weight", "1.0"); put("massUnit", "kg");
      put("order", new java.util.HashMap<>() {{
        put("orderNumber", "WEB-12345");
        // sourceIdentifier alanına mağazanızın tam adresini (ör. https://magazam.com) ekleyin.
        put("sourceIdentifier", "https://magazam.com");
        put("totalAmount", "150");
        put("totalAmountCurrency", "TRY");
      }});
    }});

    // Teklifler create yanıtındaki offers alanında gelir
    var offers = shipment.getOffers();
    if (offers == null || offers.getCheapest() == null) {
      throw new RuntimeException("Teklifler hazır değil; GET /shipments ile tekrar kontrol edin.");
    }

    var tx = client.transactions().acceptOffer(offers.getCheapest().getId());
    System.out.println("Transaction: " + tx.getId() + " paid=" + tx.getIsPayed());
    // Barcode, tracking number ve URL'ler Transaction içindeki Shipment'ta yer alır
    if (tx.getShipment() != null) {
      System.out.println("Barcode: " + tx.getShipment().getBarcode());
      System.out.println("Tracking number: " + tx.getShipment().getTrackingNumber());
      System.out.println("Label URL: " + tx.getShipment().getLabelURL());
      //# Tracking URL (Kargo takip numarası) alanı bazı firmalarda gönderici şubesine teslimden veya kurye sizden teslim aldıktan sonra dolar. Bu sebeple webhook kullarak bu alanı almanız önerilir.
      System.out.println("Tracking URL: " + tx.getShipment().getTrackingUrl());
    }

    // Etiket indirme: Teklif kabulünden sonra (Transaction) gelen URL'leri kullanabilirsiniz de; URL'lere her shipment nesnesinin içinden ulaşılır.
    if (tx.getShipment() != null && tx.getShipment().getLabelURL() != null) {
      var pdf = client.shipments().downloadLabelByUrl(tx.getShipment().getLabelURL());
      java.nio.file.Files.write(java.nio.file.Path.of("label.pdf"), pdf);
    }
    if (tx.getShipment() != null && tx.getShipment().getResponsiveLabelURL() != null) {
      var html = client.shipments().downloadResponsiveLabelByUrl(tx.getShipment().getResponsiveLabelURL());
      java.nio.file.Files.writeString(java.nio.file.Path.of("label.html"), html);
    }


  }
}
```

## Notlar ve İpuçları (TR)

- Yeni gönderide alıcı için `recipientAddressID` veya satır içi `recipientAddress` alanlarından birini verin. Gönderici için `senderAddressID` veya `senderAddress` kullanabilirsiniz; ikisini de vermezseniz backend kurumun varsayılan gönderici adresini kullanır. Bu kural normal ve iade dahil tüm yeni gönderilerde ve tek adım etiket satın alma akışında geçerlidir.
- `length`, `width`, `height`, `weight` istek alanları string gönderilmelidir (örn. "10.0").
- Barkod ve etiketler teklif kabulünden (Transaction) sonra üretilir; kabulün ardından URL'lerden indirebilirsiniz.
- Takip numarası (trackingNumber) her zaman işlemin hemen ardından oluşmayabilir; prod ortamında webhookları kullanın.
- İleride API'ye yeni alanlar eklense bile kütüphane bozulmaz: JSON ayrıştırıcı bilinmeyen alanları yoksayar.
- Adres kuralları: phone alanı hem gönderici hem alıcı adresleri için zorunludur. Zip alanı gönderici adresi için zorunludur; alıcı adresi için opsiyoneldir. `addresses().createSender(...)` phone/zip eksikse, `addresses().createRecipient(...)` phone eksikse hata verir.

## Örnekler

İade örnekleri mevcut ve iade edilebilir bir shipment ID bekler. ID'yi `GELIVER_RETURN_SHIPMENT_ID` ile veya ilk komut satırı argümanı olarak verebilirsiniz.

- Full flow: `src/main/java/io/geliver/examples/FullFlow.java`
- İade oluştur, etiketi sonra satın al: `src/main/java/io/geliver/examples/ReturnShipment.java`
- İade oluştur, etiketi hemen satın al: `src/main/java/io/geliver/examples/ReturnTransaction.java`
- Tek aşamada gönderi (Create Transaction):

```java
var recipient = new RecipientAddressRequest();
recipient.name = "OneStep Recipient";
recipient.phone = "+905000000000";
recipient.address1 = "Atatürk Mahallesi";
recipient.countryCode = "TR";
recipient.cityName = "Istanbul";
recipient.cityCode = "34";
recipient.districtName = "Esenyurt";

var tx = client.transactions().createFromShipment(new java.util.HashMap<String, Object>() {{
  put("senderAddressID", sender.get("id"));
  put("test", true);
  put("recipientAddress", recipient);
  put("length","10.0"); put("width","10.0"); put("height","10.0"); put("distanceUnit","cm"); put("weight","1.0"); put("massUnit","kg");
}});
```

- Kapıda ödeme:

```java
var recipient = new RecipientAddressRequest();
recipient.name = "POD Recipient";
recipient.phone = "+905000000001";
recipient.address1 = "Atatürk Mahallesi";
recipient.countryCode = "TR";
recipient.cityName = "Istanbul";
recipient.cityCode = "34";
recipient.districtName = "Esenyurt";

var txPod = client.transactions().createFromShipment(new java.util.HashMap<String, Object>() {{
  put("senderAddressID", sender.get("id"));
  put("recipientAddress", recipient);
  put("length","10.0"); put("width","10.0"); put("height","10.0"); put("distanceUnit","cm"); put("weight","1.0"); put("massUnit","kg");
  put("providerServiceCode","PTT_KAPIDA_ODEME");
  put("productPaymentOnDelivery", true);
  put("order", new java.util.HashMap<>() {{ put("orderNumber","POD-12345"); put("totalAmount","150"); put("totalAmountCurrency","TRY"); }});
}});
```

- Kendi anlaşmanızla etiket satın alma:

```java
var recipient = new RecipientAddressRequest();
recipient.name = "OwnAg Recipient";
recipient.phone = "+905000000002";
recipient.address1 = "Atatürk Mahallesi";
recipient.countryCode = "TR";
recipient.cityName = "Istanbul";
recipient.cityCode = "34";
recipient.districtName = "Esenyurt";

var txOwn = client.transactions().createFromShipment(new java.util.HashMap<String, Object>() {{
  put("senderAddressID", sender.get("id"));
  put("recipientAddress", recipient);
  put("length","10.0"); put("width","10.0"); put("height","10.0"); put("distanceUnit","cm"); put("weight","1.0"); put("massUnit","kg");
  put("providerServiceCode","SURAT_STANDART");
  put("providerAccountID","c0dfdb42-012d-438c-9d49-98d13b4d4a2b");
}});
```

### Gönderi Listeleme, Getir, Güncelle, İptal, Klonla

- Listeleme (docs): https://docs.geliver.io/docs/shipments_and_transaction/get_all_shipments
- Gönderi getir (docs): https://docs.geliver.io/docs/shipments_and_transaction/get_shipment
- Paket güncelle (docs): https://docs.geliver.io/docs/shipments_and_transaction/update_package_shipment
- Gönderi iptal (docs): https://docs.geliver.io/docs/shipments_and_transaction/cancel_shipment
- Gönderi klonla (docs): https://docs.geliver.io/docs/shipments_and_transaction/clone_shipment

```java
// Listeleme (sayfalandırma). list(...) dönen zarfta pagination + data alanları yer alır.
var params = new java.util.HashMap<String, Object>();
params.put("page", 1);
params.put("limit", 20);
var envelope = client.shipments().list(params);
@SuppressWarnings("unchecked")
var shipments = (java.util.List<Shipment>) envelope.get("data");
for (var s : shipments) {
  System.out.println(s.getId() + " " + s.getStatusCode());
}

// Getir
var fetched = client.shipments().get("SHIPMENT_ID");
var status = fetched.getTrackingStatus();
System.out.println("Tracking: " + (status != null ? status.getTrackingStatusCode() : null));

// Paket güncelle (eni, boyu, yüksekliği ve ağırlığı string gönderin)
var updated = client.shipments().updatePackage(fetched.getId(), new java.util.HashMap<>() {{
  put("length", "12.0");
  put("width", "12.0");
  put("height", "10.0");
  put("distanceUnit", "cm");
  put("weight", "1.2");
  put("massUnit", "kg");
}});

// İptal
client.shipments().cancel(fetched.getId());

// Klonla
var cloned = client.shipments().clone(fetched.getId());
System.out.println("Cloned shipment: " + cloned.getId());

// İade gönderisi oluşturma (POST /shipments/{id} + isReturn=true)
var returned = client.shipments().createReturn(fetched.getId(), new java.util.HashMap<>() {{
  // put("count", 1); // opsiyonel, varsayılan 1
  // put("senderAddress", Map.of(...)); // opsiyonel
}});
System.out.println(returned.getId());
```

Listeleme parametreleri:
- Temel filtreler: `limit`, `page`, `sortBy`, `filter`, `startDate`, `endDate`, `statusFilter`
- Ek filtreler: `invoiceID`, `merchantCode`, `orderNumber`, `providerServiceCode`, `storeIdentifier`, `isReturned`
- `startDate` ve `endDate` ISO 8601 formatında gönderilir
- `statusFilter` değerleri: `CREATED`, `GOT_OFFERS`, `OFFER_ACCEPTED`, `TRACKING_CODE_CREATED`, `LABEL_PRINTED`, `SHIPPED`, `DELIVERED`, `CANCELED`, `RETURNED`, `RETURN_SHIPPED`, `FAILED`

Not:

- `shipments().createReturn(...)` iadeyi oluşturur, etiketi satın almaz ve `Shipment` döner.
- Etiketi daha sonra satın almak isterseniz, teklif hazır olduğunda normal satın alma akışını `transactions().acceptOffer(...)` ile kullanabilirsiniz.
- `providerServiceCode` yalnızca etiketi hemen satın alan iade akışında kullanılır; verilmezse orijinal gönderinin taşıyıcısı seçilir. Etiketi satın almadan iade oluştururken bu alan dikkate alınmaz.
- İade müşteriden orijinal göndericiye gider. `senderAddress` ile müşterinin kargonun alınacağı adresini değiştirebilirsiniz; verilmezse orijinal alıcı adresi kullanılır. Adresleri SDK tarafında ters çevirmeyin. Bu referanslı iade endpoint’i yalnızca inline `senderAddress` kabul eder; yeni gönderi oluşturmadaki `recipientAddress`, `recipientAddressID` ve `senderAddressID` seçenekleri burada geçerli değildir.
- `count` alanı opsiyoneldir (varsayılan `1`). Bu fonksiyon “tek shipment için tek iade” akışı içindir; genelde `1` kullanılmalıdır.

İadeyi oluşturup etiketi hemen satın almak için:

```java
var tx = client.transactions().createReturn(fetched.getId(), new java.util.HashMap<>() {{
  put("providerServiceCode", "SURAT_STANDART");
}});
System.out.println(tx.getId()); // transaction id
System.out.println(tx.getShipment() != null ? tx.getShipment().getId() : null); // return shipment id, API döndürüyorsa
```

- `transactions().createReturn(...)` iadeyi oluşturur, etiketi hemen satın alır ve `Transaction` döner.

## Referans gönderi olmadan kargo bana gelecek

Yeni gönderiyi `shipments().create(...)` ile `isReturn=true` göndererek oluşturun. İadede `recipientAddress` müşterinin kargonun alınacağı adresidir; `senderAddress` sizin teslim adresinizdir. Backend taşıyıcı için yönü ters çevirir. Çalıştırılabilir örnek sizin için varsayılan gönderici adresini kullanır. `test=true` yalnızca test içindir.

Çalıştırılabilir örnek: `GELIVER_TOKEN=... mvn -q -Dexec.mainClass=io.geliver.examples.IncomingShipment exec:java`. Etiketi satın almak için teklif kabul akışını kullanın.

## Diğer Kaynaklar (Java)

- Webhooklar

  - Oluştur: `client.webhooks().create("https://example.com/webhook", null)`
  - Listele: `client.webhooks().list()`
  - Sil: `client.webhooks().delete(webhookId)`
  - İmzalı test için `client.webhooks().testById(webhookId)` çağrısını kullanın. Yalnızca tür ve URL ile yapılan test imzasız gönderilir.
  - [Webhook alıcısı örneği](src/main/java/io/geliver/examples/WebhookServer.java)

Webhook oluşturma yanıtındaki `data.secret` yalnızca bir kez döner. Bu değeri alıcıda `GELIVER_WEBHOOK_SECRET` olarak saklayın. JSON'u ayrıştırmadan önce ham gövdeyi doğrulayın. SDK, `X-Geliver-Timestamp`, `X-Geliver-Delivery-Id` ve `X-Geliver-Signature` başlıklarıyla HMAC-SHA256 imzasını ve ±5 dakikalık zaman aralığını kontrol eder.

İmzalanan veri, UTF-8 olarak kodlanmış `timestamp + "." + deliveryID + "."` öneki ile ham gövde baytlarının birleşimidir. Anahtar `data.secret` metninin UTF-8 baytlarıdır. Backend sonucu `v1=<hex>` biçiminde gönderir. Geçersiz imzayı 401 ile reddedin. İmzasız eski bir aboneliği imzalı kullanmak için yeniden oluşturun.

**Tekrar teslimat (idempotency).** Backend bir teslimatı yeniden denerken aynı ID'yi kullanır. İmzayı doğruladıktan sonra aşağıdaki PostgreSQL sorgusunu iş değişikliğiyle aynı transaction içinde çalıştırın. `webhook_receipts.delivery_id` alanı `text PRIMARY KEY` olmalıdır.

```sql
INSERT INTO webhook_receipts (delivery_id) VALUES ($1)
ON CONFLICT (delivery_id) DO NOTHING
RETURNING delivery_id;
```

Satır dönerse iş değişikliğini uygulayıp commit edin. Satır dönmezse teslimat daha önce işlenmiştir. Her iki durumda da başarılı işlemden sonra 2xx dönün. Geçici bir hata olursa rollback yapıp 5xx dönün ki aynı teslimat tekrar işlenebilsin.

```java
if (!Webhooks.verify(rawBody, exchange.getRequestHeaders(), secret)) {
    exchange.sendResponseHeaders(401, -1);
    return;
}
String deliveryId = exchange.getRequestHeaders().getFirst("X-Geliver-Delivery-Id");
```

- Kendi Kargo Anlaşmanız (Provider Accounts)

  - Listele: `client.providers().listAccounts()`
  - Oluştur: `client.providers().createAccount(Map.of("username","u","password","p","name","My","providerCode","SURAT","version",1))`
  - Sil: `client.providers().deleteAccount(id, true)`

- Kargo Şablonları (Parcel Templates)

  - Oluştur: `client.parcelTemplates().create(Map.of("name","Small","distanceUnit","cm","massUnit","kg","height","4","length","4","weight","1","width","4"))`
  - Listele: `client.parcelTemplates().list()`
  - Sil: `client.parcelTemplates().delete(templateId)`

- Fiyat Listesi

  - `client.prices().listPrices("parcel", "10.0","10.0","10.0","1.0","cm","kg")`

- Coğrafi Veriler

  - Şehirler (typed): `client.geo().listCitiesTyped("TR") // List<City>`
  - İlçeler (typed): `client.geo().listDistrictsTyped("TR", "34") // List<District>`
  - İsterseniz Map listeleriyle de çalışabilirsiniz: `listCities`, `listDistricts`

- Organizasyonlar
  - `var org = client.organizations().getCurrent();` API token’ının bağlı olduğu organizasyonu getirir. `org.getOrganizationID()` organizasyonun kimliğidir. Varsayılan gönderici adresi tanımlı değilse `org.getDefaultSenderAddressID()` değeri `null` olur.
  - Bakiye: `client.organizations().getBalance(orgId)`

## Örnek Çalıştırma

```bash
export GELIVER_TOKEN=YOUR_TOKEN
mvn -q -Dtest=FullFlowTest -DfailIfNoTests=false test
# ya da örnek ana sınıf:
mvn -q -Dexec.mainClass=io.geliver.examples.FullFlow exec:java
export GELIVER_RETURN_SHIPMENT_ID=YOUR_RETURNABLE_SHIPMENT_ID
mvn -q -Dexec.mainClass=io.geliver.examples.ReturnShipment exec:java
mvn -q -Dexec.mainClass=io.geliver.examples.ReturnTransaction exec:java
```

---

## Hatalar ve İstisnalar

- İstemci şu durumlarda `GeliverApiException` fırlatır: (1) HTTP 4xx/5xx; (2) JSON envelope `result == false`.
- Hata alanları: `code`, `additionalMessage`, `status`, `body`, `message`.

```java
try {
  client.shipments().create(Map.of(/* ... */));
} catch (io.geliver.sdk.GeliverApiException e) {
  System.err.println("code: " + e.code);
  System.err.println("message: " + e.getMessage());
  System.err.println("additional: " + e.additionalMessage);
  System.err.println("status: " + e.status);
}
```
