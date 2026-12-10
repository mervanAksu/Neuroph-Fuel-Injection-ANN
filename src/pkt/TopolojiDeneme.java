package pkt;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartFrame;
import org.jfree.chart.ChartUtils;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.LogAxis;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.XYPlot;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;

// 10 farkli ag topolojisini ayni veri bolumu ve ayni parametrelerle egitir.
// Sonuclari tabloya yazar, 10 agin epoch-hata egrisini tek grafikte gosterir.
public class TopolojiDeneme {

	private static final double OGRENME_KATSAYISI = 0.2;
	private static final double MOMENTUM = 0.7;
	private static final double MIN_HATA = 0.00001;
	private static final int MAX_EPOCH = 500;
	private static final long TOHUM = 2024; // her ag ayni bolum ve ayni baslangicla denensin

	public static void main(String[] args) throws IOException {
		int[][] topolojiler = {
				{ 3 },
				{ 5 },
				{ 8 },
				{ 10 },
				{ 15 },
				{ 20 },
				{ 5, 5 },
				{ 10, 5 },
				{ 10, 10 },
				{ 15, 10 } };

		File veriDosyasi = new File("data/VeriSeti.txt");
		XYSeriesCollection egitimGrafik = new XYSeriesCollection();
		XYSeriesCollection testGrafik = new XYSeriesCollection();

		PrintWriter tablo = new PrintWriter(new File("sonuclar/topoloji_sonuclari.txt"));
		tablo.println("No\tTopoloji\tEgitimMSE\tTestMSE\tSure(sn)");
		PrintWriter epochDosya = new PrintWriter(new File("sonuclar/epoch_hatalari.csv"));

		int enIyi = -1;
		double enIyiTest = Double.MAX_VALUE;

		for (int t = 0; t < topolojiler.length; t++) {
			String ad = topolojiAdi(topolojiler[t]);
			Ann ann = new Ann(veriDosyasi, topolojiler[t], OGRENME_KATSAYISI, MOMENTUM, MIN_HATA, MAX_EPOCH,
					new Random(TOHUM));

			long baslangic = System.currentTimeMillis();
			List<double[]> hatalar = ann.epochHatalariIleEgit();
			double sure = (System.currentTimeMillis() - baslangic) / 1000.0;

			XYSeries egitimSeri = new XYSeries((t + 1) + ") " + ad);
			XYSeries testSeri = new XYSeries((t + 1) + ") " + ad);
			for (int e = 0; e < hatalar.size(); e++) {
				egitimSeri.add(e + 1, hatalar.get(e)[0]);
				testSeri.add(e + 1, hatalar.get(e)[1]);
				epochDosya.println(String.format(Locale.US, "%d,%s,%d,%.8f,%.8f", t + 1, ad, e + 1,
						hatalar.get(e)[0], hatalar.get(e)[1]));
			}
			egitimGrafik.addSeries(egitimSeri);
			testGrafik.addSeries(testSeri);

			double egitimMse = ann.egitimHatasi();
			double testMse = ann.testHatasi();
			String satir = String.format(Locale.US, "%d\t%s\t%.6f\t%.6f\t%.2f", t + 1, ad, egitimMse, testMse, sure);
			System.out.println(satir);
			tablo.println(satir);

			if (testMse < enIyiTest) {
				enIyiTest = testMse;
				enIyi = t;
			}
		}
		tablo.println("En iyi topoloji: " + topolojiAdi(topolojiler[enIyi]));
		tablo.close();
		epochDosya.close();
		System.out.println("En iyi topoloji: " + topolojiAdi(topolojiler[enIyi]));

		grafikCiz(egitimGrafik, "10 Farkli Topolojinin Epoch - Egitim Hatasi (MSE)", "sonuclar/egitim_hata_grafigi.png");
		grafikCiz(testGrafik, "10 Farkli Topolojinin Epoch - Test Hatasi (MSE)", "sonuclar/test_hata_grafigi.png");
	}

	private static void grafikCiz(XYSeriesCollection veri, String baslik, String dosyaAdi) throws IOException {
		JFreeChart grafik = ChartFactory.createXYLineChart(baslik, "Epoch", "MSE", veri, PlotOrientation.VERTICAL,
				true, true, false);
		// ilk epochlardaki buyuk hata grafigi ezmesin diye y ekseni logaritmik
		XYPlot plot = grafik.getXYPlot();
		LogAxis yEkseni = new LogAxis("MSE (log olcek)");
		yEkseni.setNumberFormatOverride(new java.text.DecimalFormat("0.0000"));
		plot.setRangeAxis(yEkseni);
		plot.setBackgroundPaint(Color.WHITE);
		plot.setDomainGridlinePaint(Color.LIGHT_GRAY);
		plot.setRangeGridlinePaint(Color.LIGHT_GRAY);
		ChartUtils.saveChartAsPNG(new File(dosyaAdi), grafik, 900, 600);
		if (!java.awt.GraphicsEnvironment.isHeadless()) {
			ChartFrame pencere = new ChartFrame(baslik, grafik);
			pencere.pack();
			pencere.setVisible(true);
		}
	}

	private static String topolojiAdi(int[] gizli) {
		String s = Arrays.toString(gizli).replace("[", "").replace("]", "").replace(", ", "-");
		return "2-" + s + "-1";
	}
}
