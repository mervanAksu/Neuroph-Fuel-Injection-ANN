package pkt;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.Scanner;

public class Program {

	// TopolojiDeneme sonucunda en iyi sonucu veren ag: 2-10-10-1
	private static final int[] GIZLI_KATMANLAR = { 10, 10 };
	private static final double OGRENME_KATSAYISI = 0.2;
	private static final double MOMENTUM = 0.7;
	private static final double MIN_HATA = 0.00001;
	private static final int MAX_EPOCH = 500;

	public static void main(String[] args) throws IOException {
		Scanner in = new Scanner(System.in);
		in.useLocale(Locale.US);
		File veriDosyasi = new File("data/VeriSeti.txt");
		int menu = 0;

		do {
			System.out.println();
			System.out.println("Yakit Puskurtme Modeli - YSA (Topoloji: 2-10-10-1)");
			System.out.println("1- Agi Egit ve Test Et (Momentumlu)");
			System.out.println("2- Agi Egit ve Test Et (Momentumsuz)");
			System.out.println("3- Agi Egit Epoch Goster");
			System.out.println("4- Agi Egit ve Tekli Test (Momentumlu)");
			System.out.println("5- K-Fold Test");
			System.out.println("6- Cikis");
			System.out.print("=> ");
			if (!in.hasNextInt()) {
				in.next();
				System.out.println("Lutfen 1-6 arasi bir sayi giriniz.");
				continue;
			}
			menu = in.nextInt();

			Ann ann;
			switch (menu) {
			case 1:
			case 2:
				boolean momentumlu = (menu == 1);
				ann = yeniAg(veriDosyasi);
				System.out.println("Egitim " + (momentumlu ? "momentumlu" : "momentumsuz") + " BP ile yapiliyor ("
						+ ann.egitimSatirSayisi() + " egitim, " + ann.testSatirSayisi() + " test satiri)...");
				ann.egit(momentumlu);
				System.out.println(String.format(Locale.US, "Egitim Hatasi (MSE): %.6f", ann.egitimHatasi()));
				System.out.println(String.format(Locale.US, "Test Hatasi   (MSE): %.6f", ann.testHatasi()));
				break;
			case 3:
				ann = yeniAg(veriDosyasi);
				ann.epochGoster();
				break;
			case 4:
				ann = yeniAg(veriDosyasi);
				System.out.println("Ag momentumlu BP ile egitiliyor...");
				ann.egit(true);
				System.out.println(String.format(Locale.US, "Egitim Hatasi (MSE): %.6f", ann.egitimHatasi()));
				double vites = sayiOku(in, "Vites (1-6): ", 1, 6);
				double gaz = sayiOku(in, "Gaz pedali (0-100 %): ", 0, 100);
				double yakit = ann.tekliTest(vites, gaz);
				System.out.println(String.format(Locale.US, "Tahmini puskurtulen yakit: %.3f ml", yakit));
				break;
			case 5:
				int k = (int) sayiOku(in, "K degeri: ", 2, 100);
				ann = yeniAg(veriDosyasi);
				System.out.println(k + "-Fold cross validation basladi...");
				double[] sonuc = ann.kFold(k);
				System.out.println(String.format(Locale.US, "Ortalama Egitim Hatasi (MSE): %.6f", sonuc[0]));
				System.out.println(String.format(Locale.US, "Ortalama Test Hatasi   (MSE): %.6f", sonuc[1]));
				break;
			case 6:
				System.out.println("Program sonlandirildi.");
				break;
			default:
				System.out.println("Hatali secim!");
			}
		} while (menu != 6);
		in.close();
	}

	private static Ann yeniAg(File veriDosyasi) throws IOException {
		return new Ann(veriDosyasi, GIZLI_KATMANLAR, OGRENME_KATSAYISI, MOMENTUM, MIN_HATA, MAX_EPOCH);
	}

	private static double sayiOku(Scanner in, String mesaj, double min, double max) {
		while (true) {
			System.out.print(mesaj);
			if (in.hasNextDouble()) {
				double d = in.nextDouble();
				if (d >= min && d <= max)
					return d;
			} else {
				in.next();
			}
			System.out.println("Deger " + min + " ile " + max + " arasinda olmalidir.");
		}
	}
}
