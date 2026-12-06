import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Klasa odpowiedzialna za wyeksportowanie danych do pliku cvs
 */
public class EksporterCSV implements AutoCloseable{

    private final PrintWriter writer;
    private final List<String> nazwyAlgorytmow;

    private EksporterCSV(String sciezka, List<String> nazwyAlgorytmow) throws IOException {
        File plik = new File(sciezka);
        if(plik.getParentFile() != null) {
            plik.getParentFile().mkdirs();
        }
        this.writer = new PrintWriter(new OutputStreamWriter(new FileOutputStream(plik), StandardCharsets.UTF_8));
        this.nazwyAlgorytmow = nazwyAlgorytmow;
    }

    /**
     * Tworzy eksporter do zapisu przebiegu czasowego.
     * Używany do rysowania wykresów w Pythonie.
     */
    public static EksporterCSV dlaPrzebiegu(String sciezka, List<String> nazwyAlgorytmow) throws IOException {
        EksporterCSV eksporter  = new EksporterCSV(sciezka, nazwyAlgorytmow);
        StringBuilder naglowek = new StringBuilder("Krok,Wzorzec,Kanal1,Kanal2,Kanal3");
        for (String nazwa : nazwyAlgorytmow) {
            naglowek.append(',').append(nazwa);
        }
        eksporter.writer.println(naglowek);
        return eksporter;
    }

    /**
     * Tworzy eksporter do zapisu tabeli zbiorczej z metrykami dla wszystkich scenariuszy.
     * @param sciezka
     * @return
     * @throws IOException
     */
    public static EksporterCSV dlaPodsumowania(String sciezka) throws IOException {
        EksporterCSV eksporter  = new EksporterCSV(sciezka, Collections.emptyList());
        eksporter.writer.println("Scenariusz,Algorytm,MSE,MAXE,Dostepnosc_proc,Czas_us");
        return eksporter;
    }

    /**
     * Zapisuje pojedynczy krok symulacji t.
     * Jeśli dany algorytm nie osiągnał zgody lub nie jest jeszcze gotowy,
     * przekaże null lub Double.NaN - w CSV zapisze się puste pole
     * @param krok
     * @param wzorzec
     * @param k1
     * @param k2
     * @param k3
     * @param wynikAlgorytmow
     */
    public void zapiszKrok(int krok, double wzorzec, double k1, double k2, double k3, Map<String, Double> wynikAlgorytmow){
        StringBuilder wiersz = new StringBuilder();
        wiersz.append(krok).append(",").append(formatuj(wzorzec, 4)).append(",").append(formatuj(k1, 4)).append(",").append(formatuj(k2, 4)).append(",").append(formatuj(k3, 4));

        for(String nazwa : nazwyAlgorytmow){
            Double wynik = wynikAlgorytmow.get(nazwa);
            wiersz.append(',').append(formatuj(wynik, 4));
        }
        writer.println(wiersz);
    }

    /**
     * Zapisuje jeden wiersz metryk podsumowujących dla wybranego scenariusza i algorytmu.
     * @param scenariusz
     * @param algorytm
     * @param mse
     * @param maxe
     * @param dostepnoscProc
     * @param czasUs
     */
    public void zapiszPodsumowanie(String scenariusz, String algorytm, double mse, double maxe, double dostepnoscProc, double czasUs) {
        String czystaNazwaScenariusza = scenariusz.replace(",", ";");
        writer.printf(Locale.US, "%s,%s,%s,%s,%s,%s%n", czystaNazwaScenariusza, algorytm, formatuj(mse, 6), formatuj(maxe, 4), formatuj(dostepnoscProc, 2), formatuj(czasUs, 3));
    }

    private String formatuj(Double wartosc, int precyzja) {
        if (wartosc == null || wartosc.isNaN() || wartosc.isInfinite()) {
            return "";
        }
        return String.format(Locale.US, "%." + precyzja + "f", wartosc);
    }

    @Override
    public void close() throws IOException{
        writer.flush();
        writer.close();
    }
}
