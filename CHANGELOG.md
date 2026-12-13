# Changelog

Bu dosya SDK'daki önemli değişiklikleri listeler.

This file documents notable changes in the SDK.

## Sürüm / Version

- Türkçe: Bu değişiklikler `0.8.1` sürümü için hazırlandı.
- English: These changes are prepared for version `0.8.1`.

## Türkçe

### 0.8.1

- Bakiye sorgusu hem bakiye hem de borç tutarını döndürür.
- HTTP istemcisi yalnızca GET isteklerini otomatik tekrarlar.
- Gönderi oluşturma, test gönderisi, paket güncelleme ve işlem isteklerinde ölçüler ve ağırlık metin olarak gönderilir.

### 0.8.0

- Adresleri `addresses().list(...)` ile listeleyebilir ve `delete(id)` ile silebilirsiniz. `shipments().waitForOffers(id)` hazır teklifleri döndürür.

### 0.7.1

- Ham istek gövdesi, teslimat kimliği ve zaman damgasıyla HMAC-SHA256 webhook imzası doğrulanabilir. Kayıtlı webhook kimliğiyle imzalı test teslimatı gönderilebilir.

### 0.6.0

- `organizations().getCurrent()` API token’ına bağlı organizasyonun kimliğini ve varsa varsayılan gönderici adresinin kimliğini döndürür.

### 0.5.0

- Tüm yeni gönderilerde alıcı adresi zorunludur; gönderici adresi verilmezse kurumun varsayılan gönderici adresi kullanılır.
- `shipments().create(...)` ile `isReturn` ve gönderici/alıcı için bağımsız ID veya satır içi adres seçimi kullanılarak iade gönderisi oluşturulabilir.
- `IncomingShipment` örneği eklendi.

### 0.4.0

#### Eklendi

- `transactions().createReturn(...)` ile iadeyi oluşturup etiketi hemen satın alma akışı eklendi.
- İki yeni iade örneği eklendi:
  - `src/main/java/io/geliver/examples/ReturnShipment.java`
  - `src/main/java/io/geliver/examples/ReturnTransaction.java`

#### Değişti

- `shipments().createReturn(...)` artık shipment-only iade akışıdır ve etiketi satın almaz.
- İade dokümanı iki akışı ayrı anlatır.
- README örnekleri, etiketin daha sonra `transactions().acceptOffer(...)` ile satın alınabileceğini açıklar.

#### Düzeltildi

- Return shipment örneğindeki ilerleme çıktısı, generated offer model tipiyle uyumlu hale getirildi.

## English

### 0.8.1

- Organization balance requests return both balance and debt.
- Automatic retries apply only to GET requests.
- Shipment creation, test shipments, package updates and transactions send dimensions and weight as strings.

### 0.8.0

- List and delete saved addresses with `addresses().list(...)` and `delete(id)`. Poll for ready offers with `shipments().waitForOffers(id)`.

### 0.7.1

- Verify HMAC-SHA256 webhook signatures over the raw request body, delivery ID and timestamp. Send a signed test delivery using the registered webhook ID.

### 0.6.0

- `organizations().getCurrent()` returns the organization ID for the API token and the default sender address ID, if configured.

### 0.5.0

- All new shipments require a recipient address; the organization default sender address is used when no sender is provided.
- `shipments().create(...)` supports independent returns with `isReturn`; the backend reverses the delivery direction for carriers.
- Added the `IncomingShipment` example.

### 0.4.0

#### Added

- Added `transactions().createReturn(...)` for creating a return shipment and purchasing the label immediately.
- Added return examples for:
  - `src/main/java/io/geliver/examples/ReturnShipment.java`
  - `src/main/java/io/geliver/examples/ReturnTransaction.java`

#### Changed

- `shipments().createReturn(...)` now represents the shipment-only return flow and does not purchase the label.
- Return documentation now explains the two return flows separately.
- README examples now document that label purchase can be performed later with `transactions().acceptOffer(...)`.

#### Fixed

- Fixed the return-shipment example progress output to match the generated offer model type.
