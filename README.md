# Tetris Duel

Java Swing ile geliştirilen yerel blok bulmaca projesi. 3–10 Aralık ilk hafta demosunda tek oyuncu, 10 × 20 tahtada düşen parçaları yerleştirerek satır temizler.

## Çalıştırma

Java 17 veya üzeri bir JDK yeterli. Harici bağımlılık yok. Komutları depo kökünde çalıştırın.

```sh
mkdir out
javac -encoding UTF-8 -d out src/duel/Piece.java src/duel/Board.java src/duel/Game.java src/duel/DuelApp.java
java -cp out duel.DuelApp
```

**Start game** ile başlayın. Oyun ekranındaki **Restart** yeni bir oyun başlatır. **Menu** ana menüyü açar.

| Tuş | İşlem |
| --- | --- |
| A / D | Sola / sağa hareket |
| W | Saat yönünde döndürme |
| S | Bir hücre aşağı inme |
| Esc | Ana menü |

Parçalar 650 ms arayla otomatik düşer. Bir parça daha aşağı inemediğinde tahtaya sabitlenir. Dolu satırlar silinir ve üst satırlar aşağı kayar. Tek hamlede 1, 2, 3 veya 4 satır temizlemek sırasıyla 100, 300, 500 veya 800 puan kazandırır. Yeni parça tahtaya sığmadığında oyun biter.

## İlk hafta görevleri

| Görev sahibi | Demo kapsamı |
| --- | --- |
| Amine | Yedi parça şekli, yerçekimi, dönüş, çarpışma ve dolu satırların temizlenmesi |
| Alperen | Ana menü, tek tahta çizimi, klavye kontrolleri ve skor paneli |

`Piece` şekilleri ve dönüşleri tanımlar. `Board` sabit hücreleri ve satır temizliğini yönetir. `Game` aktif parçayı ve skoru takip eder. `DuelApp`, Swing Timer ve klavye eşlemeleri üzerinden oyun motorunu ve arayüzü birbirine bağlar.
