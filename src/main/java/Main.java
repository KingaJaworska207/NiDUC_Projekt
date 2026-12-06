import glosowanie.AlgorytmGlosujacy;
import glosowanie.GlosowanieSredniaWazona;
import glosowanie.GlosowanieWiekszosciowe;
import glosowanie.GlosowanieWygladzajace;
import glosowanie.WynikGlosowania;
import metryki.BladMAXE;
import metryki.BladMSE;
import metryki.MetrykaBledu;
import sygnal.SygnalSinusoidalny;
import zaklocenia.KanalPomiarowy;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Main {

    public static void main(String[] args) {
        // Plik zbiorczy otwieramy RAZ dla wszystkich scenariuszy
        try (EksporterCSV podsumowanie = EksporterCSV.dlaPodsumowania("wyniki/wyniki_zbiorcze.csv")) {

            // SCENARIUSZ 1: Normalna praca (tylko szum pomiarowy)
            KanalPomiarowy s1k1 = new KanalPomiarowy(0.15);
            KanalPomiarowy s1k2 = new KanalPomiarowy(0.15);
            KanalPomiarowy s1k3 = new KanalPomiarowy(0.15);
            uruchomScenariusz("Scenariusz 1 - Szum", "scenariusz1", s1k1, s1k2, s1k3, podsumowanie);

            // SCENARIUSZ 2: Sporadyczne błędy grube na Kanale 2
            KanalPomiarowy s2k1 = new KanalPomiarowy(0.15);
            KanalPomiarowy s2k2 = new KanalPomiarowy(0.15);
            s2k2.ustawBledyGrube(0.10, 10.0);
            KanalPomiarowy s2k3 = new KanalPomiarowy(0.15);
            uruchomScenariusz("Scenariusz 2 - Bledy grube", "scenariusz2", s2k1, s2k2, s2k3, podsumowanie);

            // SCENARIUSZ 3: Trwała awaria Kanału 3 od kroku 70
            KanalPomiarowy s3k1 = new KanalPomiarowy(0.15);
            KanalPomiarowy s3k2 = new KanalPomiarowy(0.15);
            KanalPomiarowy s3k3 = new KanalPomiarowy(0.15);
            s3k3.ustawAwarie(70, -999.0);
            uruchomScenariusz("Scenariusz 3 - Awaria", "scenariusz3", s3k1, s3k2, s3k3, podsumowanie);

            // SCENARIUSZ 4: Złożony (trwała awaria K3 + błędy grube na K2)
            KanalPomiarowy s4k1 = new KanalPomiarowy(0.15);
            KanalPomiarowy s4k2 = new KanalPomiarowy(0.15);
            s4k2.ustawBledyGrube(0.05, 10.0);
            KanalPomiarowy s4k3 = new KanalPomiarowy(0.15);
            s4k3.ustawAwarie(70, -999.0);
            uruchomScenariusz("Scenariusz 4 - Awaria i bledy", "scenariusz4", s4k1, s4k2, s4k3, podsumowanie);

            System.out.println("\nZakończono wszystkie scenariusze. Wyniki zapisano w folderze wyniki/");

        } catch (IOException e) {
            System.err.println("Błąd zapisu pliku CSV: " + e.getMessage());
        }
    }

    /**
     * Uruchamia jedną pełną symulację dla podanych kanałów, zapisuje jej przebieg
     * do osobnego pliku CSV i dopisuje metryki do wspólnego pliku podsumowania.
     */
    private static void uruchomScenariusz(String nazwaScenariusza, String plikId,
                                          KanalPomiarowy kanal1, KanalPomiarowy kanal2, KanalPomiarowy kanal3,
                                          EksporterCSV podsumowanie) throws IOException {
        int okres = 100;
        SygnalSinusoidalny sygnal = new SygnalSinusoidalny(10.0, okres, 10.0);

        // Dla każdego scenariusza tworzymy świeże algorytmy (wygładzający zaczyna z czystą pamięcią)
        AlgorytmGlosujacy wiekszosciowy = new GlosowanieWiekszosciowe(0.5);
        AlgorytmGlosujacy sredniaWazona = new GlosowanieSredniaWazona(5.0, 3.0, 2.0);
        AlgorytmGlosujacy wygladzajacy = new GlosowanieWygladzajace(0.5, 1.0);

        List<Double> listaWzorzec = new ArrayList<>();
        List<Double> listaWiekszosciowy = new ArrayList<>();
        List<Double> listaSredniaWazona = new ArrayList<>();
        List<Double> listaWygladzajacy = new ArrayList<>();

        List<String> algorytmy = List.of("Wiekszosciowy", "Sredniej Wazonej", "Wygladzajacy");
        String sciezkaPrzebiegu = "wyniki/" + plikId + "_przebieg.csv";

        try (EksporterCSV przebieg = EksporterCSV.dlaPrzebiegu(sciezkaPrzebiegu, algorytmy)) {
            for (int krok = 0; krok <= okres; krok++) {
                double wzorzec = sygnal.obliczWartosc(krok);

                double odczyt1 = kanal1.zaklocSygnal(wzorzec, krok);
                double odczyt2 = kanal2.zaklocSygnal(wzorzec, krok);
                double odczyt3 = kanal3.zaklocSygnal(wzorzec, krok);

                double[] odczyty = {odczyt1, odczyt2, odczyt3};

                WynikGlosowania wynikWieksz = wiekszosciowy.glosuj(odczyty);
                WynikGlosowania wynikSrednia = sredniaWazona.glosuj(odczyty);
                WynikGlosowania wynikWygladz = wygladzajacy.glosuj(odczyty);

                listaWzorzec.add(wzorzec);
                listaWiekszosciowy.add(wynikWieksz.getWartosc());
                listaSredniaWazona.add(wynikSrednia.getWartosc());
                listaWygladzajacy.add(wynikWygladz.getWartosc());

                Map<String, Double> wyniki = new HashMap<>();
                wyniki.put("Wiekszosciowy", wynikWieksz.getWartosc());
                wyniki.put("Sredniej Wazonej", wynikSrednia.getWartosc());
                wyniki.put("Wygladzajacy", wynikWygladz.getWartosc());

                przebieg.zapiszKrok(krok, wzorzec, odczyt1, odczyt2, odczyt3, wyniki);
            }
        }

        // Obliczanie metryk dla tego scenariusza
        MetrykaBledu mse = new BladMSE();
        MetrykaBledu maxe = new BladMAXE();

        double mseWiek = mse.oblicz(listaWzorzec, listaWiekszosciowy);
        double maxeWiek = maxe.oblicz(listaWzorzec, listaWiekszosciowy);
        double dostWiek = obliczDostepnoscProcent(listaWiekszosciowy);

        double mseSred = mse.oblicz(listaWzorzec, listaSredniaWazona);
        double maxeSred = maxe.oblicz(listaWzorzec, listaSredniaWazona);
        double dostSred = obliczDostepnoscProcent(listaSredniaWazona);

        double mseWygl = mse.oblicz(listaWzorzec, listaWygladzajacy);
        double maxeWygl = maxe.oblicz(listaWzorzec, listaWygladzajacy);
        double dostWygl = obliczDostepnoscProcent(listaWygladzajacy);

        // Podsumowanie w konsoli
        System.out.println("\n=== " + nazwaScenariusza + " ===");
        System.out.printf("%-18s | %12s | %10s | %13s%n", "Algorytm", "MSE", "MAXE", "Dostępność");
        System.out.println("--------------------------------------------------------------");
        System.out.printf("%-18s | %12.6f | %10.4f | %12.2f%%%n", "Większościowy", mseWiek, maxeWiek, dostWiek);
        System.out.printf("%-18s | %12.6f | %10.4f | %12.2f%%%n", "Średniej ważonej", mseSred, maxeSred, dostSred);
        System.out.printf("%-18s | %12.6f | %10.4f | %12.2f%%%n", "Wygładzający", mseWygl, maxeWygl, dostWygl);

        // Dopisanie do wspólnego pliku wyniki_zbiorcze.csv (0.0 jako czasUs do czasu usunięcia go z EksporterCSV)
        podsumowanie.zapiszPodsumowanie(nazwaScenariusza, "Wiekszosciowy", mseWiek, maxeWiek, dostWiek, 0.0);
        podsumowanie.zapiszPodsumowanie(nazwaScenariusza, "Sredniej Wazonej", mseSred, maxeSred, dostSred, 0.0);
        podsumowanie.zapiszPodsumowanie(nazwaScenariusza, "Wygladzajacy", mseWygl, maxeWygl, dostWygl, 0.0);
    }

    private static double obliczDostepnoscProcent(List<Double> wyniki) {
        if (wyniki == null || wyniki.isEmpty()) {
            return 0.0;
        }
        long poprawne = 0;
        for (Double w : wyniki) {
            if (w != null && !w.isNaN() && !w.isInfinite()) {
                poprawne++;
            }
        }
        return (poprawne * 100.0) / wyniki.size();
    }
}
