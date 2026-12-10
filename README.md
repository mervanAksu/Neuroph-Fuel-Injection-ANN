# Yapay Sinir Ağı ile Yakıt Püskürtme Tahmini (Neuroph)

Bu depo, Bulanık Mantık ve Yapay Sinir Ağlarına Giriş dersi 2. ödevi için hazırlanan Java/Eclipse projesidir. [1. ödevde](https://github.com/mervanAksu/JFuzzyLogic-Fuel-Control-System) jFuzzyLogic ile kurulan bulanık yakıt püskürtme modelinden 4000 satırlık bir veri seti üretilmiş ve bu veri seti [Neuroph](https://neuroph.sourceforge.net/) kütüphanesiyle çok katmanlı bir yapay sinir ağına (MLP) öğretilmiştir.

Ağ, **vites durumu (1-6)** ve **gaz pedalı basış oranı (0-100%)** girdilerinden **püskürtülen yakıt miktarını (ml)** tahmin eder.

> Bu çalışma öğretim amaçlıdır. Yakıt değerleri gerçek bir motora ait ölçüm değil, 1. ödevdeki bulanık modelin çıktısıdır.

## Proje içeriği

| Dosya / Klasör | Açıklama |
|---|---|
| `src/pkt/Program.java` | Ödevde istenen konsol menüsü |
| `src/pkt/Ann.java` | Veri okuma, normalizasyon, %75-%25 bölme, eğitim, test, epoch gösterimi, tekli test ve K-Fold |
| `src/pkt/TopolojiDeneme.java` | 10 farklı ağ topolojisinin denenmesi, sonuç tablosu ve grafikler |
| `src/pkt/YakitModeli.fcl` | 1. ödevin bulanık modeli |
| `veri_uretimi/VeriSetiOlustur.java` | FCL modelinden rastgele girdilerle veri seti üretir (jFuzzyLogic gerektirir) |
| `data/VeriSeti.txt` | 4000 satırlık veri seti: `vites  gazPedali  yakit` |
| `sonuclar/` | Topoloji sonuç tablosu, epoch hataları (CSV) ve hata grafikleri |
| `doc/Rapor.pdf` | Ödev raporu |
| `lib/` | Neuroph 2.94, slf4j/logback ve JFreeChart jar dosyaları |

## Veri seti

`VeriSetiOlustur` sınıfı, `YakitModeli.fcl` dosyasını jFuzzyLogic ile yükler. 4000 kez rastgele bir vites (1-6 arası tam sayı) ve gaz pedalı değeri (0-100) üretir, bulanık sistemi çalıştırır ve çıkan yakıt miktarını kaydeder. Modelde MOM durulaştırma kullanıldığı için çıktı basamaklı bir yapıya sahiptir (1,25 ml - 22,5 ml).

Ağa verilmeden önce girdiler ve çıktı min-max ile 0-1 aralığına normalize edilir. Her eğitimde veri karıştırılır ve satırların %75'i (3000) eğitime, %25'i (1000) teste ayrılır.

## Menü

```
1- Agi Egit ve Test Et (Momentumlu)
2- Agi Egit ve Test Et (Momentumsuz)
3- Agi Egit Epoch Goster
4- Agi Egit ve Tekli Test (Momentumlu)
5- K-Fold Test
6- Cikis
```

- **1 / 2:** `MomentumBackpropagation` veya `BackPropagation` ile eğitir, eğitim ve test MSE değerlerini yazar.
- **3:** BP ile `doOneLearningIteration` kullanarak epoch epoch eğitir ve her epochtaki eğitim/test MSE değerini anlık gösterir.
- **4:** Momentumlu eğitimden sonra kullanıcıdan vites ve gaz değeri alır, tahmini yakıtı ml olarak gösterir.
- **5:** Kullanıcıdan k değerini alır, K-Fold cross validation uygular, ortalama eğitim ve test hatasını yazar.

## 10 farklı topoloji denemesi

Tüm denemelerde öğrenme katsayısı 0,2, momentum 0,7, 500 epoch, sigmoid aktivasyon ve aynı rastgele tohum (aynı veri bölümü ve başlangıç ağırlıkları) kullanılmıştır.

| No | Topoloji | Eğitim MSE | Test MSE |
|---|---|---|---|
| 1 | 2-3-1 | 0.005605 | 0.005247 |
| 2 | 2-5-1 | 0.005279 | 0.005034 |
| 3 | 2-8-1 | 0.005562 | 0.005373 |
| 4 | 2-10-1 | 0.005139 | 0.004892 |
| 5 | 2-15-1 | 0.005292 | 0.005049 |
| 6 | 2-20-1 | 0.005207 | 0.004969 |
| 7 | 2-5-5-1 | 0.003573 | 0.003527 |
| 8 | 2-10-5-1 | 0.003673 | 0.003598 |
| 9 | **2-10-10-1** | **0.003339** | **0.003308** |
| 10 | 2-15-10-1 | 0.003642 | 0.003517 |

En iyi sonucu veren **2-10-10-1** topolojisi menüde kullanılmaktadır. İki gizli katmanlı ağlar, tek gizli katmanlı ağlara göre belirgin şekilde daha düşük hata vermiştir.

![10 topolojinin epoch - eğitim hatası grafiği](sonuclar/egitim_hata_grafigi.png)

## Örnek sonuçlar (2-10-10-1)

| İşlem | Eğitim MSE | Test MSE |
|---|---|---|
| Momentumlu BP | 0.003993 | 0.003727 |
| Momentumsuz BP | 0.004426 | 0.004396 |
| 5-Fold ortalaması | 0.003651 | 0.003724 |

Hatalar normalize edilmiş (0-1) ölçektedir. Veri bölümü ve başlangıç ağırlıkları rastgele olduğu için değerler her çalıştırmada biraz değişebilir.

## Eclipse'te çalıştırma

1. `File > Import > Existing Projects into Workspace` ile proje klasörünü seçin.
2. Gerekli jar dosyaları `lib/` klasöründe ve `.classpath` dosyasında tanımlıdır, ek kurulum gerekmez.
3. `src/pkt/Program.java` dosyasını `Run As > Java Application` ile çalıştırın.
4. 10 topoloji denemesini tekrarlamak için `src/pkt/TopolojiDeneme.java` çalıştırılır; sonuçlar `sonuclar/` klasörüne yazılır.

Dosya yolları proje klasörüne göre verildiği için çalışma dizini proje klasörü olmalıdır (Eclipse varsayılanı).

### Veri setini yeniden üretmek

`VeriSetiOlustur` jFuzzyLogic gerektirdiği ve bu jar büyük olduğu için `src` dışında tutulmuştur. Yeniden üretmek için dersin `jFuzzyLogic.jar` dosyasını `lib/` klasörüne koyup build path'e ekleyin, `veri_uretimi/VeriSetiOlustur.java` dosyasını `src/pkt/` içine taşıyıp çalıştırın.

## Kullanılan kütüphaneler

- Neuroph Core 2.94
- JFreeChart 1.5.3
- slf4j / logback (Neuroph bağımlılıkları)
- jFuzzyLogic (yalnızca veri seti üretimi için)
