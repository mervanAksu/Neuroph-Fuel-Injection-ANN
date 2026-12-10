package pkt;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Scanner;

import org.neuroph.core.NeuralNetwork;
import org.neuroph.core.data.DataSet;
import org.neuroph.core.data.DataSetRow;
import org.neuroph.core.events.LearningEvent;
import org.neuroph.core.events.LearningEventListener;
import org.neuroph.nnet.MultiLayerPerceptron;
import org.neuroph.nnet.learning.BackPropagation;
import org.neuroph.nnet.learning.MomentumBackpropagation;
import org.neuroph.util.TransferFunctionType;

public class Ann {
	private static final int GIRDI = 2; // vites, gaz pedali
	private static final int CIKTI = 1; // puskurtulen yakit

	// 0: vites, 1: gaz, 2: yakit (normalizasyon icin)
	private double[] maksimumlar = new double[GIRDI + CIKTI];
	private double[] minimumlar = new double[GIRDI + CIKTI];

	private List<DataSetRow> tumSatirlar; // normalize edilmis 4000 satir
	private DataSet egitimVeriSeti;
	private DataSet testVeriSeti;

	private int[] gizliKatmanlar;
	private double ogrenmeKatsayisi;
	private double momentum;
	private double minHata;
	private int maxEpoch;
	private Random rastgele;

	private NeuralNetwork<BackPropagation> sinirAgi;

	public Ann(File veriDosyasi, int[] gizliKatmanlar, double ogrenmeKatsayisi, double momentum, double minHata,
			int maxEpoch, Random rastgele) throws FileNotFoundException {
		this.gizliKatmanlar = gizliKatmanlar;
		this.ogrenmeKatsayisi = ogrenmeKatsayisi;
		this.momentum = momentum;
		this.minHata = minHata;
		this.maxEpoch = maxEpoch;
		this.rastgele = rastgele;

		maksMinBul(veriDosyasi);
		tumSatirlar = veriSetiOku(veriDosyasi);
		veriyiBol();
	}

	public Ann(File veriDosyasi, int[] gizliKatmanlar, double ogrenmeKatsayisi, double momentum, double minHata,
			int maxEpoch) throws FileNotFoundException {
		this(veriDosyasi, gizliKatmanlar, ogrenmeKatsayisi, momentum, minHata, maxEpoch, new Random());
	}

	// Veri setinin %75'i egitim, %25'i test icin rastgele secilir
	public void veriyiBol() {
		List<DataSetRow> karisik = new ArrayList<DataSetRow>(tumSatirlar);
		Collections.shuffle(karisik, rastgele);

		int egitimSayisi = (int) (karisik.size() * 0.75);
		egitimVeriSeti = new DataSet(GIRDI, CIKTI);
		testVeriSeti = new DataSet(GIRDI, CIKTI);
		for (int i = 0; i < karisik.size(); i++) {
			if (i < egitimSayisi)
				egitimVeriSeti.addRow(karisik.get(i));
			else
				testVeriSeti.addRow(karisik.get(i));
		}
	}

	private MultiLayerPerceptron agOlustur() {
		int[] katmanlar = new int[gizliKatmanlar.length + 2];
		katmanlar[0] = GIRDI;
		for (int i = 0; i < gizliKatmanlar.length; i++)
			katmanlar[i + 1] = gizliKatmanlar[i];
		katmanlar[katmanlar.length - 1] = CIKTI;

		MultiLayerPerceptron ag = new MultiLayerPerceptron(TransferFunctionType.SIGMOID, katmanlar);
		ag.randomizeWeights(rastgele);
		return ag;
	}

	private BackPropagation ogrenmeKuraliOlustur(boolean momentumlu) {
		BackPropagation bp;
		if (momentumlu) {
			MomentumBackpropagation mbp = new MomentumBackpropagation();
			mbp.setMomentum(momentum);
			bp = mbp;
		} else {
			bp = new BackPropagation();
		}
		bp.setLearningRate(ogrenmeKatsayisi);
		bp.setMaxError(minHata);
		bp.setMaxIterations(maxEpoch);
		return bp;
	}

	// Menu 1 ve 2: momentumlu / momentumsuz egitim
	public void egit(boolean momentumlu) {
		MultiLayerPerceptron ag = agOlustur();
		ag.setLearningRule(ogrenmeKuraliOlustur(momentumlu));
		ag.learn(egitimVeriSeti);
		sinirAgi = ag;
	}

	public double egitimHatasi() {
		return mse(sinirAgi, egitimVeriSeti);
	}

	public double testHatasi() {
		return mse(sinirAgi, testVeriSeti);
	}

	public int egitimSatirSayisi() {
		return egitimVeriSeti.size();
	}

	public int testSatirSayisi() {
		return testVeriSeti.size();
	}

	// Menu 3: BP ile epoch epoch manuel egitim, her epochta hatalar yazdirilir
	public void epochGoster() {
		MultiLayerPerceptron ag = agOlustur();
		BackPropagation bp = ogrenmeKuraliOlustur(false);
		ag.setLearningRule(bp);
		sinirAgi = ag;

		for (int epoch = 1; epoch <= maxEpoch; epoch++) {
			bp.doOneLearningIteration(egitimVeriSeti);
			double egitimMse = mse(ag, egitimVeriSeti);
			double testMse = mse(ag, testVeriSeti);
			System.out.println(String.format(Locale.US, "Epoch %4d -> Egitim MSE: %.6f   Test MSE: %.6f", epoch,
					egitimMse, testMse));
			if (egitimMse < minHata)
				break;
		}
	}

