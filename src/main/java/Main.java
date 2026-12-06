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
        // Sygnał wzorcowy
        int okres = 100;
        SygnalSinusoidalny sygnal = new SygnalSinusoidalny(10.0, okres, 10.0);

        // Trzy niezależne kanały pomiarowe
        KanalPomiarowy kanal1 = new KanalPomiarowy(0.15);

        KanalPomiarowy kanal2 = new KanalPomiarowy(0.15);
        kanal2.ustawBledyGrube(0.05, 10.0);

        KanalPomiarowy kanal3 = new KanalPomiarowy(0.15);
        kanal3.ustawAwarie(70, -999.0);

        // Algorytmy głosowania
        AlgorytmGlosujacy wiekszosciowy = new GlosowanieWiekszosciowe(0.5);
        AlgorytmGlosujacy sredniaWazona = new GlosowanieSredniaWazona(5.0, 3.0, 2.0);
        AlgorytmGlosujacy wygladzajacy = new GlosowanieWygladzajace(0.5, 1.0);

        // Listy do zbierania przebiegów czasowych (potrzebne do obliczenia MSE, MAXE i dostępności)
        List<Double> listaWzorzec = new ArrayList<>();
        List<Double> listaWiekszosciowy = new ArrayList<>();
        List<Double> listaSredniaWazona = new ArrayList<>();
        List<Double> listaWygladzajacy = new ArrayList<>();

        // Zmienne do zliczania łącznego czasu działania każdego algorytmu (w nanosekundach)
        long czasWiekszosciowyNs = 0;
        long czasSredniaWazonaNs = 0;
        long czasWygladzajacyNs = 0;

        // Lista kolumn dla CSV
        List<String> algorytmy = List.of("Wiekszosciowy", "Sredniej Wazonej", "Wygladzajacy");

        System.out.println();
        System.out.println("Krok | Wzorzec | K1 szum | K2 błąd gruby | K3 awaria | Większościowy | Średniej ważonej | Wygładzający");
        System.out.println("-------------------------------------------------------------------------------------------------------");

        try (EksporterCSV przebieg = EksporterCSV.dlaPrzebiegu("wyniki/scenariusz1_przebieg.csv", algorytmy);
             EksporterCSV podsumowanie = EksporterCSV.dlaPodsumowania("wyniki/wyniki_zbiorcze.csv")) {

            for (int krok = 0; krok <= okres; krok++) {
                double wzorzec = sygnal.obliczWartosc(krok);

                double odczyt1 = kanal1.zaklocSygnal(wzorzec, krok);
                double odczyt2 = kanal2.zaklocSygnal(wzorzec, krok);
                double odczyt3 = kanal3.zaklocSygnal(wzorzec, krok);

                double[] odczyty = {odczyt1, odczyt2, odczyt3};

                // Głosowanie + pomiar czasu wykonania
                long start = System.nanoTime();
                WynikGlosowania wynikWieksz = wiekszosciowy.glosuj(odczyty);
                czasWiekszosciowyNs += System.nanoTime() - start;

                start = System.nanoTime();
                WynikGlosowania wynikSrednia = sredniaWazona.glosuj(odczyty);
                czasSredniaWazonaNs += System.nanoTime() - start;

                start = System.nanoTime();
                WynikGlosowania wynikWygladz = wygladzajacy.glosuj(odczyty);
                czasWygladzajacyNs += System.nanoTime() - start;

                // Zapis do list na potrzeby metryk błędów
                listaWzorzec.add(wzorzec);
                listaWiekszosciowy.add(wynikWieksz.getWartosc());
                listaSredniaWazona.add(wynikSrednia.getWartosc());
                listaWygladzajacy.add(wynikWygladz.getWartosc());

                // Formatowanie tekstu do konsoli
                String tekstWieksz = wynikWieksz.czyZgoda()
                        ? String.format("%13.2f", wynikWieksz.getWartosc())
                        : "  BRAK WYNIKU";

                String tekstSrednia = String.format("%16.2f", wynikSrednia.getWartosc());

                String tekstWygladz = wynikWygladz.czyZgoda()
                        ? String.format("%12.2f", wynikWygladz.getWartosc())
                        : " BRAK WYNIKU";

                // Wypisanie wiersza tabelki
                System.out.printf("%4d | %7.2f | %7.2f | %13.2f | %9.2f | %s | %s | %s%n",
                        krok, wzorzec, odczyt1, odczyt2, odczyt3, tekstWieksz, tekstSrednia, tekstWygladz);

                // Zapis kroku do CSV
                Map<String, Double> wyniki = new HashMap<>();
                wyniki.put("Wiekszosciowy", wynikWieksz.getWartosc());
                wyniki.put("Sredniej Wazonej", wynikSrednia.getWartosc());
                wyniki.put("Wygladzajacy", wynikWygladz.getWartosc());

                przebieg.zapiszKrok(krok, wzorzec, odczyt1, odczyt2, odczyt3, wyniki);
            }

            // Obliczanie metryk błędów MSE, MAXE oraz dostępności
            MetrykaBledu mse = new BladMSE();
            MetrykaBledu maxe = new BladMAXE();

            double mseWiek = mse.oblicz(listaWzorzec, listaWiekszosciowy);
            double maxeWiek = maxe.oblicz(listaWzorzec, listaWiekszosciowy);
            double dostWiek = obliczDostepnoscProcent(listaWiekszosciowy);
            double czasWiekUs = czasWiekszosciowyNs / 1000.0;

            double mseSred = mse.oblicz(listaWzorzec, listaSredniaWazona);
            double maxeSred = maxe.oblicz(listaWzorzec, listaSredniaWazona);
            double dostSred = obliczDostepnoscProcent(listaSredniaWazona);
            double czasSredUs = czasSredniaWazonaNs / 1000.0;

            double mseWygl = mse.oblicz(listaWzorzec, listaWygladzajacy);
            double maxeWygl = maxe.oblicz(listaWzorzec, listaWygladzajacy);
            double dostWygl = obliczDostepnoscProcent(listaWygladzajacy);
            double czasWyglUs = czasWygladzajacyNs / 1000.0;

            // Wypisanie podsumowania w konsoli
            System.out.println("\n=== PODSUMOWANIE METRYK (Scenariusz 1) ===");
            System.out.printf("%-18s | %12s | %10s | %13s | %10s%n", "Algorytm", "MSE", "MAXE", "Dostępność", "Czas [us]");
            System.out.println("---------------------------------------------------------------------------");
            System.out.printf("%-18s | %12.6f | %10.4f | %12.2f%% | %10.2f%n", "Większościowy", mseWiek, maxeWiek, dostWiek, czasWiekUs);
            System.out.printf("%-18s | %12.6f | %10.4f | %12.2f%% | %10.2f%n", "Średniej ważonej", mseSred, maxeSred, dostSred, czasSredUs);
            System.out.printf("%-18s | %12.6f | %10.4f | %12.2f%% | %10.2f%n", "Wygładzający", mseWygl, maxeWygl, dostWygl, czasWyglUs);

            // Zapis do tabeli zbiorczej CSV
            podsumowanie.zapiszPodsumowanie("Scenariusz 1", "Wiekszosciowy", mseWiek, maxeWiek, dostWiek, czasWiekUs);
            podsumowanie.zapiszPodsumowanie("Scenariusz 1", "Sredniej Wazonej", mseSred, maxeSred, dostSred, czasSredUs);
            podsumowanie.zapiszPodsumowanie("Scenariusz 1", "Wygladzajacy", mseWygl, maxeWygl, dostWygl, czasWyglUs);

            System.out.println("\nZapisano wyniki do folderu wyniki/");
        } catch (IOException e) {
            System.err.println("Błąd zapisu pliku CSV: " + e.getMessage());
        }
    }

    /**
     * Oblicza dostępność algorytmu w procentach (udział kroków, w których zwrócono poprawny wynik).
     */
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
