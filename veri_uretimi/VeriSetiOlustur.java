package pkt;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintWriter;
import java.util.Locale;
import java.util.Random;

import net.sourceforge.jFuzzyLogic.FIS;

// 1. odevdeki bulanik mantik modelini (YakitModeli.fcl) kullanarak
// rastgele girdilerle 4000 satirlik veri seti olusturur.
// Satir formati: vites  gazPedali  puskurtulenYakit
public class VeriSetiOlustur {

	private static final int SATIR_SAYISI = 4000;

	public static void main(String[] args) throws FileNotFoundException {
		FIS fis = FIS.load("src/pkt/YakitModeli.fcl", true);
		if (fis == null) {
			System.out.println("FCL dosyasi yuklenemedi!");
			return;
		}

		Random rastgele = new Random();
		PrintWriter yazici = new PrintWriter(new File("data/VeriSeti.txt"));

		for (int i = 0; i < SATIR_SAYISI; i++) {
			// vites 1-6 arasi tam sayi, gaz pedali 0-100 arasi (yuzde)
			int vites = rastgele.nextInt(6) + 1;
			double gaz = Math.round(rastgele.nextDouble() * 100 * 100) / 100.0;

			fis.setVariable("vitesDurumu", vites);
			fis.setVariable("gazPedali", gaz);
			fis.evaluate();
			double yakit = fis.getVariable("puskurtulenYakit").getValue();

			yazici.println(String.format(Locale.US, "%d\t%.2f\t%.4f", vites, gaz, yakit));
		}
		yazici.close();
		System.out.println(SATIR_SAYISI + " satirlik veri seti data/VeriSeti.txt dosyasina yazildi.");
	}
}