	// Topoloji denemeleri icin: momentumlu egitimde her epochtaki egitim ve test hatasini kaydeder
	public List<double[]> epochHatalariIleEgit() {
		final MultiLayerPerceptron ag = agOlustur();
		final List<double[]> hatalar = new ArrayList<double[]>();
		BackPropagation bp = ogrenmeKuraliOlustur(true);
		bp.addListener(new LearningEventListener() {
			@Override
			public void handleLearningEvent(LearningEvent event) {
				if (event.getEventType() == LearningEvent.Type.EPOCH_ENDED) {
					hatalar.add(new double[] { mse(ag, egitimVeriSeti), mse(ag, testVeriSeti) });
				}
			}
		});
		ag.setLearningRule(bp);
		ag.learn(egitimVeriSeti);
		sinirAgi = ag;
		return hatalar;
	}

	// Menu 4: kullanicinin girdigi degerlerle tekli test (sonuc ml cinsinden)
	public double tekliTest(double vites, double gaz) {
		double[] girdi = new double[GIRDI];
		girdi[0] = minMax(maksimumlar[0], minimumlar[0], vites);
		girdi[1] = minMax(maksimumlar[1], minimumlar[1], gaz);
		sinirAgi.setInput(girdi);
		sinirAgi.calculate();
		double cikti = sinirAgi.getOutput()[0];
		// normalize edilmis ciktiyi gercek araliga geri donustur
		return cikti * (maksimumlar[2] - minimumlar[2]) + minimumlar[2];
	}

	// Menu 5: K-Fold cross validation, {ortalama egitim hatasi, ortalama test hatasi} dondurur
	public double[] kFold(int k) {
		List<DataSetRow> karisik = new ArrayList<DataSetRow>(tumSatirlar);
		Collections.shuffle(karisik, rastgele);

		int parcaBoyu = karisik.size() / k;
		double toplamEgitim = 0, toplamTest = 0;

		for (int i = 0; i < k; i++) {
			int baslangic = i * parcaBoyu;
			int bitis = (i == k - 1) ? karisik.size() : baslangic + parcaBoyu;

			DataSet egitim = new DataSet(GIRDI, CIKTI);
			DataSet test = new DataSet(GIRDI, CIKTI);
			for (int j = 0; j < karisik.size(); j++) {
				if (j >= baslangic && j < bitis)
					test.addRow(karisik.get(j));
				else
					egitim.addRow(karisik.get(j));
			}

			MultiLayerPerceptron ag = agOlustur();
			ag.setLearningRule(ogrenmeKuraliOlustur(true));
			ag.learn(egitim);

			double egitimMse = mse(ag, egitim);
			double testMse = mse(ag, test);
			System.out.println(String.format(Locale.US, "Fold %2d -> Egitim MSE: %.6f   Test MSE: %.6f", i + 1,
					egitimMse, testMse));
			toplamEgitim += egitimMse;
			toplamTest += testMse;
		}
		return new double[] { toplamEgitim / k, toplamTest / k };
	}

	private double mse(NeuralNetwork<?> ag, DataSet veriSeti) {
		double toplamHata = 0;
		for (DataSetRow satir : veriSeti) {
			ag.setInput(satir.getInput());
			ag.calculate();
			double[] cikti = ag.getOutput();
			double[] beklenen = satir.getDesiredOutput();
			double satirHatasi = 0;
			for (int i = 0; i < CIKTI; i++)
				satirHatasi += Math.pow(beklenen[i] - cikti[i], 2);
			toplamHata += satirHatasi / CIKTI;
		}
		return toplamHata / veriSeti.size();
	}

	private void maksMinBul(File dosya) throws FileNotFoundException {
		for (int i = 0; i < GIRDI + CIKTI; i++) {
			maksimumlar[i] = -Double.MAX_VALUE;
			minimumlar[i] = Double.MAX_VALUE;
		}
		Scanner in = new Scanner(dosya);
		in.useLocale(Locale.US);
		while (in.hasNextDouble()) {
			for (int i = 0; i < GIRDI + CIKTI; i++) {
				double d = in.nextDouble();
				if (d > maksimumlar[i]) maksimumlar[i] = d;
				if (d < minimumlar[i]) minimumlar[i] = d;
			}
		}
		in.close();
	}

	private List<DataSetRow> veriSetiOku(File dosya) throws FileNotFoundException {
		List<DataSetRow> satirlar = new ArrayList<DataSetRow>();
		Scanner in = new Scanner(dosya);
		in.useLocale(Locale.US);
		while (in.hasNextDouble()) {
			double[] girdiler = new double[GIRDI];
			for (int i = 0; i < GIRDI; i++)
				girdiler[i] = minMax(maksimumlar[i], minimumlar[i], in.nextDouble());

			double[] ciktilar = new double[CIKTI];
			for (int i = 0; i < CIKTI; i++)
				ciktilar[i] = minMax(maksimumlar[GIRDI + i], minimumlar[GIRDI + i], in.nextDouble());

			satirlar.add(new DataSetRow(girdiler, ciktilar));
		}
		in.close();
		return satirlar;
	}

	private double minMax(double max, double min, double x) {
		return (x - min) / (max - min);
	}
}
